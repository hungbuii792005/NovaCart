import { useRef, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { getApiError } from '../api/client'
import { addressApi, cartApi, orderApi } from '../api/services'
import { useAuth } from '../auth/AuthContext'
import { EmptyState, ErrorState, Loading } from '../components/Ui'

const money = (amount: number) => Number(amount).toLocaleString('vi-VN') + ' ₫'

export function CartPage() {
  const queryClient = useQueryClient()
  const { user } = useAuth()
  const queryKey = ['cart', user?.id]
  const cart = useQuery({ queryKey, queryFn: cartApi.get })
  const change = useMutation({
    mutationFn: async ({ id, quantity }: { id: number; quantity?: number }) => {
      if (quantity === undefined) await cartApi.remove(id)
      else await cartApi.update(id, { quantity })
    },
    onSuccess: () => queryClient.invalidateQueries({ queryKey }),
  })

  if (cart.isLoading) return <Loading />
  if (cart.isError || !cart.data) return <ErrorState text={getApiError(cart.error, 'Không thể tải giỏ hàng.')} />

  return <section className="space-y-5">
    <h1 className="text-3xl font-black">Giỏ hàng</h1>
    {change.isError && <ErrorState text={getApiError(change.error, 'Không thể cập nhật giỏ hàng.')} />}
    {!cart.data.items.length ? <EmptyState text="Giỏ hàng đang trống." /> :
      <div className="rounded-2xl bg-white p-5 shadow">
        {cart.data.items.map(item => <div key={item.id} className="flex flex-wrap items-center justify-between gap-3 border-b py-4">
          <div className="min-w-0 break-words"><b>{item.productName}</b><p className="text-sm text-slate-500">{money(item.unitPrice)} × {item.quantity}</p></div>
          <div className="flex gap-2">
            <button disabled={change.isPending || item.quantity === 1} onClick={() => change.mutate({ id: item.id, quantity: item.quantity - 1 })} className="rounded border px-3 disabled:opacity-50">−</button>
            <span>{item.quantity}</span>
            <button disabled={change.isPending} onClick={() => change.mutate({ id: item.id, quantity: item.quantity + 1 })} className="rounded border px-3 disabled:opacity-50">+</button>
            <button disabled={change.isPending} onClick={() => change.mutate({ id: item.id })} className="text-red-600 disabled:opacity-50">Xóa</button>
          </div>
        </div>)}
        <div className="flex flex-wrap items-center justify-between gap-2 pt-5 text-xl font-black">
          <span>Tổng ({cart.data.items.reduce((total, item) => total + item.quantity, 0)} sản phẩm)</span>
          <span className="text-indigo-700">{money(cart.data.totalAmount)}</span>
        </div>
        <Link to="/checkout" className="mt-5 block rounded-lg bg-indigo-600 p-3 text-center font-bold text-white">Tiến hành đặt hàng</Link>
      </div>}
  </section>
}

export function CheckoutPage() {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const { user } = useAuth()
  const cartKey = ['cart', user?.id]
  const addresses = useQuery({ queryKey: ['addresses', user?.id], queryFn: addressApi.list })
  const cart = useQuery({ queryKey: cartKey, queryFn: cartApi.get })
  const [addressId, setAddressId] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const inFlight = useRef(false)
  const attempt = useRef<{ addressId: string; key: string } | null>(null)

  if (addresses.isLoading || cart.isLoading) return <Loading />
  if (cart.isError || addresses.isError) {
    return <ErrorState text={getApiError(cart.error ?? addresses.error, 'Không thể tải thông tin đặt hàng.')} />
  }
  const currentCart = cart.data
  if (!currentCart?.items.length) return <EmptyState text="Giỏ hàng trống, không thể checkout." />

  const submit = async () => {
    if (inFlight.current || !addressId) return
    inFlight.current = true
    setBusy(true)
    setError('')
    try {
      if (attempt.current?.addressId !== addressId) {
        attempt.current = { addressId, key: crypto.randomUUID() }
      }
      const order = await orderApi.checkout({
        addressId: Number(addressId),
        paymentMethod: 'COD',
        idempotencyKey: attempt.current.key,
      })
      void queryClient.invalidateQueries({ queryKey: cartKey })
      void queryClient.invalidateQueries({ queryKey: ['orders', user?.id] })
      navigate(`/orders/${order.id}`)
    } catch (error) {
      setError(getApiError(error, 'Không thể xác nhận đơn hàng. Vui lòng thử lại.'))
    } finally {
      setBusy(false)
      inFlight.current = false
    }
  }

  return <section className="mx-auto max-w-2xl space-y-5">
    <h1 className="text-3xl font-black">Xác nhận đặt hàng</h1>
    {error && <ErrorState text={error} />}
    <div className="rounded-2xl bg-white p-6 shadow">
      <label htmlFor="checkout-address" className="mb-2 block font-bold">Địa chỉ giao hàng</label>
      <select id="checkout-address" value={addressId} disabled={busy} onChange={event => setAddressId(event.target.value)} className="w-full rounded-lg border p-3">
        <option value="">Chọn địa chỉ</option>
        {addresses.data?.map(address => <option key={address.id} value={address.id}>{address.label || address.addressLine} — {address.recipient}</option>)}
      </select>
      {!addresses.data?.length && <Link to="/addresses" className="mt-3 block text-indigo-700">Thêm địa chỉ trước khi checkout →</Link>}
      <div className="my-5 border-t pt-5">
        {currentCart.items.map(item => <p key={item.id} className="flex justify-between gap-3 py-1">
          <span className="min-w-0 break-words">{item.productName} × {item.quantity}</span><b className="shrink-0">{money(item.lineTotal)}</b>
        </p>)}
        <p className="mt-4 flex flex-wrap justify-between gap-2 text-xl font-black"><span>Tổng</span><span>{money(currentCart.totalAmount)}</span></p>
      </div>
      <button disabled={!addressId || busy} onClick={submit} className="w-full rounded-lg bg-indigo-600 p-3 font-bold text-white disabled:opacity-50">
        {busy ? 'Đang tạo đơn…' : 'Đặt hàng COD'}
      </button>
    </div>
  </section>
}
export function OrdersPage(){const {user}=useAuth();const q=useQuery({queryKey:['orders',user?.id],queryFn:orderApi.list});if(q.isLoading)return <Loading/>;if(q.isError)return <ErrorState/>;return <section className="space-y-5"><h1 className="text-3xl font-black">Đơn hàng của tôi</h1>{!q.data?.content.length?<EmptyState text="Bạn chưa có đơn hàng."/>:<div className="space-y-3">{q.data.content.map(o=><Link to={`/orders/${o.id}`} key={o.id} className="block rounded-xl bg-white p-5 shadow hover:ring-2 hover:ring-indigo-200"><div className="flex justify-between"><b>Đơn #{o.id}</b><span className="text-indigo-700">{o.status}</span></div><p className="mt-2 text-slate-500">{new Date(o.createdAt).toLocaleString('vi-VN')} · {Number(o.totalAmount).toLocaleString('vi-VN')} ₫</p></Link>)}</div>}</section>}
export function OrderDetailPage(){const {id}=useParams();const {user}=useAuth();const q=useQuery({queryKey:['order',user?.id,id],queryFn:()=>orderApi.get(id!)});if(q.isLoading)return <Loading/>;if(q.isError||!q.data)return <ErrorState/>;const o=q.data;return <section className="space-y-5"><h1 className="text-3xl font-black">Đơn hàng #{o.id}</h1><div className="rounded-2xl bg-white p-6 shadow"><p>Trạng thái: <b className="text-indigo-700">{o.status}</b></p><p>Giao đến: {o.shippingRecipient}, {o.shippingPhone}</p><p>{o.shippingAddress}</p><div className="my-5 border-t pt-4">{o.items.map(i=><p key={i.id} className="flex justify-between py-2"><span>{i.productName} × {i.quantity}</span><b>{Number(i.lineTotal).toLocaleString('vi-VN')} ₫</b></p>)}</div><p className="text-right text-xl font-black">Tổng: {Number(o.totalAmount).toLocaleString('vi-VN')} ₫</p></div></section>}
