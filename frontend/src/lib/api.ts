import axios from 'axios'

const api = axios.create({
  baseURL: 'http://localhost:8092/api',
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

// 서버 size 상한(PageQuery.MAX_SIZE). Part A 화면은 페이지 UI 없이 첫 페이지를 최대 크기로 가져온다
export const MAX_PAGE_SIZE = 100

export default api
