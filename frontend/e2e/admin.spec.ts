import { expect, test } from '@playwright/test'
import { login, type TestUser } from './helpers'
import { randomUUID } from 'node:crypto'

test('admin dashboard, catalog, users and orders use real Admin APIs', async ({ page, request }) => {
  const email = process.env.E2E_ADMIN_EMAIL
  const password = process.env.E2E_ADMIN_PASSWORD
  expect(email, 'E2E_ADMIN_EMAIL must be provided by the dev-only provisioning environment').toBeTruthy()
  expect(password, 'E2E_ADMIN_PASSWORD must be provided by the dev-only provisioning environment').toBeTruthy()
  await login(page, { email: email!, password: password!, displayName: 'Development Administrator' })

  await page.locator('a[href="/admin"]').evaluate(anchor => (anchor as HTMLAnchorElement).click())
  await expect(page.getByRole('heading', { name: 'Dashboard' })).toBeVisible()
  await expect(page.getByRole('main').getByText('Sản phẩm', { exact: true })).toBeVisible()
  await expect(page.getByText('Doanh thu')).toBeVisible()

  for (const link of ['Products', 'Categories', 'Orders', 'Users']) {
    await page.getByRole('link', { name: link, exact: true }).click()
    await expect(page.getByRole('heading', { name: link })).toBeVisible()
  }

  const id = randomUUID().replaceAll('-', '').slice(0, 12)
  await page.getByRole('link', { name: 'Categories', exact: true }).click()
  await page.getByPlaceholder('Tên danh mục').fill(`E2E Admin Category ${id}`)
  await page.getByPlaceholder('Slug').fill(`e2e-admin-category-${id}`)
  await page.getByPlaceholder('Mô tả').fill('Created by admin E2E and removed after verification')
  await page.getByRole('button', { name: 'Thêm category' }).click()
  await expect(page.getByText(`E2E Admin Category ${id}`)).toBeVisible()

  await page.getByRole('link', { name: 'Products', exact: true }).click()
  await page.getByPlaceholder('Tên sản phẩm').fill(`E2E Admin Product ${id}`)
  await page.getByPlaceholder('Slug').fill(`e2e-admin-product-${id}`)
  await page.getByPlaceholder('SKU').fill(`E2E-ADMIN-${id}`)
  await page.getByPlaceholder('Giá').fill('123.45')
  await page.getByPlaceholder('Tồn kho').fill('3')
  await page.getByPlaceholder('Mô tả').fill('Created by admin E2E')
  await page.locator('select').first().selectOption({ label: `E2E Admin Category ${id}` })
  await page.getByRole('button', { name: 'Thêm sản phẩm' }).click()
  await expect(page.getByText(`E2E Admin Product ${id}`)).toBeVisible()

  await page.getByRole('link', { name: 'Users', exact: true }).click()
  await expect(page.locator('table tbody tr').first()).toBeVisible()
  await page.getByRole('link', { name: 'Orders', exact: true }).click()
  await expect(page.locator('table')).toBeVisible()

  void request
})

test('customer is rejected by the frontend admin guard', async ({ page, request }) => {
  const id = randomUUID()
  const user: TestUser = { email: `e2e-customer-${id}@example.com`, password: `E2e-${id}`, displayName: `E2E Customer ${id.slice(0, 8)}` }
  const response = await request.post('/api/v1/auth/register', { data: user })
  expect(response.status()).toBe(201)
  await login(page, user)
  await page.evaluate(() => { history.pushState({}, '', '/admin'); window.dispatchEvent(new PopStateEvent('popstate')) })
  await expect(page.getByText(/403|không có quyền/i)).toBeVisible()
})
