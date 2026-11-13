import { useQuery } from '@tanstack/react-query'
import { apiClient, type ApiResponse } from '../../api/client'

async function fetchHealth() {
  const response = await apiClient.get<ApiResponse<string>>('/health')
  return response.data
}

export function HealthStatus() {
  const healthQuery = useQuery({ queryKey: ['health'], queryFn: fetchHealth })

  if (healthQuery.isPending) {
    return <p className="text-slate-500">Đang kiểm tra trạng thái backend...</p>
  }

  if (healthQuery.isError) {
    return (
      <p className="rounded-lg bg-red-50 p-4 text-red-700">
        Không thể kết nối backend. Hãy kiểm tra API tại http://localhost:8080.
      </p>
    )
  }

  return (
    <div className="rounded-lg bg-emerald-50 p-4 text-emerald-700">
      Backend: {healthQuery.data.data} — {healthQuery.data.message}
    </div>
  )
}
