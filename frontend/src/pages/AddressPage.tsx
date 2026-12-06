import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { addressApi } from '../api/services'
import { getApiError } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import { EmptyState, ErrorState, Loading } from '../components/Ui'

const emptyForm = { label: '', recipient: '', phone: '', addressLine: '', defaultAddress: false }

export function AddressPage() {
  const queryClient = useQueryClient()
  const { user } = useAuth()
  const queryKey = ['addresses', user?.id]
  const addresses = useQuery({ queryKey, queryFn: addressApi.list })
  const [form, setForm] = useState(emptyForm)
  const [editing, setEditing] = useState<number | null>(null)
  const save = useMutation({
    mutationFn: () => editing ? addressApi.update(editing, form) : addressApi.create(form),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey })
      setEditing(null)
      setForm(emptyForm)
    },
  })
  const remove = useMutation({
    mutationFn: addressApi.remove,
    onSuccess: async (_result, id) => {
      await queryClient.invalidateQueries({ queryKey })
      if (editing === id) {
        setEditing(null)
        setForm(emptyForm)
      }
    },
  })
  if (addresses.isLoading) return <Loading />
  if (addresses.isError) return <ErrorState text={getApiError(addresses.error, 'Không thể tải địa chỉ.')} />
  const busy = save.isPending || remove.isPending
  const error = save.error ?? remove.error
  return <section className="grid gap-6 lg:grid-cols-2">{error && <div className="lg:col-span-2"><ErrorState text={getApiError(error)} /></div>}<div className="min-w-0 break-words"><h1 className="mb-4 text-3xl font-black">Địa chỉ giao hàng</h1>{!addresses.data?.length ? <EmptyState text="Bạn chưa có địa chỉ." /> : addresses.data.map(address => <div key={address.id} className="mb-3 rounded-xl bg-white p-4 shadow"><b>{address.label || 'Địa chỉ'} {address.defaultAddress && '· Mặc định'}</b><p>{address.recipient} · {address.phone}</p><p className="text-slate-500">{address.addressLine}</p><div className="mt-3 flex gap-3"><button onClick={() => { setEditing(address.id); setForm({ label: address.label || '', recipient: address.recipient, phone: address.phone, addressLine: address.addressLine, defaultAddress: address.defaultAddress }) }} className="text-indigo-700">Sửa</button><button disabled={busy} onClick={() => { save.reset(); remove.mutate(address.id) }} className="text-red-600">Xóa</button></div></div>)}</div><form onSubmit={event => { event.preventDefault(); remove.reset(); save.mutate() }} className="h-fit space-y-3 rounded-2xl bg-white p-6 shadow"><h2 className="text-xl font-bold">{editing ? 'Cập nhật' : 'Thêm'} địa chỉ</h2>{[['label', 'Nhãn'], ['recipient', 'Người nhận'], ['phone', 'Số điện thoại'], ['addressLine', 'Địa chỉ chi tiết']].map(([key, placeholder]) => <input key={key} required={key !== 'label'} value={form[key as keyof typeof form] as string} type={key === 'phone' ? 'tel' : 'text'} placeholder={placeholder} onChange={event => setForm({ ...form, [key]: event.target.value })} className="w-full rounded-lg border p-3" />)}<label className="flex gap-2"><input type="checkbox" checked={form.defaultAddress} onChange={event => setForm({ ...form, defaultAddress: event.target.checked })} /> Đặt làm mặc định</label><button disabled={busy} className="w-full rounded-lg bg-indigo-600 p-3 font-bold text-white">Lưu địa chỉ</button></form></section>
}
