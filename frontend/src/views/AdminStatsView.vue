<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { fetchStats, type Stats } from '../api/admin'

function fmt(d: Date): string {
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}

function today(): string {
  return fmt(new Date())
}

function firstOfMonth(): string {
  const n = new Date()
  return fmt(new Date(n.getFullYear(), n.getMonth(), 1))
}

const from = ref(firstOfMonth())
const to = ref(today())

const phase = ref<'loading' | 'ok' | 'empty' | 'error'>('loading')
const error = ref('')
const stats = ref<Stats | null>(null)

/** 用于条形图：当前区间内销量最高的商品 */
const maxQty = computed(() => {
  const rows = stats.value?.rows ?? []
  return Math.max(1, ...rows.map((r) => r.quantity))
})

function ratio(qty: number): string {
  return `${Math.max(4, Math.round((qty / maxQty.value) * 100))}%`
}

function applyQuick(kind: 'today' | '7d' | 'month') {
  const now = new Date()
  if (kind === 'today') {
    from.value = today()
    to.value = today()
  } else if (kind === '7d') {
    from.value = fmt(new Date(now.getTime() - 6 * 86400000))
    to.value = today()
  } else {
    from.value = firstOfMonth()
    to.value = today()
  }
  load()
}

async function load() {
  phase.value = 'loading'
  error.value = ''
  try {
    const result = await fetchStats(from.value, to.value)
    stats.value = result
    phase.value = result.rows.length > 0 ? 'ok' : 'empty'
  } catch (e) {
    phase.value = 'error'
    error.value = e instanceof Error ? e.message : '加载统计失败'
  }
}

onMounted(load)
</script>

<template>
  <main class="page wide">
    <div class="toolbar">
      <div>
        <h2 class="title">销售统计</h2>
        <p class="page-sub">按付款时间统计：仅计入已付款 / 已发货 / 已完成，不含待付款与已取消</p>
      </div>
      <div class="filters-inline">
        <RouterLink to="/admin/products" class="btn">商品管理</RouterLink>
        <RouterLink to="/admin/orders" class="btn">订单管理</RouterLink>
      </div>
    </div>

    <div class="filters panel">
      <div class="quick-range">
        <button type="button" class="btn small" @click="applyQuick('today')">今天</button>
        <button type="button" class="btn small" @click="applyQuick('7d')">近 7 天</button>
        <button type="button" class="btn small" @click="applyQuick('month')">本月</button>
      </div>
      <label class="date-field">从 <input v-model="from" type="date" /></label>
      <label class="date-field">至 <input v-model="to" type="date" /></label>
      <button type="button" class="btn primary" @click="load">查询</button>
    </div>

    <p v-if="phase === 'loading'" class="hint block">正在统计…</p>
    <p v-else-if="phase === 'error'" class="alert">{{ error }}</p>

    <template v-else-if="stats">
      <div class="stat-cards">
        <div class="stat-card">
          <p class="stat-label">订单数</p>
          <p class="stat-value">{{ stats.orderCount }}</p>
          <p class="stat-foot">{{ stats.from }} ~ {{ stats.to }}</p>
        </div>
        <div class="stat-card highlight">
          <p class="stat-label">销售额</p>
          <p class="stat-value amount">¥ {{ stats.totalAmount.toFixed(2) }}</p>
          <p class="stat-foot">订单明细小计合计</p>
        </div>
        <div class="stat-card">
          <p class="stat-label">销量（件）</p>
          <p class="stat-value">{{ stats.itemQuantity }}</p>
          <p class="stat-foot">{{ stats.rows.length }} 种商品</p>
        </div>
      </div>

      <p v-if="phase === 'empty'" class="empty">
        {{ stats.from }} 至 {{ stats.to }} 没有已付款订单。
      </p>

      <table v-else class="table">
        <thead>
          <tr>
            <th>商品</th>
            <th class="num">销量</th>
            <th>占比</th>
            <th class="num">销售额</th>
            <th class="num">涉及订单</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in stats.rows" :key="row.productId">
            <td>{{ row.productName }}</td>
            <td class="num">{{ row.quantity }}</td>
            <td>
              <div class="bar-track">
                <div class="bar-fill" :style="{ width: ratio(row.quantity) }"></div>
              </div>
            </td>
            <td class="num">¥ {{ row.amount.toFixed(2) }}</td>
            <td class="num">{{ row.orderCount }}</td>
          </tr>
        </tbody>
        <tfoot>
          <tr>
            <td>合计</td>
            <td class="num">{{ stats.itemQuantity }}</td>
            <td></td>
            <td class="num">¥ {{ stats.totalAmount.toFixed(2) }}</td>
            <td class="num">{{ stats.orderCount }}</td>
          </tr>
        </tfoot>
      </table>
    </template>
  </main>
</template>
