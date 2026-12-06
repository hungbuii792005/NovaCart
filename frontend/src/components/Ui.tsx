import { Link } from 'react-router-dom'
import type { Product } from '../types'

export const Loading = () => <div className="py-12 text-center text-slate-500">Đang tải dữ liệu…</div>
export const EmptyState = ({ text }: { text: string }) => <div className="rounded-xl border border-dashed bg-white p-10 text-center text-slate-500">{text}</div>
export const ErrorState = ({ text = 'Không thể tải dữ liệu.' }: { text?: string }) => <div role="alert" className="rounded-xl border border-red-200 bg-red-50 p-4 text-red-700">{text}</div>
const placeholder = '/product-placeholder.svg'
export function ProductImage({ src, alt, className = 'h-full w-full object-contain' }: { src?: string; alt: string; className?: string }) {
  return <img key={src} className={className} src={src || placeholder} alt={alt} onError={event => {
    const img = event.currentTarget
    if (img.getAttribute('src') !== placeholder) img.src = placeholder
  }} />
}
export function ProductCard({ product, onAdd }: { product: Product; onAdd: (id: number) => void }) {
  return <article className="overflow-hidden rounded-2xl border bg-white shadow-sm transition hover:-translate-y-1 hover:shadow-lg">
    <div className="flex h-48 items-center justify-center bg-slate-100">
      <ProductImage src={product.images?.[0]?.imageUrl} alt={product.images?.[0]?.altText || product.name} />
    </div>
    <div className="space-y-2 p-4">
      <h3 className="break-words font-bold">{product.name}</h3>
      <p className="text-sm text-slate-500">{product.categoryName}</p>
      <p className="font-bold text-indigo-700">{Number(product.price).toLocaleString('vi-VN')} ₫</p>
      <div className="flex gap-2">
        <Link to={`/products/${product.id}`} className="flex-1 rounded-lg border px-3 py-2 text-center text-sm">Chi tiết</Link>
        <button onClick={() => onAdd(product.id)} disabled={product.stock === 0} className="rounded-lg bg-indigo-600 px-3 py-2 text-sm text-white disabled:bg-slate-400">
          {product.stock === 0 ? 'Hết hàng' : 'Thêm'}
        </button>
      </div>
    </div>
  </article>
}
