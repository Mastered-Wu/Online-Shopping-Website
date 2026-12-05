import { get, post } from './http'
import type { PageView } from './products'
import type { OrderItem, OrderStatus } from './orders'

export interface NotificationRecord {
  id: number
  type: string
  status: 'SENT' | 'FAILED'
  statusText: string
  toEmail: string
  errorMessage?: string
  createdAt: string
}

export interface AdminOrder {
  id: number
  orderNo: string
  userId: number
  customerUsername: string
  customerEmail: string
  totalAmount: number
  status: OrderStatus
  statusText: string
  /** 仅「已付款/待处理」为 true，由后端状态机推导 */
  shippable: boolean
  paidAt?: string
  shippedAt?: string
  cancelledAt?: string
  createdAt: string
  items: OrderItem[]
  /** 时间倒序，第一条为最新一次发送结果 */
  notifications: NotificationRecord[]
}

export interface AdminOrderQuery {
  status?: OrderStatus | ''
  page?: number
  size?: number
}

export function fetchAdminOrders(query: AdminOrderQuery = {}) {
  const search = new URLSearchParams()
  Object.entries(query).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      search.set(key, String(value))
    }
  })
  const text = search.toString()
  return get<PageView<AdminOrder>>(`/admin/orders${text ? `?${text}` : ''}`)
}

export function fetchAdminOrder(id: number | string) {
  return get<AdminOrder>(`/admin/orders/${id}`)
}

/** 发货：后端只允许「已付款/待处理」，邮件在提交后异步发送 */
export function shipOrder(id: number) {
  return post<AdminOrder>(`/admin/orders/${id}/ship`)
}

export interface ProductSales {
  productId: number
  productName: string
  quantity: number
  amount: number
  orderCount: number
}

export interface Stats {
  from: string
  to: string
  orderCount: number
  totalAmount: number
  itemQuantity: number
  rows: ProductSales[]
}

/** 口径：paid_at 落在 [from, to]，状态含已付款/已发货/已完成 */
export function fetchStats(from: string, to: string) {
  const search = new URLSearchParams()
  if (from) {
    search.set('from', from)
  }
  if (to) {
    search.set('to', to)
  }
  const text = search.toString()
  return get<Stats>(`/admin/stats${text ? `?${text}` : ''}`)
}
