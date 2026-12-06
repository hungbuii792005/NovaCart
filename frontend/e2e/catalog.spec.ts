import { expect, test } from '@playwright/test'

test('product list, search, filter, sorting, pagination and detail', async ({ page, request }) => {
  const productsResponse = await request.get('/api/v1/products?keyword=Nova&status=ACTIVE&page=0&size=12&sort=createdAt,DESC')
  expect(productsResponse.ok()).toBeTruthy()
  const searchProduct = (await productsResponse.json()).data.content[0]
  expect(searchProduct).toBeTruthy()
  const categoriesResponse = await request.get('/api/v1/categories?page=0&size=1')
  expect(categoriesResponse.ok()).toBeTruthy()
  const category = (await categoriesResponse.json()).data.content[0]
  expect(category).toBeTruthy()

  await page.goto('/products')
  await expect(page.getByRole('heading', { name: 'Sản phẩm' })).toBeVisible()
  await expect(page.locator('article img').first()).toBeVisible()
  const listing = await request.get('/api/v1/products?status=ACTIVE&page=0&size=12&sort=createdAt,DESC')
  expect(listing.ok()).toBeTruthy()
  const totalPages = (await listing.json()).data.totalPages
  await expect(page.getByText(`Trang 1/${totalPages}`)).toBeVisible()
  const next = page.getByRole('button', { name: 'Sau' })
  if (totalPages === 1) {
    await expect(next).toBeDisabled()
  } else {
    await next.click()
    await expect(page.getByText(`Trang 2/${totalPages}`)).toBeVisible()
    await page.getByRole('button', { name: 'Trước' }).click()
    await expect(page.getByText(`Trang 1/${totalPages}`)).toBeVisible()
  }

  await page.goto('/products')
  await page.getByPlaceholder('Tìm theo tên…').fill('Nova')
  await page.getByRole('button', { name: 'Áp dụng bộ lọc' }).click()
  await expect(page).toHaveURL(/keyword=Nova/)
  await expect(page.getByText(/Nova/).first()).toBeVisible()

  await page.locator('select[name="categoryId"]').selectOption(String(searchProduct.categoryId))
  await page.getByRole('button', { name: 'Áp dụng bộ lọc' }).click()
  await expect(page).toHaveURL(new RegExp(`categoryId=${searchProduct.categoryId}`))
  await expect(page.getByText(/Nova/).first()).toBeVisible()

  await page.locator('select[name="sort"]').selectOption('price,ASC')
  await page.getByRole('button', { name: 'Áp dụng bộ lọc' }).click()

  await page.goto(`/products/${searchProduct.id}`)
  await expect(page.getByRole('heading', { name: searchProduct.name })).toBeVisible()
})
