import { del, get, patch, post, put } from './http'

export interface PageView<T> {
  page: number
  size: number
  total: number
  items: T[]
}

export type ProductStatus = 'ON_SALE' | 'OFF_SHELF'

export interface Product {
  id: number
  name: string
  description?: string
  price: number
  stock: number
  imageUrl?: string
  status: ProductStatus
  createdAt: string
}

export interface ProductQuery {
  keyword?: string
  page?: number
  size?: number
}

export interface ProductSavePayload {
  name: string
  description?: string
  price: number
  stock: number
  imageUrl?: string
  status?: ProductStatus
}

/** 顾客端：只返回在售商品，公开接口。 */
export function fetchProducts(query: ProductQuery = {}) {
  return get<PageView<Product>>(`/products${toQuery(query)}`)
}

export function fetchProduct(id: number | string) {
  return get<Product>(`/products/${id}`)
}

/** 管理端：可看下架商品，可按状态筛选。 */
export function fetchAdminProducts(query: ProductQuery & { status?: ProductStatus | '' } = {}) {
  return get<PageView<Product>>(`/admin/products${toQuery(query)}`)
}

export function createProduct(payload: ProductSavePayload) {
  return post<Product>('/admin/products', payload)
}

export function updateProduct(id: number, payload: ProductSavePayload) {
  return put<Product>(`/admin/products/${id}`, payload)
}

export function changeProductStatus(id: number, status: ProductStatus) {
  return patch<Product>(`/admin/products/${id}/status`, { status })
}

/** 补货：在现有库存上累加（管理员） */
export function restockProduct(id: number, quantity: number) {
  return post<Product>(`/admin/products/${id}/restock`, { quantity })
}

export function deleteProduct(id: number) {
  return del<void>(`/admin/products/${id}`)
}

function toQuery(params: object): string {
  const search = new URLSearchParams()
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      search.set(key, String(value))
    }
  })
  const text = search.toString()
  return text ? `?${text}` : ''
}
