import { expect, test, type APIRequestContext } from '@playwright/test'
import { randomUUID } from 'node:crypto'
import { createTestUser, login, type TestUser } from './helpers'
import type { Address, Cart, Order, Product } from '../src/types'

const addressBody = { label: 'Địa chỉ kiểm thử', recipient: 'QA Customer', phone: '+84 901 234 567', addressLine: '10 QA Street', defaultAddress: true }

async function authorization(request: APIRequestContext, credentials: Pick<TestUser, 'email' | 'password'>) {
  const response = await request.post('/api/v1/auth/login', { data: { email: credentials.email, password: credentials.password } })
  expect(response.status()).toBe(200)
  return { Authorization: `Bearer ${(await response.json()).data.accessToken}` }
}

function adminUser() {
  expect(process.env.E2E_ADMIN_EMAIL).toBeTruthy()
  expect(process.env.E2E_ADMIN_PASSWORD).toBeTruthy()
  return { email: process.env.E2E_ADMIN_EMAIL!, password: process.env.E2E_ADMIN_PASSWORD!, displayName: 'Development Administrator' }
}

async function createProduct(request: APIRequestContext, baseURL: string, stock: number) {
  const headers = await authorization(request, adminUser())
  const slug = `regression-${randomUUID()}`
  const category = await request.post('/api/v1/categories', { headers, data: { name: slug, slug, status: 'ACTIVE' } })
  expect(category.status()).toBe(201)
  const categoryId: number = (await category.json()).data.id
  const imageUrl = new URL('/product-placeholder.svg', baseURL).href
  const response = await request.post('/api/v1/products', { headers, data: {
    categoryId, name: `QA ${slug}`, slug, sku: slug, price: 123.45, stock, status: 'ACTIVE',
    images: [{ imageUrl, altText: 'QA catalog image', sortOrder: 0 }],
  } })
  expect(response.status()).toBe(201)
  return (await response.json()).data as Product
}

test('concurrent cart writes and checkout retries preserve one order and accurate stock', async ({ request, baseURL }) => {
  const product = await createProduct(request, baseURL!, 8)
  const headers = await authorization(request, await createTestUser(request))
  const requests = await Promise.all(Array.from({ length: 2 }, () =>
    request.post('/api/v1/cart/items', { headers, data: { productId: product.id, quantity: 1 } })))
  expect(requests.map(response => response.status())).toEqual([201, 201])

  const cart: Cart = (await (await request.get('/api/v1/cart', { headers })).json()).data
  expect(cart.items[0].quantity).toBe(2)
  expect(cart.totalAmount).toBe(246.9)
  const detail = await request.get(`/api/v1/products/${product.id}`)
  expect((await detail.json()).data.stock).toBe(8)

  const addressResponse = await request.post('/api/v1/addresses', { headers, data: addressBody })
  expect(addressResponse.status()).toBe(201)
  const address: Address = (await addressResponse.json()).data
  const checkout = (idempotencyKey: string) =>
    request.post('/api/v1/checkout', { headers, data: { addressId: address.id, paymentMethod: 'COD', idempotencyKey } })
  const key = randomUUID()
  const concurrent = await Promise.all([checkout(key), checkout(key)])
  expect(concurrent.map(response => response.status())).toEqual([201, 201])
  const history: Order[] = (await (await request.get('/api/v1/orders', { headers })).json()).data
  expect(history).toHaveLength(1)
  for (const response of concurrent) {
    expect((await response.json()).data.id).toBe(history[0].id)
  }
  expect(history[0].totalAmount).toBe(246.9)
  expect(history[0].items[0]).toMatchObject({ quantity: 2, unitPrice: 123.45, lineTotal: 246.9 })
  expect((await (await request.get(`/api/v1/products/${product.id}`)).json()).data.stock).toBe(6)
  const newCart = await request.post('/api/v1/cart/items', { headers, data: { productId: product.id, quantity: 1 } })
  expect(newCart.status()).toBe(201)
  const distinct = await Promise.all([checkout(randomUUID()), checkout(randomUUID())])
  expect(distinct.map(response => response.status()).sort()).toEqual([201, 422])
  expect((await (await request.get('/api/v1/orders', { headers })).json()).data).toHaveLength(2)
  expect((await (await request.get(`/api/v1/products/${product.id}`)).json()).data.stock).toBe(5)
  expect((await (await request.get('/api/v1/cart', { headers })).json()).data.items).toEqual([])
  const other = await authorization(request, await createTestUser(request))
  expect((await request.get(`/api/v1/orders/${history[0].id}`, { headers: other })).status()).toBe(404)
})

test('customer navigation preserves JWT and a different login only sees its own addresses', async ({ page, request, baseURL }) => {
  const product = await createProduct(request, baseURL!, 1)
  const first = await createTestUser(request)
  const second = await createTestUser(request)
  const headers = await authorization(request, first)
  const address = await request.post('/api/v1/addresses', { headers, data: addressBody })
  expect(address.status()).toBe(201)
  const added = await request.post('/api/v1/cart/items', { headers, data: { productId: product.id, quantity: 1 } })
  expect(added.status()).toBe(201)

  await login(page, first)
  await page.getByRole('link', { name: 'Xem sản phẩm' }).click()
  const card = page.getByRole('article').filter({ hasText: product.name })
  await card.getByRole('link', { name: 'Chi tiết' }).click()
  await expect(page.getByRole('heading', { name: product.name })).toBeVisible()
  await expect(page.getByRole('button', { name: 'Đăng xuất' })).toBeVisible()
  await page.getByRole('link', { name: 'Giỏ hàng', exact: true }).click()
  const pageErrors: string[] = []
  page.on('pageerror', error => pageErrors.push(error.message))
  await page.getByRole('button', { name: '+', exact: true }).click()
  await expect(page.getByRole('alert')).toBeVisible()

  await page.getByRole('link', { name: 'Địa chỉ', exact: true }).click()
  await expect(page.getByText(addressBody.label, { exact: false })).toBeVisible()
  await page.getByPlaceholder('Người nhận').fill('QA Validation')
  await page.getByPlaceholder('Số điện thoại').fill('x')
  await page.getByPlaceholder('Địa chỉ chi tiết').fill('10 QA Street')
  await page.getByRole('button', { name: 'Lưu địa chỉ' }).click()
  await expect(page.getByRole('alert')).toContainText(/7.*15/)
  expect(pageErrors).toEqual([])

  await page.getByRole('button', { name: 'Đăng xuất' }).click()
  await page.getByRole('link', { name: 'Vui lòng đăng nhập để tiếp tục' }).click()
  await page.getByPlaceholder('Email').fill(second.email)
  await page.locator('input[type=password]').fill(second.password)
  await page.getByRole('button', { name: 'Đăng nhập', exact: true }).click()
  await expect(page.getByRole('button', { name: 'Đăng xuất' })).toBeVisible()

  let finishAddressRequest: () => void = () => {}
  const waitForAddressRequest = new Promise<void>(resolve => { finishAddressRequest = resolve })
  await page.route('**/api/v1/addresses', async route => { await waitForAddressRequest; await route.continue() })
  try {
    await page.getByRole('link', { name: 'Địa chỉ', exact: true }).click()
    await expect(page.getByText('Đang tải dữ liệu…')).toBeVisible()
    await expect(page.getByText(addressBody.label, { exact: false })).toHaveCount(0)
  } finally {
    finishAddressRequest()
  }
  await expect(page.getByText('Bạn chưa có địa chỉ.')).toBeVisible()
  await page.setViewportSize({ width: 375, height: 812 })
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(375)
})

test('admin updates an existing price and keeps images on mobile and desktop', async ({ page, request, baseURL }) => {
  const product = await createProduct(request, baseURL!, 3)
  await login(page, adminUser())
  await page.getByRole('link', { name: 'Admin', exact: true }).click()
  await expect(page.getByRole('heading', { name: 'Dashboard' })).toBeVisible()
  await page.getByRole('link', { name: 'Products', exact: true }).click()
  const row = page.getByRole('row').filter({ hasText: product.sku })
  await row.getByRole('button', { name: 'Sửa' }).click()
  await page.getByPlaceholder('Giá', { exact: true }).fill('124.50')
  const saving = page.waitForResponse(response => response.request().method() === 'PUT' && response.url().endsWith(`/products/${product.id}`))
  await page.getByRole('button', { name: 'Cập nhật' }).click()
  expect((await saving).status()).toBe(200)
  const detail = await request.get(`/api/v1/products/${product.id}`)
  const saved: Product = (await detail.json()).data
  expect(saved.price).toBe(124.5)
  expect(saved.images).toEqual(product.images)
  await page.setViewportSize({ width: 375, height: 812 })
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(375)
})

test('catalog restores the category from the URL, filters decimals, and hides inactive detail', async ({ page, request, baseURL }) => {
  const product = await createProduct(request, baseURL!, 3)
  await page.goto(`/products?categoryId=${product.categoryId}&keyword=${product.sku}`)
  await expect(page.getByRole('heading', { name: product.name })).toBeVisible()
  await expect(page.getByRole('combobox', { name: 'Danh mục' })).toHaveValue(String(product.categoryId))
  await page.getByPlaceholder('Giá từ').fill('100.50')
  await page.getByPlaceholder('Giá đến').fill('123.45')
  await page.getByRole('button', { name: 'Áp dụng bộ lọc' }).click()
  await expect(page).toHaveURL(/maxPrice=123\.45/)
  await expect(page.getByRole('heading', { name: product.name })).toBeVisible()

  await page.getByPlaceholder('Giá từ').fill('200.50')
  const invalidRange = page.waitForResponse(response => response.url().includes('minPrice=200.50'))
  await page.getByRole('button', { name: 'Áp dụng bộ lọc' }).click()
  expect((await invalidRange).status()).toBe(422)
  await expect(page.getByRole('alert')).toBeVisible({ timeout: 3000 })

  const detailPath = `/api/v1/products/${product.id}`
  expect((await request.get(detailPath)).status()).toBe(200)
  const headers = await authorization(request, adminUser())
  const update = await request.put(detailPath, { headers, data: {
    categoryId: product.categoryId, name: product.name, slug: product.slug, sku: product.sku,
    price: product.price, stock: product.stock, status: 'INACTIVE', images: product.images,
  } })
  expect(update.status()).toBe(200)
  expect((await request.get(detailPath)).status()).toBe(404)
  const adminListing = await request.get('/api/v1/admin/products', { headers, params: { keyword: product.sku, status: 'INACTIVE' } })
  expect(adminListing.status()).toBe(200)
  expect((await adminListing.json()).data.content[0].id).toBe(product.id)
})

test('admin edits catalog images and the storefront hides inactive category options', async ({ page, request, baseURL }) => {
  const product = await createProduct(request, baseURL!, 3)
  const detailPath = `/api/v1/products/${product.id}`
  expect((await request.get(detailPath)).status()).toBe(200)
  await login(page, adminUser())
  await page.getByRole('link', { name: 'Admin', exact: true }).click()
  await page.getByRole('link', { name: 'Products', exact: true }).click()
  const productRow = page.getByRole('row').filter({ hasText: product.sku })
  await productRow.getByRole('button', { name: 'Sửa' }).click()
  await expect(page.getByRole('textbox', { name: 'Đường dẫn ảnh 1' })).toHaveValue(product.images[0].imageUrl)
  await page.getByRole('textbox', { name: 'Đường dẫn ảnh 1' }).fill('/products/../product-placeholder.svg')
  const invalidImage = page.waitForResponse(response => response.request().method() === 'PUT' && response.url().endsWith(detailPath))
  await page.getByRole('button', { name: 'Cập nhật' }).click()
  expect((await invalidImage).status()).toBe(400)
  await expect(page.getByRole('alert')).toBeVisible()

  const imageUrl = '/products/catalog/desk-lamp.webp'
  await page.getByRole('textbox', { name: 'Đường dẫn ảnh 1' }).fill(imageUrl)
  await page.getByRole('textbox', { name: 'Mô tả ảnh 1' }).fill('QA desk lamp')
  await page.getByRole('button', { name: 'Thêm ảnh' }).click()
  await page.getByRole('textbox', { name: 'Đường dẫn ảnh 2' }).fill('/products/catalog/ceramic-mug.webp')
  const validImages = page.waitForResponse(response => response.request().method() === 'PUT' && response.url().endsWith(detailPath))
  await page.getByRole('button', { name: 'Cập nhật' }).click()
  expect((await validImages).status()).toBe(200)
  const saved: Product = (await (await request.get(detailPath)).json()).data
  expect(saved.images).toMatchObject([
    { imageUrl, altText: 'QA desk lamp', sortOrder: 0 },
    { imageUrl: '/products/catalog/ceramic-mug.webp', sortOrder: 1 },
  ])

  await page.getByRole('link', { name: 'Categories', exact: true }).click()
  const categoryRow = page.getByRole('row').filter({ hasText: product.categoryName })
  await categoryRow.getByRole('button', { name: 'Sửa' }).click()
  await page.getByRole('combobox', { name: 'Trạng thái danh mục' }).selectOption('INACTIVE')
  await page.getByRole('button', { name: 'Cập nhật' }).click()
  await expect(categoryRow.getByText('INACTIVE')).toBeVisible()
  await page.getByRole('link', { name: 'Sản phẩm', exact: true }).click()
  const categoryFilter = page.getByRole('combobox', { name: 'Danh mục', exact: true })
  await expect(categoryFilter.locator(`option[value="${product.categoryId}"]`)).toHaveCount(0)
  const card = page.getByRole('article').filter({ hasText: product.name })
  await card.getByRole('link', { name: 'Chi tiết' }).click()
  const image = page.getByRole('img', { name: 'QA desk lamp' })
  await expect(image).toHaveAttribute('src', imageUrl)
  await expect.poll(() => image.evaluate((img: HTMLImageElement) => img.naturalWidth)).toBeGreaterThan(0)
})
