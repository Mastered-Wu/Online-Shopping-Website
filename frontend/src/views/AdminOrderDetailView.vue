<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { fetchAdminOrder, shipOrder, type AdminOrder } from '../api/admin'
import { formatTime, orderStatusClass } from '../api/orders'

const route = useRoute()

const phase = ref<'loading' | 'ok' | 'error'>('loading')
const error = ref('')
const notice = ref('')
const order = ref<AdminOrder | null>(null)
const busy = ref(false)
const refreshing = ref(false)

async function load(silent = false) {
  if (!silent) {
    phase.value = 'loading'
    error.value = ''
  }
  try {
    order.value = await fetchAdminOrder(route.params.id as string)
    phase.value = 'ok'
  } catch (e) {
    phase.value = 'error'
    error.value = e instanceof Error ? e.message : '加载订单失败'
  }
}

function refreshNotifications() {
  refreshing.value = true
  notice.value = ''
  load(true).finally(() => {
    refreshing.value = false
  })
}

async function handleShip() {
  if (!order.value) {
    return
  }
  if (!window.confirm(`确认对订单 ${order.value.orderNo} 执行发货？系统会向顾客邮箱发送发货通知。`)) {
    return
  }
  busy.value = true
  notice.value = ''
  try {
    order.value = await shipOrder(order.value.id)
    notice.value = '已发货。通知邮件在后台异步发送，2 秒后自动刷新发送结果。'
    // 邮件是异步的，稍等再取一次通知记录
    window.setTimeout(() => load(true), 2000)
  } catch (e) {
    notice.value = e instanceof Error ? e.message : '发货失败'
  } finally {
    busy.value = false
  }
}

onMounted(load)
</script>

<template>
  <main class="page">
    <p class="hint"><RouterLink to="/admin/orders">← 订单管理</RouterLink></p>

    <p v-if="phase === 'loading'" class="hint block">正在加载订单…</p>
    <p v-else-if="phase === 'error'" class="alert">{{ error }}</p>

    <template v-else-if="order">
      <section class="card">
        <div class="order-head">
          <div>
            <h2>{{ order.orderNo }}</h2>
            <p class="sub">
              顾客 {{ order.customerUsername }}（{{ order.customerEmail }}）· 下单 {{ formatTime(order.createdAt) }}
            </p>
          </div>
          <span class="badge" :class="orderStatusClass(order.status)">{{ order.statusText }}</span>
        </div>

        <p v-if="notice" class="alert ok">{{ notice }}</p>

        <table class="table">
          <thead>
            <tr>
              <th>商品（下单时快照）</th>
              <th class="num">单价</th>
              <th class="num">数量</th>
              <th class="num">小计</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in order.items" :key="item.id">
              <td>{{ item.productName }}</td>
              <td class="num">¥ {{ item.unitPrice.toFixed(2) }}</td>
              <td class="num">{{ item.quantity }}</td>
              <td class="num">¥ {{ item.subtotal.toFixed(2) }}</td>
            </tr>
          </tbody>
        </table>

        <div class="order-summary">
          <p>合计 <strong class="amount">¥ {{ order.totalAmount.toFixed(2) }}</strong></p>
          <div class="order-actions">
            <button v-if="order.shippable" type="button" class="btn primary" :disabled="busy" @click="handleShip">
              {{ busy ? '发货中…' : '发货并发送通知' }}
            </button>
            <button type="button" class="btn" :disabled="refreshing" @click="refreshNotifications">
              {{ refreshing ? '刷新中…' : '刷新通知状态' }}
            </button>
          </div>
        </div>
      </section>

      <section class="card section-gap">
        <h3 class="section-title">通知记录</h3>
        <p v-if="order.notifications.length === 0" class="hint">
          尚无通知记录。发货后系统会异步发送邮件，成功与失败都会留痕。
        </p>
        <ul v-else class="notif-list">
          <li v-for="log in order.notifications" :key="log.id">
            <span class="badge" :class="log.status === 'SENT' ? 'ok' : 'warn'">{{ log.statusText }}</span>
            <span class="mono small-text">{{ formatTime(log.createdAt) }}</span>
            <span class="muted-text">→ {{ log.toEmail }}</span>
            <span v-if="log.errorMessage" class="notif-error">{{ log.errorMessage }}</span>
          </li>
        </ul>
      </section>

      <section class="card section-gap">
        <h3 class="section-title">时间线</h3>
        <dl class="timeline">
          <div><dt>下单</dt><dd>{{ formatTime(order.createdAt) }}</dd></div>
          <div><dt>付款</dt><dd>{{ formatTime(order.paidAt) }}</dd></div>
          <div><dt>发货</dt><dd>{{ formatTime(order.shippedAt) }}</dd></div>
          <div><dt>取消</dt><dd>{{ formatTime(order.cancelledAt) }}</dd></div>
        </dl>
      </section>
    </template>
  </main>
</template>
