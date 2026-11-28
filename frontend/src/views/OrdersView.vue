<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import {
  fetchOrders,
  formatTime,
  orderStatusClass,
  type Order,
  type OrderStatus,
} from '../api/orders'

const PAGE_SIZE = 5

const phase = ref<'loading' | 'ok' | 'empty' | 'error'>('loading')
const error = ref('')
const items = ref<Order[]>([])
const total = ref(0)
const page = ref(1)
const statusFilter = ref<OrderStatus | ''>('')

const totalPages = computed(() => Math.max(Math.ceil(total.value / PAGE_SIZE), 1))

async function load() {
  phase.value = 'loading'
  error.value = ''
  try {
    const result = await fetchOrders({ status: statusFilter.value, page: page.value, size: PAGE_SIZE })
    items.value = result.items
    total.value = result.total
    phase.value = result.items.length > 0 ? 'ok' : 'empty'
  } catch (e) {
    phase.value = 'error'
    error.value = e instanceof Error ? e.message : '加载订单失败'
  }
}

function search() {
  page.value = 1
  load()
}

function go(target: number) {
  if (target < 1 || target > totalPages.value) {
    return
  }
  page.value = target
  load()
}

function summary(order: Order): string {
  const first = order.items[0]
  if (!first) {
    return '—'
  }
  const rest = order.items.length - 1
  return rest > 0 ? `${first.productName} 等 ${order.items.length} 种商品` : first.productName
}

onMounted(load)
</script>

<template>
  <main class="page wide">
    <div class="toolbar">
      <h2 class="title">我的订单</h2>
      <div class="filters">
        <select v-model="statusFilter" @change="search">
          <option value="">全部状态</option>
          <option value="PENDING_PAYMENT">待付款</option>
          <option value="PAID">已付款/待处理</option>
          <option value="SHIPPED">已发货</option>
          <option value="COMPLETED">已完成</option>
          <option value="CANCELLED">已取消</option>
        </select>
        <RouterLink to="/products">继续购物 →</RouterLink>
      </div>
    </div>

    <p v-if="phase === 'loading'" class="hint block">正在加载订单…</p>
    <p v-else-if="phase === 'error'" class="alert">{{ error }}</p>
    <p v-else-if="phase === 'empty'" class="empty">
      还没有订单。<RouterLink to="/products">去挑点东西</RouterLink>
    </p>

    <template v-else>
      <ul class="order-list">
        <li v-for="order in items" :key="order.id" class="order-row">
          <div class="order-row-main">
            <p class="order-no">{{ order.orderNo }}</p>
            <p class="order-meta">
              {{ formatTime(order.createdAt) }} · {{ summary(order) }} · 共
              {{ order.items.reduce((sum, item) => sum + item.quantity, 0) }} 件
            </p>
          </div>
          <div class="order-row-side">
            <span class="badge" :class="orderStatusClass(order.status)">{{ order.statusText }}</span>
            <strong class="amount">¥ {{ order.totalAmount.toFixed(2) }}</strong>
            <RouterLink :to="`/orders/${order.id}`" class="btn small">查看详情</RouterLink>
          </div>
        </li>
      </ul>

      <div class="pager">
        <button type="button" class="btn" :disabled="page <= 1" @click="go(page - 1)">上一页</button>
        <span>第 {{ page }} / {{ totalPages }} 页 · 共 {{ total }} 单</span>
        <button type="button" class="btn" :disabled="page >= totalPages" @click="go(page + 1)">下一页</button>
      </div>
    </template>
  </main>
</template>
