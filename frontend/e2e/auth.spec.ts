import { expect, test } from '@playwright/test'
import { randomUUID } from 'node:crypto'
import { createTestUser, login } from './helpers'

test('register, login, logout and protected route', async ({ page, request }) => {
  const id = randomUUID()
  const user = { email: `e2e-register-${id}@example.com`, password: `E2e-${id}`, displayName: `E2E Register ${id.slice(0, 8)}` }

  await page.goto('/register')
  await page.getByRole('textbox', { name: 'Tên hiển thị' }).fill(user.displayName)
  await page.getByRole('textbox', { name: 'Email' }).fill(user.email)
  await page.getByRole('textbox', { name: /Mật khẩu/ }).fill(user.password)
  await page.getByRole('button', { name: 'Đăng ký' }).click()
  await expect(page.getByRole('button', { name: 'Đăng xuất' })).toBeVisible()
  await expect(page.getByRole('link', { name: user.displayName })).toBeVisible()

  await page.getByRole('button', { name: 'Đăng xuất' }).click()
  await expect(page.getByRole('link', { name: 'Đăng nhập' })).toBeVisible()
  await login(page, user)
  await page.getByRole('button', { name: 'Đăng xuất' }).click()
  await page.goto('/cart')
  await expect(page.getByText('Vui lòng đăng nhập để tiếp tục')).toBeVisible()
  void request
})

test('invalid registration is rejected by browser validation and the real API', async ({ page, request }) => {
  await page.goto('/register')
  await page.getByRole('textbox', { name: 'Tên hiển thị' }).fill('x')
  await page.getByRole('textbox', { name: 'Email' }).fill('invalid-email')
  await page.getByRole('textbox', { name: /Mật khẩu/ }).fill('short')
  await page.getByRole('button', { name: 'Đăng ký' }).click()
  expect(await page.locator('form').evaluate((form) => !(form as HTMLFormElement).checkValidity())).toBeTruthy()
  const response = await request.post('/api/v1/auth/register', { data: { email: 'invalid-email', password: 'short', displayName: 'x' } })
  expect(response.status()).toBe(400)
})

test('customer receives forbidden from an admin endpoint', async ({ page, request }) => {
  const user = await createTestUser(request)
  const loginResponse = await request.post('/api/v1/auth/login', { data: { email: user.email, password: user.password } })
  const token = (await loginResponse.json()).data.accessToken
  const response = await request.get('/api/v1/admin/e2e', { headers: { Authorization: `Bearer ${token}` } })
  expect(response.status()).toBe(403)
  void page
})
