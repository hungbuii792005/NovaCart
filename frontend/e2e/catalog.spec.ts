import { expect, test } from '@playwright/test'

test('product list, search, filter, sorting, pagination and detail', async ({ page, request }) => {
  const productsResponse = await request.get('/api/v1/products?keyword=SearchAlpha&status=ACTIVE&page=0&size=12&sort=createdAt,DESC')
  expect(productsResponse.ok()).toBeTruthy()
  const searchProduct = (await productsResponse.json()).data.content[0]
  expect(searchProduct).toBeTruthy()
  const categoriesResponse = await request.get('/api/v1/categories?page=0&size=1')
  expect(categoriesResponse.ok()).toBeTruthy()
  const category = (await categoriesResponse.json()).data.content[0]
  expect(category).toBeTruthy()

  await page.goto('/products')
  await expect(page.getByRole('heading', { name: 'Sản phẩm' })).toBeVisible()
  await expect(page.getByRole('button', { name: 'Sau' })).toBeEnabled()
  await page.getByRole('button', { name: 'Sau' }).click()
  await expect(page).toHaveURL(/page=1/)

  await page.goto('/products')
  await page.getByPlaceholder('Tìm theo tên…').fill('SearchAlpha')
  await page.getByRole('button', { name: 'Áp dụng bộ lọc' }).click()
  await expect(page).toHaveURL(/keyword=SearchAlpha/)
  await expect(page.getByText(/SearchAlpha/).first()).toBeVisible()

  await page.locator('select[name="categoryId"]').selectOption(String(searchProduct.categoryId))
  await page.getByRole('button', { name: 'Áp dụng bộ lọc' }).click()
  await expect(page).toHaveURL(new RegExp(`categoryId=${searchProduct.categoryId}`))
  await expect(page.getByText(/SearchAlpha/).first()).toBeVisible()

  await page.locator('select[name="sort"]').selectOption('price,ASC')
  await page.getByRole('button', { name: 'Áp dụng bộ lọc' }).click()

  await page.goto(`/products/${searchProduct.id}`)
  await expect(page.getByRole('heading', { name: searchProduct.name })).toBeVisible()
})
