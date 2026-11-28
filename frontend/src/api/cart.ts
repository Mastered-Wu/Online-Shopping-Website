import { del, get, post, put } from './http'

export interface CartItem {
  id: number
  productId: number
  productName: string
  imageUrl?: string
  unitPrice: number
  quantity: number
  subtotal: number
  stock: number
  productStatus: 'ON_SALE' | 'OFF_SHELF'
  purchasable: boolean
  warning?: string
}

export interface CartView {
  items: CartItem[]
  totalQuantity: number
  totalAmount: number
  purchasableCount: number
}

/** 所有写操作都返回整车视图，前端直接替换本地状态即可。 */
export function fetchCart() {
  return get<CartView>('/cart')
}

export function addToCart(productId: number, quantity: number) {
  return post<CartView>('/cart/items', { productId, quantity })
}

export function updateCartQuantity(itemId: number, quantity: number) {
  return put<CartView>(`/cart/items/${itemId}`, { quantity })
}

export function removeCartItem(itemId: number) {
  return del<CartView>(`/cart/items/${itemId}`)
}
