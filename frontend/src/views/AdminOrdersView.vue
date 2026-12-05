<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import {
  fetchAdminOrders,
  shipOrder,
  type AdminOrder,
} from '../api/admin'
import { formatTime, orderStatusClass, type OrderStatus } from '../api/orders'

const PAGE_SIZE = 10

const phase = ref<'loading' | 'ok' | 'empty' | 'error'>('loading')
const error = ref('')
const notice = ref('')
const items = ref<AdminOrder[]>([])
const total = ref(0)
const page = ref(1)
const statusFilter = ref<OrderStatus | ''>('')
const busyId = ref<number | null>(null)

const totalPages = computed(() => Math.max(Math.ceil(total.value / PAGE_SIZE), 1))

async function load() {
  phase.value = 'loading'
  error.value = ''
  try {
    const result = await fetchAdminOrders({ status: statusFilter.value, page: page.value, size: PAGE_SIZE })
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

/** 最新一条通知结果；尚未发送时为 null */
function latest(order: AdminOrder) {
  return order.notifications.length > 0 ? order.notifications[0] : null
}

async function handleShip(order: AdminOrder) {
  notice.value = ''
  if (!window.confirm(`确认对订单 ${order.orderNo} 执行发货？系统会向顾客邮箱发送发货通知。`)) {
    return
  }
  busyId.value = order.id
  try {
    await shipOrder(order.id)
    notice.value = `已发货：${order.orderNo}。通知邮件正在后台发送，稍后刷新可看结果。`
    await load()
  } catch (e) {
    notice.value = e instanceof Error ? e.message : '发货失败'
  } finally {
    busyId.value = null
  }
}

onMounted(load)
</script>

<template>
  <main class="page wide">
    <div class="toolbar">
      <h2 class="title">订单管理</h2>
      <div class="filters">
        <select v-model="statusFilter" @change="search">
          <option value="">全部状态</option>
          <option value="PENDING_PAYMENT">待付款</option>
          <option value="PAID">已付款/待处理</option>
          <option value="SHIPPED">已发货</option>
          <option value="COMPLETED">已完成</option>
          <option value="CANCELLED">已取消</option>
        </select>
        <RouterLink to="/admin/stats">销售统计 →</RouterLink>
      </div>
    </div>

    <p v-if="notice" class="alert ok">{{ notice }}</p>

    <p v-if="phase === 'loading'" class="hint block">正在加载订单…</p>
    <p v-else-if="phase === 'error'" class="alert">{{ error }}</p>
    <p v-else-if="phase === 'empty'" class="empty">没有符合条件的订单。</p>

    <template v-else>
      <table class="table">
        <thead>
          <tr>
            <th>订单号</th>
            <th>顾客</th>
            <th class="num">金额</th>
            <th>状态</th>
            <th>通知</th>
            <th>下单时间</th>
            <th class="ops">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="order in items" :key="order.id">
            <td class="mono">{{ order.orderNo }}</td>
            <td>
              {{ order.customerUsername }}
              <span class="muted-text">{{ order.customerEmail }}</span>
            </td>
            <td class="num">¥ {{ order.totalAmount.toFixed(2) }}</td>
            <td>
              <span class="badge" :class="orderStatusClass(order.status)">{{ order.statusText }}</span>
            </td>
            <td>
              <span v-if="!latest(order)" class="badge muted">未发送</span>
              <span v-else-if="latest(order)?.status === 'SENT'" class="badge ok">已发送</span>
              <span v-else class="badge warn" :title="latest(order)?.errorMessage">发送失败</span>
            </td>
            <td class="mono small-text">{{ formatTime(order.createdAt) }}</td>
            <td class="ops">
              <RouterLink :to="`/admin/orders/${order.id}`" class="btn small">详情</RouterLink>
              <button
                v-if="order.shippable"
                type="button"
                class="btn small primary"
                :disabled="busyId === order.id"
                @click="handleShip(order)"
              >
                发货
              </button>
            </td>
          </tr>
        </tbody>
      </table>

      <div class="pager">
        <button type="button" class="btn" :disabled="page <= 1" @click="go(page - 1)">上一页</button>
        <span>第 {{ page }} / {{ totalPages }} 页 · 共 {{ total }} 单</span>
        <button type="button" class="btn" :disabled="page >= totalPages" @click="go(page + 1)">下一页</button>
      </div>
    </template>
  </main>
</template>
