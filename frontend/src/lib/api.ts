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

export default api
