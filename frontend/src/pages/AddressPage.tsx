import { useState } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { addressApi } from '../api/services'
import type { Address } from '../types'
import { EmptyState, Loading } from '../components/Ui'

const emptyForm = { label: '', recipient: '', phone: '', addressLine: '', defaultAddress: false }

export function AddressPage() {
  const queryClient = useQueryClient()
  const addresses = useQuery({ queryKey: ['addresses'], queryFn: addressApi.list })
  const [form, setForm] = useState(emptyForm)
  const [editing, setEditing] = useState<number | null>(null)
  if (addresses.isLoading) return <Loading />

  const save = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const saved = editing ? await addressApi.update(editing, form) : await addressApi.create(form)
    queryClient.setQueryData<Address[]>(['addresses'], (current = []) => editing
      ? current.map(address => address.id === saved.id ? saved : address)
      : [...current, saved])
    setEditing(null)
    setForm(emptyForm)
  }

  const remove = async (id: number) => {
    await addressApi.remove(id)
    queryClient.setQueryData<Address[]>(['addresses'], (current = []) => current.filter(address => address.id !== id))
  }

  return <section className="grid gap-6 lg:grid-cols-2"><div><h1 className="mb-4 text-3xl font-black">Địa chỉ giao hàng</h1>{!addresses.data?.length ? <EmptyState text="Bạn chưa có địa chỉ." /> : addresses.data.map(address => <div key={address.id} className="mb-3 rounded-xl bg-white p-4 shadow"><b>{address.label || 'Địa chỉ'} {address.defaultAddress && '· Mặc định'}</b><p>{address.recipient} · {address.phone}</p><p className="text-slate-500">{address.addressLine}</p><div className="mt-3 flex gap-3"><button onClick={() => { setEditing(address.id); setForm({ label: address.label || '', recipient: address.recipient, phone: address.phone, addressLine: address.addressLine, defaultAddress: address.defaultAddress }) }} className="text-indigo-700">Sửa</button><button onClick={() => remove(address.id)} className="text-red-600">Xóa</button></div></div>)}</div><form onSubmit={save} className="h-fit space-y-3 rounded-2xl bg-white p-6 shadow"><h2 className="text-xl font-bold">{editing ? 'Cập nhật' : 'Thêm'} địa chỉ</h2>{[['label', 'Nhãn'], ['recipient', 'Người nhận'], ['phone', 'Số điện thoại'], ['addressLine', 'Địa chỉ chi tiết']].map(([key, placeholder]) => <input key={key} required={key !== 'label'} value={form[key as keyof typeof form] as string} placeholder={placeholder} onChange={event => setForm({ ...form, [key]: event.target.value })} className="w-full rounded-lg border p-3" />)}<label className="flex gap-2"><input type="checkbox" checked={form.defaultAddress} onChange={event => setForm({ ...form, defaultAddress: event.target.checked })} /> Đặt làm mặc định</label><button className="w-full rounded-lg bg-indigo-600 p-3 font-bold text-white">Lưu địa chỉ</button></form></section>
}
