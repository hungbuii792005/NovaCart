import { apiClient } from './client'; import type { ApiResponse } from './client'
import type { Address, AdminUser, Cart, Category, Dashboard, Order, Page, Product, User } from '../types'
export type AuthResult = { accessToken: string; expiresIn: number; user: User }
const data = async <T>(p: Promise<{ data: ApiResponse<T> }>) => {
  const raw = (await p).data.data as T & { page?: number; number?: number }
  const value = raw
  if (value && typeof value === 'object' && 'page' in value && !('number' in value)) value.number = value.page
  return value as T
}
export const authApi = { login: (body: object) => data<AuthResult>(apiClient.post('/auth/login', body)), register: (body: object) => data<AuthResult>(apiClient.post('/auth/register', body)), me: () => data<User>(apiClient.get('/users/me')) }
export const catalogApi = { categories: () => data<Page<Category>>(apiClient.get('/categories', { params: { page: 0, size: 100 } })), products: (params: object) => data<Page<Product>>(apiClient.get('/products', { params })), product: (id: string) => data<Product>(apiClient.get(`/products/${id}`)) }
export const addressApi = { list: () => data<Address[]>(apiClient.get('/addresses')), create: (body: object) => data<Address>(apiClient.post('/addresses', body)), update: (id: number, body: object) => data<Address>(apiClient.put(`/addresses/${id}`, body)), remove: (id: number) => apiClient.delete(`/addresses/${id}`) }
export const cartApi = { get: () => data<Cart>(apiClient.get('/cart')), add: (body: object) => data<Cart>(apiClient.post('/cart/items', body)), update: (id: number, body: object) => data<Cart>(apiClient.put(`/cart/items/${id}`, body)), remove: (id: number) => apiClient.delete(`/cart/items/${id}`), clear: () => apiClient.delete('/cart') }
export const orderApi = { checkout: (body: object) => data<Order>(apiClient.post('/checkout', body)), list: async () => { const orders = await data<Order[]>(apiClient.get('/orders', { params: { page: 0, size: 20 } })); return { content: orders, page: 0, number: 0, size: orders.length, totalElements: orders.length, totalPages: orders.length ? 1 : 0 } as Page<Order> }, get: (id: string) => data<Order>(apiClient.get(`/orders/${id}`)) }
export const adminApi = {
  dashboard: () => data<Dashboard>(apiClient.get('/admin/dashboard')),
  products: (params: object) => data<Page<Product>>(apiClient.get('/admin/products', { params })),
  createProduct: (body: object) => data<Product>(apiClient.post('/products', body)),
  updateProduct: (id: number, body: object) => data<Product>(apiClient.put(`/products/${id}`, body)),
  deleteProduct: (id: number) => apiClient.delete(`/products/${id}`),
  createCategory: (body: object) => data<Category>(apiClient.post('/categories', body)),
  updateCategory: (id: number, body: object) => data<Category>(apiClient.put(`/categories/${id}`, body)),
  deleteCategory: (id: number) => apiClient.delete(`/categories/${id}`),
  orders: (params: object) => data<Page<Order>>(apiClient.get('/admin/orders', { params })),
  order: (id: number) => data<Order>(apiClient.get(`/admin/orders/${id}`)),
  updateOrderStatus: (id: number, status: string) => data<Order>(apiClient.patch(`/admin/orders/${id}/status`, { status })),
  users: (params: object) => data<Page<AdminUser>>(apiClient.get('/admin/users', { params })),
}
