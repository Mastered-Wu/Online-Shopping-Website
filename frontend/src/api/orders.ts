import { get, post } from './http'
import type { PageView } from './products'

export type OrderStatus = 'PENDING_PAYMENT' | 'PAID' | 'SHIPPED' | 'COMPLETED' | 'CANCELLED'

export interface OrderItem {
  id: number
  productId: number
  productName: string
  unitPrice: number
  quantity: number
  subtotal: number
}

export interface Order {
  id: number
  orderNo: string
  totalAmount: number
  status: OrderStatus
  statusText: string
  /** 由后端状态机推导，前端只用于决定按钮显隐 */
  payable: boolean
  cancellable: boolean
  paidAt?: string
  shippedAt?: string
  completedAt?: string
  cancelledAt?: string
  createdAt: string
  items: OrderItem[]
}

export interface OrderQuery {
  status?: OrderStatus | ''
  page?: number
  size?: number
}

/** itemIds 省略表示结算整个购物车。 */
export function createOrder(itemIds?: number[]) {
  return post<Order>('/orders', itemIds && itemIds.length > 0 ? { itemIds } : {})
}

export function fetchOrders(query: OrderQuery = {}) {
  const search = new URLSearchParams()
  Object.entries(query).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      search.set(key, String(value))
    }
  })
  const text = search.toString()
  return get<PageView<Order>>(`/orders${text ? `?${text}` : ''}`)
}

export function fetchOrder(id: number | string) {
  return get<Order>(`/orders/${id}`)
}

export function payOrder(id: number) {
  return post<Order>(`/orders/${id}/pay`)
}

export function cancelOrder(id: number) {
  return post<Order>(`/orders/${id}/cancel`)
}

export function formatTime(value?: string): string {
  if (!value) {
    return '—'
  }
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return value
  }
  return date.toLocaleString('zh-CN', { hour12: false })
}

/** 状态对应的 badge 样式类（与 style.css 保持一致）。 */
export function orderStatusClass(status: OrderStatus): string {
  switch (status) {
    case 'PENDING_PAYMENT':
      return 'warn'
    case 'PAID':
    case 'SHIPPED':
      return 'ok'
    default:
      return 'muted'
  }
}
