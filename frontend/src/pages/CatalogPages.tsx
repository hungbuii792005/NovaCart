import { useState, type FormEvent } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import { getApiError } from '../api/client'
import { cartApi, catalogApi } from '../api/services'
import { EmptyState, ErrorState, Loading, ProductCard, ProductImage } from '../components/Ui'
import type { Category } from '../types'

type Filters = {
  keyword: string
  categoryId: string
  minPrice: string
  maxPrice: string
  sort: string
}

function ProductFilters({ filters, categories, apply }: { filters: Filters; categories: Category[]; apply: (filters: Filters) => void }) {
  const [categoryId, setCategoryId] = useState(filters.categoryId)
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const fields = new FormData(event.currentTarget)
    apply({
      keyword: String(fields.get('keyword') ?? ''),
      categoryId,
      minPrice: String(fields.get('minPrice') ?? ''),
      maxPrice: String(fields.get('maxPrice') ?? ''),
      sort: String(fields.get('sort') ?? filters.sort),
    })
  }

  const inputStyle = 'min-w-0 rounded-lg border p-3'
  return <form onSubmit={submit} className="grid gap-3 rounded-2xl bg-white p-4 shadow md:grid-cols-5">
    <input name="keyword" defaultValue={filters.keyword} placeholder="Tìm theo tên…" className={inputStyle} />
    <select name="categoryId" aria-label="Danh mục" value={categoryId} onChange={event => setCategoryId(event.target.value)} className={inputStyle}>
      <option value="">Tất cả danh mục</option>
      {categories.map(category => <option key={category.id} value={category.id}>{category.name}</option>)}
    </select>
    <input name="minPrice" defaultValue={filters.minPrice} type="number" min="0" step="0.01" placeholder="Giá từ" className={inputStyle} />
    <input name="maxPrice" defaultValue={filters.maxPrice} type="number" min="0" step="0.01" placeholder="Giá đến" className={inputStyle} />
    <select name="sort" aria-label="Sắp xếp" defaultValue={filters.sort} className={inputStyle}>
      <option value="createdAt,DESC">Mới nhất</option><option value="price,ASC">Giá tăng dần</option><option value="price,DESC">Giá giảm dần</option><option value="name,ASC">Tên A-Z</option>
    </select>
    <button className="rounded-lg bg-indigo-600 p-3 font-bold text-white md:col-span-5">Áp dụng bộ lọc</button>
  </form>
}

export function ProductListPage() {
  const [params, setParams] = useSearchParams()
  const { user } = useAuth()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const filters: Filters = {
    keyword: params.get('keyword') || '',
    categoryId: params.get('categoryId') || '',
    minPrice: params.get('minPrice') || '',
    maxPrice: params.get('maxPrice') || '',
    sort: params.get('sort') || 'createdAt,DESC',
  }
  const page = Number(params.get('page') || 0)
  const products = useQuery({
    queryKey: ['products', filters, page],
    queryFn: () => catalogApi.products({
      ...filters,
      categoryId: filters.categoryId || undefined,
      minPrice: filters.minPrice || undefined,
      maxPrice: filters.maxPrice || undefined,
      status: 'ACTIVE',
      page,
      size: 12,
    }),
  })
  const categories = useQuery({ queryKey: ['categories'], queryFn: catalogApi.categories })
  const add = async (productId: number) => {
    if (!user) {
      navigate('/login')
      return
    }
    try {
      await cartApi.add({ productId, quantity: 1 })
      void queryClient.invalidateQueries({ queryKey: ['cart', user.id] })
      window.alert('Đã thêm vào giỏ hàng')
    } catch (error) {
      window.alert(getApiError(error, 'Không thể thêm sản phẩm.'))
    }
  }

  const results = products.data
  const goToPage = (next: number) => setParams({ ...Object.fromEntries(params), page: String(next) })
  return <section className="space-y-6">
    <div><h1 className="text-3xl font-black">Sản phẩm</h1><p className="text-slate-500">Tìm kiếm và lọc sản phẩm từ dữ liệu thật.</p></div>
    <ProductFilters key={JSON.stringify(filters)} filters={filters} categories={categories.data?.content.filter(category => category.status === 'ACTIVE') ?? []} apply={values => setParams({ ...values, page: '0' })} />
    {categories.isError && <ErrorState text={getApiError(categories.error, 'Không thể tải danh mục.')} />}
    {products.isLoading ? <Loading /> : products.isError ? <ErrorState text={getApiError(products.error)} /> :
      !results?.content.length ? <EmptyState text="Chưa có sản phẩm phù hợp." /> : <>
        <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
          {results.content.map(product => <ProductCard key={product.id} product={product} onAdd={add} />)}
        </div>
        <div className="flex justify-center gap-4">
          <button disabled={results.number <= 0} onClick={() => goToPage(results.number - 1)} className="rounded-lg border px-4 py-2">Trước</button>
          <span className="py-2">Trang {results.number + 1}/{results.totalPages}</span>
          <button disabled={results.number >= results.totalPages - 1} onClick={() => goToPage(results.number + 1)} className="rounded-lg border px-4 py-2">Sau</button>
        </div>
      </>}
  </section>
}

export function ProductDetailPage() {
  const { id } = useParams()
  const query = useQuery({ queryKey: ['product', id], queryFn: () => catalogApi.product(id!) })
  if (query.isLoading) return <Loading />
  if (query.isError || !query.data) return <ErrorState text={getApiError(query.error)} />

  const product = query.data
  return <article className="rounded-2xl bg-white p-6 shadow md:flex md:gap-10">
    <div className="flex h-80 flex-1 items-center justify-center bg-slate-100">
      <ProductImage src={product.images?.[0]?.imageUrl} alt={product.images?.[0]?.altText || product.name} className="h-full w-full object-contain" />
    </div>
    <div className="min-w-0 flex-1 space-y-4 p-4">
      <Link to="/products" className="text-sm text-indigo-700">← Quay lại</Link>
      <h1 className="break-words text-3xl font-black">{product.name}</h1>
      <p className="break-words text-slate-500">{product.description || 'Sản phẩm chất lượng từ NovaCart.'}</p>
      <p className="text-2xl font-black text-indigo-700">{Number(product.price).toLocaleString('vi-VN')} ₫</p>
      <p>{product.stock > 0 ? `Còn lại: ${product.stock}` : 'Hết hàng'}</p>
    </div>
  </article>
}
