<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import {
  cancelOrder,
  fetchOrder,
  formatTime,
  orderStatusClass,
  payOrder,
  type Order,
} from '../api/orders'

const route = useRoute()

const phase = ref<'loading' | 'ok' | 'error'>('loading')
const error = ref('')
const notice = ref('')
const order = ref<Order | null>(null)
const busy = ref(false)

const totalQuantity = computed(
  () => order.value?.items.reduce((sum, item) => sum + item.quantity, 0) ?? 0,
)

async function load() {
  phase.value = 'loading'
  error.value = ''
  try {
    order.value = await fetchOrder(route.params.id as string)
    phase.value = 'ok'
  } catch (e) {
    phase.value = 'error'
    error.value = e instanceof Error ? e.message : '加载订单失败'
  }
}

async function handlePay() {
  if (!order.value) {
    return
  }
  notice.value = ''
  busy.value = true
  try {
    order.value = await payOrder(order.value.id)
    notice.value = '付款成功（模拟支付，不涉及真实资金）'
  } catch (e) {
    notice.value = e instanceof Error ? e.message : '付款失败'
  } finally {
    busy.value = false
  }
}

async function handleCancel() {
  if (!order.value) {
    return
  }
  if (!window.confirm('确定取消该订单？库存会自动回补。')) {
    return
  }
  notice.value = ''
  busy.value = true
  try {
    order.value = await cancelOrder(order.value.id)
    notice.value = '订单已取消，库存已回补'
  } catch (e) {
    notice.value = e instanceof Error ? e.message : '取消失败'
  } finally {
    busy.value = false
  }
}

onMounted(load)
</script>

<template>
  <main class="page">
    <p class="hint"><RouterLink to="/orders">← 我的订单</RouterLink></p>

    <p v-if="phase === 'loading'" class="hint block">正在加载订单…</p>
    <p v-else-if="phase === 'error'" class="alert">{{ error }}</p>

    <template v-else-if="order">
      <section class="card">
        <div class="order-head">
          <div>
            <h2>订单 {{ order.orderNo }}</h2>
            <p class="sub">下单时间：{{ formatTime(order.createdAt) }}</p>
          </div>
          <span class="badge" :class="orderStatusClass(order.status)">{{ order.statusText }}</span>
        </div>

        <p v-if="notice" class="alert ok">{{ notice }}</p>

        <table class="table">
          <thead>
            <tr>
              <th>商品</th>
              <th class="num">单价</th>
              <th class="num">数量</th>
              <th class="num">小计</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in order.items" :key="item.id">
              <td>
                <RouterLink :to="`/products/${item.productId}`">{{ item.productName }}</RouterLink>
              </td>
              <td class="num">¥ {{ item.unitPrice.toFixed(2) }}</td>
              <td class="num">{{ item.quantity }}</td>
              <td class="num">¥ {{ item.subtotal.toFixed(2) }}</td>
            </tr>
          </tbody>
        </table>

        <div class="order-summary">
          <p>共 {{ totalQuantity }} 件，合计 <strong class="amount">¥ {{ order.totalAmount.toFixed(2) }}</strong></p>
          <p class="hint">明细中的名称与单价为下单时快照，商品后续改价不影响本单。</p>
          <div class="order-actions">
            <button v-if="order.payable" type="button" class="btn primary" :disabled="busy" @click="handlePay">
              模拟付款
            </button>
            <button v-if="order.cancellable" type="button" class="btn danger" :disabled="busy" @click="handleCancel">
              取消订单
            </button>
            <RouterLink to="/products" class="btn">继续购物</RouterLink>
          </div>
        </div>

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
