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
}

export interface ApiResponse<T> {
  success: boolean
  data: T
  error: ApiError | null
}

export default api
