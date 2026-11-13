import { expect, type APIRequestContext, type Page } from '@playwright/test'
import { randomUUID } from 'node:crypto'

export type TestUser = { email: string; password: string; displayName: string }

export async function createTestUser(request: APIRequestContext): Promise<TestUser> {
  const id = randomUUID()
  const user = { email: `e2e-${id}@example.com`, password: `E2e-${id}`, displayName: `E2E Customer ${id.slice(0, 8)}` }
  const response = await request.post('/api/v1/auth/register', { data: user })
  expect(response.status()).toBe(201)
  return user
}

export async function login(page: Page, user: TestUser) {
  await page.goto('/login')
  await page.getByRole('textbox', { name: 'Email' }).fill(user.email)
  await page.getByRole('textbox', { name: /Mật khẩu/ }).fill(user.password)
  await page.getByRole('button', { name: 'Đăng nhập' }).click()
  await expect(page.getByRole('button', { name: 'Đăng xuất' })).toBeVisible()
}

export async function getActiveProduct(request: APIRequestContext) {
  const response = await request.get('/api/v1/products?status=ACTIVE&page=0&size=100&sort=createdAt,DESC')
  expect(response.ok()).toBeTruthy()
  const body = await response.json()
  const product = body.data.content.find((item: { stock: number }) => item.stock > 0)
  expect(product).toBeTruthy()
  return product
}
