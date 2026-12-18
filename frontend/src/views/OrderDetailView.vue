<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import QRCode from 'qrcode'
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

// ---------- 支付弹窗 ----------
type PayMethod = 'wechat' | 'alipay'
const payOpen = ref(false)
const payStep = ref<'choose' | 'qr'>('choose')
const payMethod = ref<PayMethod | null>(null)
const qrDataUrl = ref('')
const payError = ref('')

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

// ---------- 支付流程（全部为前端模拟，不接入真实支付渠道） ----------

function openPay() {
  payError.value = ''
  payStep.value = 'choose'
  payMethod.value = null
  qrDataUrl.value = ''
  payOpen.value = true
}

function closePay() {
  if (busy.value) {
    return
  }
  payOpen.value = false
}

async function choosePay(method: PayMethod) {
  if (!order.value) {
    return
  }
  payMethod.value = method
  payError.value = ''
  payStep.value = 'qr'

  // 二维码内容只是演示串，扫出来是一段文字，不会发生任何真实支付
  const prefix = method === 'wechat' ? 'wxp://mockpay/' : 'https://qr.alipay.com/mockpay/'
  const text = `${prefix}?orderNo=${order.value.orderNo}&amount=${order.value.totalAmount.toFixed(2)}`
  try {
    qrDataUrl.value = await QRCode.toDataURL(text, {
      width: 240,
      margin: 1,
      color: { dark: '#111827', light: '#ffffff' },
    })
  } catch (e) {
    payError.value = e instanceof Error ? e.message : '二维码生成失败'
  }
}

function backToChoose() {
  if (busy.value) {
    return
  }
  payStep.value = 'choose'
  payMethod.value = null
  qrDataUrl.value = ''
  payError.value = ''
}

async function confirmPaid() {
  if (!order.value) {
    return
  }
  payError.value = ''
  busy.value = true
  try {
    order.value = await payOrder(order.value.id)
    payOpen.value = false
    notice.value = '支付成功（演示环境，不涉及真实资金）'
  } catch (e) {
    payError.value = e instanceof Error ? e.message : '支付失败'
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
            <button v-if="order.payable" type="button" class="btn primary" :disabled="busy" @click="openPay">
              支付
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

      <!-- 支付弹窗（模拟） -->
      <div v-if="payOpen" class="modal-mask" @click.self="closePay">
        <div class="modal pay-modal" role="dialog" aria-modal="true">
          <!-- 第一步：选支付方式 -->
          <template v-if="payStep === 'choose'">
            <h3>选择支付方式</h3>
            <p class="pay-amount">¥ {{ order.totalAmount.toFixed(2) }}</p>
            <p class="modal-sub">订单 {{ order.orderNo }}</p>

            <div class="pay-methods">
              <button type="button" class="pay-method wechat" @click="choosePay('wechat')">
                <span class="pay-logo" aria-hidden="true">
                  <svg viewBox="0 0 28 28" width="26" height="26">
                    <path
                      fill="#fff"
                      d="M10.6 4C5.8 4 2 7.2 2 11.1c0 2.2 1.2 4.2 3.1 5.5l-.8 2.5 2.9-1.5c.8.2 1.7.4 2.6.4h.6a6.6 6.6 0 0 1-.3-2c0-4 3.9-7.2 8.7-7.2h.6C19.1 6 15.3 4 10.6 4Zm-3 5.9a1 1 0 1 1 0-2 1 1 0 0 1 0 2Zm6.1 0a1 1 0 1 1 0-2 1 1 0 0 1 0 2Z"
                    />
                    <path
                      fill="#fff"
                      d="M26 16.2c0-3.4-3.3-6.1-7.4-6.1s-7.4 2.7-7.4 6.1 3.3 6.1 7.4 6.1c.8 0 1.5-.1 2.2-.3l2.4 1.2-.7-2c2.2-1.1 3.5-2.9 3.5-5Zm-9.8-1a.9.9 0 1 1 0-1.8.9.9 0 0 1 0 1.8Zm5 0a.9.9 0 1 1 0-1.8.9.9 0 0 1 0 1.8Z"
                    />
                  </svg>
                </span>
                <span class="pay-method-text">
                  <strong>微信支付</strong>
                  <small>使用微信扫一扫</small>
                </span>
              </button>

              <button type="button" class="pay-method alipay" @click="choosePay('alipay')">
                <span class="pay-logo" aria-hidden="true">
                  <svg viewBox="0 0 28 28" width="26" height="26">
                    <text x="14" y="20.5" text-anchor="middle" font-size="18" font-weight="700" fill="#fff" font-family="'PingFang SC','Microsoft YaHei',sans-serif">支</text>
                  </svg>
                </span>
                <span class="pay-method-text">
                  <strong>支付宝</strong>
                  <small>使用支付宝扫一扫</small>
                </span>
              </button>
            </div>

            <div class="form-actions pay-footer">
              <button type="button" class="btn" @click="closePay">取消</button>
              <span class="pay-tip">演示环境 · 不接入真实支付</span>
            </div>
          </template>

          <!-- 第二步：扫码 -->
          <template v-else>
            <button type="button" class="pay-back" :disabled="busy" @click="backToChoose">← 更换支付方式</button>
            <h3 class="pay-title" :class="payMethod ?? ''">
              <span class="pay-dot" :class="payMethod ?? ''"></span>
              {{ payMethod === 'wechat' ? '微信支付' : '支付宝' }}
            </h3>
            <p class="pay-amount">¥ {{ order.totalAmount.toFixed(2) }}</p>
            <p class="modal-sub">订单 {{ order.orderNo }}</p>

            <p v-if="payError" class="alert">{{ payError }}</p>

            <div class="pay-qr-wrap">
              <img v-if="qrDataUrl" :src="qrDataUrl" alt="支付二维码" class="pay-qr" />
              <span v-else class="pay-qr-loading">二维码生成中…</span>
            </div>

            <p class="pay-scan-hint">
              请使用{{ payMethod === 'wechat' ? '微信' : '支付宝' }}扫一扫，扫描上方二维码完成付款
            </p>
            <p class="pay-demo-tip">
              演示环境：无需真实扫码付款，点击下方按钮即视为支付成功。
            </p>

            <div class="form-actions">
              <button
                type="button"
                class="btn primary pay-confirm"
                :class="payMethod ?? ''"
                :disabled="busy"
                @click="confirmPaid"
              >
                {{ busy ? '支付确认中…' : '我已支付完成' }}
              </button>
              <button type="button" class="btn" :disabled="busy" @click="closePay">取消</button>
            </div>
          </template>
        </div>
      </div>
    </template>
  </main>
</template>
