import axios, { AxiosError } from 'axios'

/**
 * 统一响应体，与后端 ApiResponse 对应（AGENTS.md §3）。
 */
export interface ApiEnvelope<T> {
  code: number
  message: string
  data?: T
}

/**
 * 业务错误：拿到 {code, message} 后抛出，页面按 message 展示。
 */
export class ApiError extends Error {
  readonly code: number

  constructor(code: number, message: string) {
    super(message)
    this.name = 'ApiError'
    this.code = code
  }
}

const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? '/api',
  timeout: 10_000,
})

// 拦截器：拆信封。成功原样返回 data，失败统一抛 ApiError。
http.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiEnvelope<unknown>>) => {
    const body = error.response?.data
    if (body && typeof body.code === 'number') {
      return Promise.reject(new ApiError(body.code, body.message))
    }
    if (error.response) {
      return Promise.reject(new ApiError(error.response.status, `请求失败（${error.response.status}）`))
    }
    return Promise.reject(new ApiError(-1, '网络异常，请检查服务是否已启动'))
  },
)

export async function get<T>(url: string): Promise<T> {
  const response = await http.get<ApiEnvelope<T>>(url)
  return unwrap(response.data)
}

export async function post<T>(url: string, body?: unknown): Promise<T> {
  const response = await http.post<ApiEnvelope<T>>(url, body)
  return unwrap(response.data)
}

export async function put<T>(url: string, body?: unknown): Promise<T> {
  const response = await http.put<ApiEnvelope<T>>(url, body)
  return unwrap(response.data)
}

export async function patch<T>(url: string, body?: unknown): Promise<T> {
  const response = await http.patch<ApiEnvelope<T>>(url, body)
  return unwrap(response.data)
}

export async function del<T>(url: string): Promise<T> {
  const response = await http.delete<ApiEnvelope<T>>(url)
  return unwrap(response.data)
}

function unwrap<T>(envelope: ApiEnvelope<T>): T {
  if (envelope.code !== 0) {
    throw new ApiError(envelope.code, envelope.message)
  }
  return envelope.data as T
}

export default http
