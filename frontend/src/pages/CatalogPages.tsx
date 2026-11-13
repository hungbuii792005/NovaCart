import { useQuery } from '@tanstack/react-query'
import { Link, useParams, useSearchParams } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import { cartApi, catalogApi } from '../api/services'
import { EmptyState, ErrorState, Loading, ProductCard } from '../components/Ui'

export function ProductListPage() {
  const [params, setParams] = useSearchParams()
  const { user } = useAuth()
  const keyword = params.get('keyword') || ''
  const categoryId = params.get('categoryId') || ''
  const minPrice = params.get('minPrice') || ''
  const maxPrice = params.get('maxPrice') || ''
  const sort = params.get('sort') || 'createdAt,DESC'
  const page = Number(params.get('page') || 0)
  const products = useQuery({
    queryKey: ['products', keyword, categoryId, minPrice, maxPrice, sort, page],
    queryFn: () => catalogApi.products({ keyword, categoryId: categoryId || undefined, minPrice: minPrice || undefined, maxPrice: maxPrice || undefined, status: 'ACTIVE', page, size: 12, sort }),
  })
  const categories = useQuery({ queryKey: ['categories'], queryFn: catalogApi.categories })
  const apply = (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setParams({ keyword: String(form.get('keyword') || ''), categoryId: String(form.get('categoryId') || ''), minPrice: String(form.get('minPrice') || ''), maxPrice: String(form.get('maxPrice') || ''), sort: String(form.get('sort') || sort), page: '0' })
  }
  const add = async (productId: number) => {
    if (!user) { window.location.href = '/login'; return }
    try { await cartApi.add({ productId, quantity: 1 }); window.alert('Đã thêm vào giỏ hàng') } catch (error: any) { window.alert(error.response?.data?.message || 'Không thể thêm sản phẩm') }
  }
  return <section className="space-y-6"><div><h1 className="text-3xl font-black">Sản phẩm</h1><p className="text-slate-500">Tìm kiếm và lọc sản phẩm từ dữ liệu thật.</p></div><form onSubmit={apply} className="grid gap-3 rounded-2xl bg-white p-4 shadow md:grid-cols-5"><input name="keyword" defaultValue={keyword} placeholder="Tìm theo tên…" className="rounded-lg border p-3"/><select name="categoryId" defaultValue={categoryId} className="rounded-lg border p-3"><option value="">Tất cả danh mục</option>{categories.data?.content.map(category => <option key={category.id} value={category.id}>{category.name}</option>)}</select><input name="minPrice" defaultValue={minPrice} type="number" min="0" placeholder="Giá từ" className="rounded-lg border p-3"/><input name="maxPrice" defaultValue={maxPrice} type="number" min="0" placeholder="Giá đến" className="rounded-lg border p-3"/><select name="sort" defaultValue={sort} className="rounded-lg border p-3"><option value="createdAt,DESC">Mới nhất</option><option value="price,ASC">Giá tăng dần</option><option value="price,DESC">Giá giảm dần</option><option value="name,ASC">Tên A-Z</option></select><button className="rounded-lg bg-indigo-600 p-3 font-bold text-white md:col-span-5">Áp dụng bộ lọc</button></form>{products.isLoading ? <Loading/> : products.isError ? <ErrorState/> : !products.data?.content.length ? <EmptyState text="Chưa có sản phẩm phù hợp."/> : <><div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-4">{products.data.content.map(product => <ProductCard key={product.id} product={product} onAdd={add}/>)}</div><div className="flex justify-center gap-4"><button disabled={products.data.number <= 0} onClick={() => setParams({ ...Object.fromEntries(params), page: String(products.data!.number - 1) })} className="rounded-lg border px-4 py-2">Trước</button><span className="py-2">Trang {products.data.number + 1}/{products.data.totalPages}</span><button disabled={products.data.number >= products.data.totalPages - 1} onClick={() => setParams({ ...Object.fromEntries(params), page: String(products.data!.number + 1) })} className="rounded-lg border px-4 py-2">Sau</button></div></>}</section>
}

export function ProductDetailPage() {
  const { id } = useParams()
  const query = useQuery({ queryKey: ['product', id], queryFn: () => catalogApi.product(id!) })
  if (query.isLoading) return <Loading/>
  if (query.isError || !query.data) return <ErrorState/>
  const product = query.data
  return <article className="rounded-2xl bg-white p-6 shadow md:flex md:gap-10"><div className="flex h-80 flex-1 items-center justify-center bg-slate-100 text-slate-400">{product.images?.[0]?.imageUrl ? <img className="h-full w-full object-contain" src={product.images[0].imageUrl} alt={product.name}/> : 'Chưa có hình ảnh'}</div><div className="flex-1 space-y-4 p-4"><Link to="/products" className="text-sm text-indigo-700">← Quay lại</Link><h1 className="text-3xl font-black">{product.name}</h1><p className="text-slate-500">{product.description || 'Sản phẩm chất lượng từ NovaCart.'}</p><p className="text-2xl font-black text-indigo-700">{Number(product.price).toLocaleString('vi-VN')} ₫</p><p>Còn lại: {product.stock}</p></div></article>
}
