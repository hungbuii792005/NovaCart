export type User = { id: number; email: string; displayName: string; role: string }
export type Product = { id: number; categoryId: number; categoryName: string; name: string; slug: string; sku: string; description?: string; price: number; stock: number; status: string; images: { id: number; imageUrl: string; altText?: string; sortOrder: number }[] }
export type Category = { id: number; name: string; slug: string; description?: string; status: string }
export type Address = { id: number; label: string; recipient: string; phone: string; addressLine: string; defaultAddress: boolean }
export type Cart = { id: number; items: { id: number; productId: number; productName: string; sku: string; status: string; unitPrice: number; quantity: number; lineTotal: number }[]; totalAmount: number }
export type Order = { id: number; status: string; paymentMethod: string; subtotal: number; totalAmount: number; shippingRecipient: string; shippingPhone: string; shippingAddress: string; checkoutKey: string; createdAt: string; items: { id: number; productId: number; productName: string; unitPrice: number; quantity: number; lineTotal: number }[] }
export type Page<T> = { content: T[]; page: number; number: number; size: number; totalElements: number; totalPages: number; sort?: string[] }
