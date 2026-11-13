import { expect, test } from '@playwright/test'
import { createTestUser, getActiveProduct, login } from './helpers'

test('add to cart, update quantity and remove item', async ({ page, request }) => {
  const user = await createTestUser(request)
  const product = await getActiveProduct(request)
  await login(page, user)
  await page.getByRole('link', { name: 'Sản phẩm', exact: true }).click()
  await page.getByRole('button', { name: 'Thêm' }).first().click()
  await page.getByRole('link', { name: 'Giỏ hàng' }).click()
  await expect(page.getByText(product.name)).toBeVisible()
  await page.getByRole('button', { name: '+' }).click()
  await expect(page.getByText(`${Number(product.price).toLocaleString('vi-VN')} ₫ × 2`)).toBeVisible()
  await page.getByRole('button', { name: 'Xóa' }).click()
  await expect(page.getByText('Giỏ hàng đang trống.')).toBeVisible()
})

test('address, checkout and order history/detail use real backend data', async ({ page, request }) => {
  const user = await createTestUser(request)
  const product = await getActiveProduct(request)
  await login(page, user)

  await page.getByRole('link', { name: 'Địa chỉ' }).click()
  await page.getByRole('textbox', { name: 'Nhãn' }).fill('E2E Home')
  await page.getByRole('textbox', { name: 'Người nhận' }).fill('E2E Customer')
  await page.getByRole('textbox', { name: 'Số điện thoại' }).fill('0900000000')
  await page.getByRole('textbox', { name: 'Địa chỉ chi tiết' }).fill(`E2E address ${user.displayName}`)
  await page.getByRole('checkbox', { name: 'Đặt làm mặc định' }).check()
  const addressResponse = page.waitForResponse((response) => response.url().includes('/api/v1/addresses') && response.request().method() === 'POST')
  await page.getByRole('button', { name: 'Lưu địa chỉ' }).click()
  expect((await addressResponse).status()).toBe(201)
  await expect(page.locator('main p').filter({ hasText: 'E2E Customer' }).filter({ hasText: '0900000000' })).toBeVisible()

  await page.getByRole('link', { name: 'Sản phẩm', exact: true }).click()
  await page.getByRole('button', { name: 'Thêm' }).first().click()
  await page.getByRole('link', { name: 'Giỏ hàng' }).click()
  await page.getByRole('link', { name: 'Tiến hành đặt hàng' }).click()
  await page.locator('select').selectOption({ index: 1 })
  await page.getByRole('button', { name: 'Đặt hàng COD' }).click()
  await expect(page).toHaveURL(/\/orders\/\d+/)
  await expect(page.getByText(product.name)).toBeVisible()
  await expect(page.getByText('Tổng:', { exact: false })).toBeVisible()

  await page.locator('a[href="/orders"]').evaluate((anchor) => (anchor as HTMLAnchorElement).click())
  await expect(page.getByRole('heading', { name: 'Đơn hàng của tôi' })).toBeVisible()
  await expect(page.getByText(/Đơn #/)).toBeVisible()
})

test('out-of-stock product is rejected by the real cart API', async ({ request }) => {
  const response = await request.get('/api/v1/products?status=ACTIVE&page=0&size=100&sort=id,ASC')
  const body = await response.json()
  const outOfStock = body.data.content.find((item: { stock: number }) => item.stock === 0)
  expect(outOfStock).toBeTruthy()
  const user = await createTestUser(request)
  const loginResponse = await request.post('/api/v1/auth/login', { data: { email: user.email, password: user.password } })
  const token = (await loginResponse.json()).data.accessToken
  const addResponse = await request.post('/api/v1/cart/items', { headers: { Authorization: `Bearer ${token}` }, data: { productId: outOfStock.id, quantity: 1 } })
  expect(addResponse.status()).toBe(422)
})
