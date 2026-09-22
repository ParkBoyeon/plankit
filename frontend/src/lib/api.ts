import axios, { type InternalAxiosRequestConfig } from 'axios'

const BASE_URL = 'http://localhost:8092/api'

/**
 * 공유 axios client.
 *
 * withCredentials — 프론트(5173)와 백엔드(8092)는 Origin 이 달라서, 켜지 않으면 브라우저가
 * 로그인 응답의 refresh 쿠키를 저장하지도, refresh / logout 요청에 싣지도 않는다.
 * (서버 CORS 는 allowCredentials(true) + 명시된 Origin 이라 허용된다)
 */
const api = axios.create({
  baseURL: BASE_URL,
  withCredentials: true,
})

/**
 * Backend의 ApiResponse<T>와 짝을 이루는 응답 봉투 타입.
 * 모든 API 응답이 이 형식으로 온다.
 */
export interface ApiError {
  code: string
  message: string
  fields?: { field: string; message: string }[]
  /** 서버 내부 오류(5xx)에만 포함되는 추적용 ID. 4xx 응답에는 없다. */
  requestId?: string
}

export interface ApiResponse<T> {
  success: boolean
  data: T
  error: ApiError | null
}

// 목록 API 의 data 형태 (backend PageResponse)
export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  hasNext: boolean
}

// 서버 size 상한(PageQuery.MAX_SIZE). 보드 / 목록 화면은 첫 페이지를 최대 크기로 가져온다
export const MAX_PAGE_SIZE = 100

// ---------------------------------------------------------------------------
// 인증 — Access Token 은 메모리에만 둔다(localStorage 에 저장하지 않는다).
// 새로고침하면 사라지므로 앱 시작 시 refresh 쿠키로 복구한다(auth store 의 bootstrap).
// ---------------------------------------------------------------------------

let accessToken: string | null = null

export function setAccessToken(token: string | null) {
  accessToken = token
}

export function getAccessToken() {
  return accessToken
}

// refresh 전용 client — api 의 401 인터셉터를 타지 않게 분리한다(refresh 실패가 다시 refresh 를 부르는 루프 방지)
const authClient = axios.create({ baseURL: BASE_URL, withCredentials: true })

/**
 * refresh 는 동시에 한 번만 보낸다(single-flight).
 * 여러 요청이 동시에 401 을 받아 각자 refresh 하면, 서버의 회전(rotation) 때문에 두 번째 호출은
 * 이미 소진된 토큰을 내밀게 되고 재사용 탐지가 발동해 로그인이 통째로 끊긴다.
 * 진행 중인 refresh 가 있으면 새로 보내지 않고 그 결과를 함께 기다린다.
 *
 * 한계: 탭 사이에는 묶이지 않는다. 탭 두 개가 같은 순간 갱신하면 한쪽이 끊길 수 있다.
 */
let refreshing: Promise<string | null> | null = null

export function refreshAccessToken(): Promise<string | null> {
  if (!refreshing) {
    refreshing = authClient
      .post<ApiResponse<{ accessToken: string }>>('/auth/refresh')
      .then((res) => {
        setAccessToken(res.data.data.accessToken)
        return accessToken
      })
      .catch(() => {
        setAccessToken(null)
        return null
      })
      .finally(() => {
        refreshing = null
      })
  }
  return refreshing
}

export async function logoutRequest() {
  // 서버는 항상 200 이다(멱등). 네트워크 오류여도 화면 상태는 로그아웃으로 정리한다.
  try {
    await authClient.post('/auth/logout')
  } finally {
    setAccessToken(null)
  }
}

// refresh 까지 실패했을 때 앱이 할 일(로그인 화면 이동 등). main.ts 에서 등록한다.
let onUnauthenticated: (() => void) | null = null

export function setUnauthenticatedHandler(handler: () => void) {
  onUnauthenticated = handler
}

api.interceptors.request.use((config) => {
  if (accessToken) {
    config.headers.Authorization = `Bearer ${accessToken}`
  }
  return config
})

type RetriableConfig = InternalAxiosRequestConfig & { _retried?: boolean }

// 401 → refresh → 원래 요청을 한 번만 재시도. 재시도도 401 이거나 refresh 가 실패하면 로그인 화면으로.
// /auth/* 는 제외한다 — 로그인의 401 은 "비밀번호가 틀렸다" 는 뜻이지 토큰 만료가 아니다.
// 제외하지 않으면 틀린 비밀번호로 로그인할 때 남아 있던 refresh 쿠키로 갱신을 시도하게 된다.
api.interceptors.response.use(undefined, async (error) => {
  const config = error.config as RetriableConfig | undefined
  const isAuthEndpoint = config?.url?.startsWith('/auth/') ?? false
  if (
    axios.isAxiosError(error) &&
    error.response?.status === 401 &&
    config &&
    !config._retried &&
    !isAuthEndpoint
  ) {
    config._retried = true
    const token = await refreshAccessToken()
    if (token) {
      return api(config)
    }
    onUnauthenticated?.()
  }
  return Promise.reject(error)
})

/** 화면에 보여줄 오류 문구. 검증 실패면 필드별 메시지를 함께 보여준다. */
export function errorMessage(e: unknown): string {
  if (axios.isAxiosError(e)) {
    const err = (e.response?.data as ApiResponse<unknown> | undefined)?.error
    if (err) {
      if (err.fields?.length) {
        return err.fields.map((f) => `${f.field}: ${f.message}`).join('\n')
      }
      return err.requestId ? `${err.message} (requestId: ${err.requestId})` : err.message
    }
    if (!e.response) {
      return '서버에 연결할 수 없습니다.'
    }
  }
  return '알 수 없는 오류가 발생했습니다.'
}

export default api
