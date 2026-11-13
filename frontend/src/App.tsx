import { BrowserRouter, Route, Routes } from 'react-router-dom'
import { HomePage } from './pages/HomePage'
import { AuthProvider } from './auth/AuthContext'
import { Layout, ProtectedRoute } from './components/Layout'
import { LoginPage, ProfilePage, RegisterPage } from './pages/AuthPages'
import { ProductDetailPage, ProductListPage } from './pages/CatalogPages'
import { CartPage, CheckoutPage, OrderDetailPage, OrdersPage } from './pages/CommercePages'
import { AddressPage } from './pages/AddressPage'
import { AdminCategoriesPage, AdminDashboardPage, AdminLayout, AdminOrderDetailPage, AdminOrdersPage, AdminProductsPage, AdminRoute, AdminUsersPage } from './pages/AdminPages'

export default function App() {
  return <AuthProvider><BrowserRouter><Routes><Route element={<Layout />}><Route path="/" element={<HomePage />} /><Route path="/login" element={<LoginPage />} /><Route path="/register" element={<RegisterPage />} /><Route path="/products" element={<ProductListPage />} /><Route path="/products/:id" element={<ProductDetailPage />} /><Route path="/profile" element={<ProtectedRoute><ProfilePage /></ProtectedRoute>} /><Route path="/addresses" element={<ProtectedRoute><AddressPage /></ProtectedRoute>} /><Route path="/cart" element={<ProtectedRoute><CartPage /></ProtectedRoute>} /><Route path="/checkout" element={<ProtectedRoute><CheckoutPage /></ProtectedRoute>} /><Route path="/orders" element={<ProtectedRoute><OrdersPage /></ProtectedRoute>} /><Route path="/orders/:id" element={<ProtectedRoute><OrderDetailPage /></ProtectedRoute>} /><Route path="/admin" element={<AdminRoute><AdminLayout /></AdminRoute>}><Route index element={<AdminDashboardPage />} /><Route path="products" element={<AdminProductsPage />} /><Route path="categories" element={<AdminCategoriesPage />} /><Route path="orders" element={<AdminOrdersPage />} /><Route path="orders/:id" element={<AdminOrderDetailPage />} /><Route path="users" element={<AdminUsersPage />} /></Route></Route></Routes></BrowserRouter></AuthProvider>
}
