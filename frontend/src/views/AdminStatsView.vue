<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { fetchStats, type Stats } from '../api/admin'

function today(): string {
  return new Date().toISOString().slice(0, 10)
}

function firstOfMonth(): string {
  const now = new Date()
  const first = new Date(now.getFullYear(), now.getMonth(), 1)
  return new Date(first.getTime() - first.getTimezoneOffset() * 60000).toISOString().slice(0, 10)
}

const from = ref(firstOfMonth())
const to = ref(today())

const phase = ref<'loading' | 'ok' | 'empty' | 'error'>('loading')
const error = ref('')
const stats = ref<Stats | null>(null)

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
      <h2 class="title">销售统计</h2>
      <div class="filters">
        <label class="date-field">
          从
          <input v-model="from" type="date" />
        </label>
        <label class="date-field">
          至
          <input v-model="to" type="date" />
        </label>
        <button type="button" class="btn primary" @click="load">查询</button>
        <RouterLink to="/admin/orders">订单管理 →</RouterLink>
      </div>
    </div>

    <p class="hint block-hint">
      口径：统计区间内<b>付款时间</b>落在该范围的订单，计入「已付款/待处理、已发货、已完成」；
      不含待付款与已取消。数字应与订单列表同条件筛选后逐项对账一致。
    </p>

    <p v-if="phase === 'loading'" class="hint block">正在统计…</p>
    <p v-else-if="phase === 'error'" class="alert">{{ error }}</p>

    <template v-else-if="stats">
      <div class="stat-cards">
        <div class="stat-card">
          <p class="stat-label">订单数</p>
          <p class="stat-value">{{ stats.orderCount }}</p>
        </div>
        <div class="stat-card">
          <p class="stat-label">销售额</p>
          <p class="stat-value amount">¥ {{ stats.totalAmount.toFixed(2) }}</p>
        </div>
        <div class="stat-card">
          <p class="stat-label">销量（件）</p>
          <p class="stat-value">{{ stats.itemQuantity }}</p>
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
            <th class="num">销售额</th>
            <th class="num">涉及订单</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in stats.rows" :key="row.productId">
            <td>{{ row.productName }}</td>
            <td class="num">{{ row.quantity }}</td>
            <td class="num">¥ {{ row.amount.toFixed(2) }}</td>
            <td class="num">{{ row.orderCount }}</td>
          </tr>
        </tbody>
        <tfoot>
          <tr>
            <td>合计</td>
            <td class="num">{{ stats.itemQuantity }}</td>
            <td class="num">¥ {{ stats.totalAmount.toFixed(2) }}</td>
            <td class="num">{{ stats.orderCount }}</td>
          </tr>
        </tfoot>
      </table>
    </template>
  </main>
</template>
