import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Link, NavLink, Outlet, useParams } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import { getApiError } from '../api/client'
import { adminApi, catalogApi } from '../api/services'
import type { Product } from '../types'
import { EmptyState, ErrorState, Loading, ProductImage } from '../components/Ui'

const money = (value: number) => Number(value).toLocaleString('vi-VN') + ' ₫'
const adminLinks = [['/admin', 'Dashboard'], ['/admin/products', 'Products'], ['/admin/categories', 'Categories'], ['/admin/orders', 'Orders'], ['/admin/users', 'Users']]

export function AdminRoute({ children }: { children: React.ReactNode }) { const { user } = useAuth(); if (!user) return <Link to="/login" className="block rounded-xl bg-white p-8 text-center text-indigo-700 shadow">Đăng nhập để vào Admin</Link>; if (!user.roles?.includes('ADMIN')) return <ErrorState text="403 — Bạn không có quyền truy cập khu vực quản trị." />; return <>{children}</> }
export function AdminLayout() { return <div className="grid gap-6 lg:grid-cols-[220px_1fr]"><aside className="rounded-2xl bg-slate-900 p-4 text-white"><p className="mb-4 text-xs font-bold uppercase tracking-widest text-indigo-300">Admin Console</p><nav className="space-y-1">{adminLinks.map(([to, label]) => <NavLink key={to} to={to} end={to === '/admin'} className={({ isActive }) => `block rounded-lg px-3 py-2 text-sm ${isActive ? 'bg-indigo-600 font-bold' : 'text-slate-300 hover:bg-slate-800'}`}>{label}</NavLink>)}</nav></aside><section className="min-w-0"><Outlet /></section></div> }

export function AdminDashboardPage() { const query = useQuery({ queryKey: ['admin-dashboard'], queryFn: adminApi.dashboard }); if (query.isLoading) return <Loading />; if (query.isError || !query.data) return <ErrorState />; const data = query.data; return <section className="space-y-6"><div><h1 className="text-3xl font-black">Dashboard</h1><p className="text-slate-500">Số liệu lấy trực tiếp từ PostgreSQL qua Admin API.</p></div><div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">{[['Sản phẩm', data.productCount], ['Khách hàng', data.customerCount], ['Đơn hàng', data.orderCount], ['Doanh thu', money(data.revenue)]].map(([label, value]) => <div key={String(label)} className="rounded-2xl bg-white p-5 shadow"><p className="text-sm text-slate-500">{label}</p><p className="mt-2 text-2xl font-black text-indigo-700">{value}</p></div>)}</div><div className="grid gap-6 lg:grid-cols-2"><div className="rounded-2xl bg-white p-5 shadow"><h2 className="mb-4 font-bold">Trạng thái đơn hàng</h2>{data.orderStatuses.map(item => <p key={item.status} className="flex justify-between border-b py-2"><span>{item.status}</span><b>{item.count}</b></p>)}</div><div className="rounded-2xl bg-white p-5 shadow"><h2 className="mb-4 font-bold">Đơn hàng gần đây</h2>{data.recentOrders.length ? data.recentOrders.map(order => <Link key={order.id} to={`/admin/orders/${order.id}`} className="flex justify-between border-b py-2 text-sm hover:text-indigo-700"><span>#{order.id} · {order.status}</span><b>{money(order.totalAmount)}</b></Link>) : <EmptyState text="Chưa có đơn hàng." />}</div></div></section> }

const blankProduct = { categoryId: '', name: '', slug: '', sku: '', description: '', price: '0', stock: '0', status: 'ACTIVE' }
type ImageField = { key: string; imageUrl: string; altText: string }

export function AdminProductsPage() {
  const queryClient = useQueryClient()
  const query = useQuery({ queryKey: ['admin-products'], queryFn: () => adminApi.products({ page: 0, size: 50, sort: 'createdAt,DESC' }) })
  const categories = useQuery({ queryKey: ['categories'], queryFn: catalogApi.categories })
  const [form, setForm] = useState(blankProduct)
  const [editing, setEditing] = useState<number | null>(null)
  const [images, setImages] = useState<ImageField[]>([])
  const [imagesChanged, setImagesChanged] = useState(false)
  const changeImages = (next: ImageField[]) => {
    setImages(next)
    setImagesChanged(true)
  }
  const resetForm = () => {
    setEditing(null)
    setForm(blankProduct)
    setImages([])
    setImagesChanged(false)
  }
  const refresh = () => Promise.all([
    queryClient.invalidateQueries({ queryKey: ['admin-products'] }),
    queryClient.invalidateQueries({ queryKey: ['admin-dashboard'] }),
    queryClient.invalidateQueries({ queryKey: ['products'] }),
    queryClient.invalidateQueries({ queryKey: ['product'] }),
  ])
  const save = useMutation({
    mutationFn: () => {
      const body = {
        ...form,
        categoryId: Number(form.categoryId),
        price: Number(form.price),
        stock: Number(form.stock),
        images: imagesChanged ? images.map(({ imageUrl, altText }, sortOrder) => ({
          imageUrl: imageUrl.trim(), altText: altText.trim(), sortOrder,
        })) : undefined,
      }
      return editing ? adminApi.updateProduct(editing, body) : adminApi.createProduct(body)
    },
    onSuccess: async () => {
      resetForm()
      await refresh()
    },
  })
  const remove = useMutation({
    mutationFn: adminApi.deleteProduct,
    onSuccess: async (_result, id) => {
      if (editing === id) resetForm()
      await refresh()
    },
  })
  const edit = (product: Product) => {
    save.reset()
    remove.reset()
    setEditing(product.id)
    setImages(product.images.map(image => ({
      key: String(image.id), imageUrl: image.imageUrl, altText: image.altText ?? '',
    })))
    setImagesChanged(false)
    setForm({
      categoryId: String(product.categoryId),
      name: product.name,
      slug: product.slug,
      sku: product.sku,
      description: product.description || '',
      price: String(product.price),
      stock: String(product.stock),
      status: product.status,
    })
  }

  if (query.isLoading || categories.isLoading) return <Loading />
  if (query.isError || categories.isError) return <ErrorState text={getApiError(query.error ?? categories.error)} />
  const busy = save.isPending || remove.isPending
  const error = save.error ?? remove.error
  const fields = [['name', 'Tên sản phẩm'], ['slug', 'Slug'], ['sku', 'SKU'], ['price', 'Giá'], ['stock', 'Tồn kho'], ['description', 'Mô tả']] as const

  return <section className="space-y-5">
    <div><h1 className="text-3xl font-black">Products</h1><p className="text-slate-500">CRUD sản phẩm với phân quyền ADMIN.</p></div>
    {error && <ErrorState text={getApiError(error)} />}
    <form onSubmit={event => { event.preventDefault(); remove.reset(); save.mutate() }} className="grid gap-3 rounded-2xl bg-white p-5 shadow sm:grid-cols-2 xl:grid-cols-4">
      {fields.map(([key, placeholder]) => {
        const numeric = key === 'price' || key === 'stock'
        return <input key={key} required={key !== 'description'} type={numeric ? 'number' : 'text'} min={numeric ? 0 : undefined} step={key === 'price' ? '0.01' : undefined}
          value={form[key]} placeholder={placeholder} onChange={event => setForm({ ...form, [key]: event.target.value })} className="min-w-0 rounded-lg border p-3" />
      })}
      <select required aria-label="Danh mục sản phẩm" value={form.categoryId} onChange={event => setForm({ ...form, categoryId: event.target.value })} className="min-w-0 rounded-lg border p-3">
        <option value="">Chọn category</option>
        {categories.data?.content.map(category => <option key={category.id} value={category.id}>{category.name}</option>)}
      </select>
      <select aria-label="Trạng thái sản phẩm" value={form.status} onChange={event => setForm({ ...form, status: event.target.value })} className="min-w-0 rounded-lg border p-3">
        <option value="ACTIVE">ACTIVE</option><option value="INACTIVE">INACTIVE</option>
      </select>
      <fieldset disabled={busy} className="min-w-0 space-y-3 rounded-lg border border-slate-200 p-3 sm:col-span-2 xl:col-span-4">
        <legend className="px-2 font-semibold">Ảnh sản phẩm</legend>
        <p className="text-sm text-slate-500">Nhập URL HTTP(S) hoặc đường dẫn /products/. Ảnh đầu tiên hiển thị trên catalog.</p>
        {images.map((image, index) => <div key={image.key} className="grid min-w-0 gap-2 sm:grid-cols-[4rem_minmax(0,2fr)_minmax(0,1fr)_auto]">
          <ProductImage src={/^(?:https?:\/\/|\/products\/)/.test(image.imageUrl.trim()) ? image.imageUrl.trim() : undefined}
            alt={image.altText || 'Xem trước ảnh'} className="h-16 w-16 rounded bg-slate-100 object-contain" />
          <input required maxLength={2048} value={image.imageUrl} aria-label={`Đường dẫn ảnh ${index + 1}`} placeholder="/products/ten-anh.webp"
            onChange={event => changeImages(images.map(row => row.key === image.key ? { ...row, imageUrl: event.target.value } : row))}
            className="min-w-0 rounded-lg border p-2" />
          <input maxLength={255} value={image.altText} aria-label={`Mô tả ảnh ${index + 1}`} placeholder="Mô tả ảnh"
            onChange={event => changeImages(images.map(row => row.key === image.key ? { ...row, altText: event.target.value } : row))}
            className="min-w-0 rounded-lg border p-2" />
          <button type="button" onClick={() => changeImages(images.filter(row => row.key !== image.key))} className="px-2 text-left text-red-600">Bỏ ảnh</button>
        </div>)}
        <button type="button" onClick={() => changeImages([...images, { key: crypto.randomUUID(), imageUrl: '', altText: '' }])}
          className="rounded-lg border px-3 py-2 text-indigo-700">Thêm ảnh</button>
      </fieldset>
      <button disabled={busy} className="rounded-lg bg-indigo-600 p-3 font-bold text-white disabled:opacity-50">{editing ? 'Cập nhật' : 'Thêm sản phẩm'}</button>
      {editing && <button type="button" disabled={busy} onClick={resetForm} className="rounded-lg border p-3">Hủy sửa</button>}
    </form>
    <div className="overflow-x-auto rounded-2xl bg-white shadow">
      <table className="w-full text-left text-sm">
        <thead className="bg-slate-100"><tr><th className="p-3">Tên</th><th className="p-3">SKU</th><th className="p-3">Giá</th><th className="p-3">Trạng thái</th><th className="p-3">Thao tác</th></tr></thead>
        <tbody>{query.data?.content.map(product => <tr key={product.id} className="border-t">
          <td className="p-3">{product.name}</td><td className="p-3">{product.sku}</td><td className="p-3">{money(product.price)}</td><td className="p-3">{product.status}</td>
          <td className="p-3"><div className="flex gap-2">
            <button disabled={busy} onClick={() => edit(product)} className="text-indigo-700">Sửa</button>
            <button disabled={busy} onClick={() => {
              if (window.confirm('Xóa sản phẩm này?')) {
                save.reset()
                remove.mutate(product.id)
              }
            }} className="text-red-600">Xóa</button>
          </div></td>
        </tr>)}</tbody>
      </table>
    </div>
  </section>
}

const blankCategory = { name: '', slug: '', description: '', status: 'ACTIVE' }

export function AdminCategoriesPage() {
  const queryClient = useQueryClient()
  const query = useQuery({ queryKey: ['categories'], queryFn: catalogApi.categories })
  const [form, setForm] = useState(blankCategory)
  const [editing, setEditing] = useState<number | null>(null)
  const refresh = () => Promise.all([
    queryClient.invalidateQueries({ queryKey: ['categories'] }),
    queryClient.invalidateQueries({ queryKey: ['products'] }),
    queryClient.invalidateQueries({ queryKey: ['product'] }),
    queryClient.invalidateQueries({ queryKey: ['admin-products'] }),
  ])
  const save = useMutation({
    mutationFn: () => editing ? adminApi.updateCategory(editing, form) : adminApi.createCategory(form),
    onSuccess: async () => {
      setEditing(null)
      setForm(blankCategory)
      await refresh()
    },
  })
  const remove = useMutation({
    mutationFn: adminApi.deleteCategory,
    onSuccess: async (_result, id) => {
      if (editing === id) {
        setEditing(null)
        setForm(blankCategory)
      }
      await refresh()
    },
  })

  if (query.isLoading) return <Loading />
  if (query.isError) return <ErrorState text={getApiError(query.error)} />
  const busy = save.isPending || remove.isPending
  const error = save.error ?? remove.error

  return <section className="space-y-5">
    <h1 className="text-3xl font-black">Categories</h1>
    {error && <ErrorState text={getApiError(error)} />}
    <form onSubmit={event => { event.preventDefault(); remove.reset(); save.mutate() }} className="grid gap-3 rounded-2xl bg-white p-5 shadow sm:grid-cols-2 xl:grid-cols-4">
      <input required placeholder="Tên danh mục" value={form.name} onChange={event => setForm({ ...form, name: event.target.value })} className="min-w-0 rounded-lg border p-3" />
      <input required placeholder="Slug" value={form.slug} onChange={event => setForm({ ...form, slug: event.target.value })} className="min-w-0 rounded-lg border p-3" />
      <input placeholder="Mô tả" value={form.description} onChange={event => setForm({ ...form, description: event.target.value })} className="min-w-0 rounded-lg border p-3" />
      <select aria-label="Trạng thái danh mục" value={form.status} onChange={event => setForm({ ...form, status: event.target.value })} className="min-w-0 rounded-lg border p-3">
        <option value="ACTIVE">ACTIVE</option><option value="INACTIVE">INACTIVE</option>
      </select>
      <button disabled={busy} className="rounded-lg bg-indigo-600 p-3 font-bold text-white disabled:opacity-50">{editing ? 'Cập nhật' : 'Thêm category'}</button>
    </form>
    <div className="overflow-x-auto rounded-2xl bg-white shadow">
      <table className="w-full text-left text-sm">
        <thead className="bg-slate-100"><tr><th className="p-3">Tên</th><th className="p-3">Slug</th><th className="p-3">Trạng thái</th><th className="p-3">Thao tác</th></tr></thead>
        <tbody>{query.data?.content.map(category => <tr key={category.id} className="border-t">
          <td className="p-3">{category.name}</td><td className="p-3">{category.slug}</td><td className="p-3">{category.status}</td>
          <td className="p-3"><div className="flex gap-2">
            <button disabled={busy} onClick={() => {
              save.reset()
              remove.reset()
              setEditing(category.id)
              setForm({ name: category.name, slug: category.slug, description: category.description || '', status: category.status })
            }} className="text-indigo-700">Sửa</button>
            <button disabled={busy} onClick={() => {
              if (window.confirm('Xóa danh mục này?')) {
                save.reset()
                remove.mutate(category.id)
              }
            }} className="text-red-600">Xóa</button>
          </div></td>
        </tr>)}</tbody>
      </table>
    </div>
  </section>
}

export function AdminOrdersPage() { const query = useQuery({ queryKey: ['admin-orders'], queryFn: () => adminApi.orders({ page: 0, size: 50 }) }); if (query.isLoading) return <Loading />; if (query.isError) return <ErrorState />; return <section className="space-y-5"><h1 className="text-3xl font-black">Orders</h1><div className="overflow-x-auto rounded-2xl bg-white shadow"><table className="w-full text-left text-sm"><thead className="bg-slate-100"><tr><th className="p-3">ID</th><th className="p-3">Status</th><th className="p-3">Tổng</th><th className="p-3">Giao hàng</th><th className="p-3">Chi tiết</th></tr></thead><tbody>{query.data?.content.map(order => <tr key={order.id} className="border-t"><td className="p-3">#{order.id}</td><td className="p-3">{order.status}</td><td className="p-3">{money(order.totalAmount)}</td><td className="p-3">{order.shippingRecipient}</td><td className="p-3"><Link className="text-indigo-700" to={`/admin/orders/${order.id}`}>Mở</Link></td></tr>)}</tbody></table></div></section> }
export function AdminOrderDetailPage() { const { id } = useParams(); const qc = useQueryClient(); const query = useQuery({ queryKey: ['admin-order', id], queryFn: () => adminApi.order(Number(id)) }); const change = useMutation({ mutationFn: (status: string) => adminApi.updateOrderStatus(Number(id), status), onSuccess: updated => { qc.setQueryData(['admin-order', id], updated); void qc.invalidateQueries({ queryKey: ['admin-orders'] }); void qc.invalidateQueries({ queryKey: ['admin-dashboard'] }) } }); if (query.isLoading) return <Loading />; if (query.isError || !query.data) return <ErrorState />; const order = query.data; const next = { PENDING: ['CONFIRMED', 'CANCELLED'], CONFIRMED: ['SHIPPED', 'CANCELLED'], SHIPPED: ['COMPLETED'] }[order.status] || []; return <section className="space-y-5"><h1 className="text-3xl font-black">Order #{order.id}</h1><div className="rounded-2xl bg-white p-6 shadow"><p>Trạng thái: <b className="text-indigo-700">{order.status}</b></p><p>Giao đến: {order.shippingRecipient} · {order.shippingPhone}</p><p>{order.shippingAddress}</p><div className="my-5 border-t pt-4">{order.items.map(item => <p key={item.id} className="flex justify-between border-b py-2"><span>{item.productName} × {item.quantity}</span><b>{money(item.lineTotal)}</b></p>)}</div><p className="text-right text-xl font-black">Tổng: {money(order.totalAmount)}</p>{change.isError && <ErrorState text={getApiError(change.error)} />}<div className="mt-5 flex flex-wrap gap-2">{next.map(status => <button key={status} disabled={change.isPending} onClick={() => change.mutate(status)} className="rounded-lg bg-indigo-600 px-4 py-2 text-white">{status}</button>)}</div></div></section> }

export function AdminUsersPage() { const query = useQuery({ queryKey: ['admin-users'], queryFn: () => adminApi.users({ page: 0, size: 50 }) }); if (query.isLoading) return <Loading />; if (query.isError) return <ErrorState />; return <section className="space-y-5"><h1 className="text-3xl font-black">Users</h1><div className="overflow-x-auto rounded-2xl bg-white shadow"><table className="w-full text-left text-sm"><thead className="bg-slate-100"><tr><th className="p-3">Email</th><th className="p-3">Tên</th><th className="p-3">Role</th><th className="p-3">Status</th></tr></thead><tbody>{query.data?.content.map(user => <tr key={user.id} className="border-t"><td className="p-3">{user.email}</td><td className="p-3">{user.displayName}</td><td className="p-3">{user.roles.join(', ')}</td><td className="p-3">{user.status}</td></tr>)}</tbody></table></div></section> }
