import axios from 'axios'

export const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? '/api/v1',
  headers: { 'Content-Type': 'application/json' },
})

let authToken: string | null = null
export const setAuthToken = (token: string | null) => { authToken = token }
apiClient.interceptors.request.use((config) => {
  if (authToken) config.headers.Authorization = `Bearer ${authToken}`
  return config
})
apiClient.interceptors.response.use(undefined, (error) => {
  if (error.response?.status === 401 && authToken &&
      error.config?.headers?.Authorization === `Bearer ${authToken}`) {
    window.dispatchEvent(new Event('auth:expired'))
  }
  return Promise.reject(error)
})

export function getApiError(error: unknown, fallback = 'Không thể thực hiện thao tác.') {
  if (!axios.isAxiosError<ApiResponse<Record<string, string> | null>>(error)) return fallback
  const response = error.response?.data
  if (response?.code === 'VALIDATION_ERROR' && response.data) {
    return Object.values(response.data).join('. ')
  }
  return response?.message || fallback
}

export type ApiResponse<T> = {
  success: boolean
  code: string
  message: string
  data: T
  timestamp: string
}
