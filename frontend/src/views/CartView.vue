<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { fetchCart, removeCartItem, updateCartQuantity, type CartItem, type CartView } from '../api/cart'
import { createOrder } from '../api/orders'

const router = useRouter()

const phase = ref<'loading' | 'ok' | 'empty' | 'error'>('loading')
const error = ref('')
const cart = ref<CartView | null>(null)
const drafts = ref<Record<number, number>>({})
const busyId = ref<number | null>(null)
const notice = ref('')
const checkingOut = ref(false)

async function load() {
  phase.value = 'loading'
  error.value = ''
  try {
    apply(await fetchCart())
  } catch (e) {
    phase.value = 'error'
    error.value = e instanceof Error ? e.message : '加载购物车失败'
  }
}

function apply(next: CartView) {
  cart.value = next
  const nextDrafts: Record<number, number> = {}
  next.items.forEach((item) => {
    nextDrafts[item.id] = item.quantity
  })
  drafts.value = nextDrafts
  phase.value = next.items.length > 0 ? 'ok' : 'empty'
}

async function save(item: CartItem) {
  notice.value = ''
  const value = drafts.value[item.id]
  if (!Number.isInteger(value) || value < 1) {
    notice.value = '数量必须为正整数'
    return
  }
  busyId.value = item.id
  try {
    apply(await updateCartQuantity(item.id, value))
  } catch (e) {
    notice.value = e instanceof Error ? e.message : '修改数量失败'
    drafts.value[item.id] = item.quantity
  } finally {
    busyId.value = null
  }
}

async function remove(item: CartItem) {
  notice.value = ''
  busyId.value = item.id
  try {
    apply(await removeCartItem(item.id))
  } catch (e) {
    notice.value = e instanceof Error ? e.message : '移除失败'
  } finally {
    busyId.value = null
  }
}

/** 只结算可购买项；下架/缺货项留在车里，避免整单被拒。 */
async function checkout() {
  if (!cart.value) {
    return
  }
  notice.value = ''
  const itemIds = cart.value.items.filter((item) => item.purchasable).map((item) => item.id)
  if (itemIds.length === 0) {
    notice.value = '没有可结算的商品，请先处理已下架或库存不足的项'
    return
  }

  checkingOut.value = true
  try {
    const order = await createOrder(itemIds)
    router.push({ name: 'order-detail', params: { id: order.id } })
  } catch (e) {
    notice.value = e instanceof Error ? e.message : '下单失败'
  } finally {
    checkingOut.value = false
  }
}

onMounted(load)
</script>

<template>
  <main class="page wide">
    <div class="toolbar">
      <h2 class="title">购物车</h2>
      <RouterLink to="/products">继续挑选商品 →</RouterLink>
    </div>

    <p v-if="notice" class="alert">{{ notice }}</p>

    <p v-if="phase === 'loading'" class="hint block">正在加载购物车…</p>
    <p v-else-if="phase === 'error'" class="alert">{{ error }}</p>
    <p v-else-if="phase === 'empty'" class="empty">
      购物车还是空的。<RouterLink to="/products">去看看商品</RouterLink>
    </p>

    <template v-else-if="cart">
      <table class="table">
        <thead>
          <tr>
            <th>商品</th>
            <th class="num">单价</th>
            <th class="qty">数量</th>
            <th class="num">小计</th>
            <th>状态</th>
            <th class="ops">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in cart.items" :key="item.id">
            <td>
              <RouterLink :to="`/products/${item.productId}`">{{ item.productName }}</RouterLink>
            </td>
            <td class="num">¥ {{ item.unitPrice.toFixed(2) }}</td>
            <td class="qty">
              <input v-model.number="drafts[item.id]" type="number" min="1" :max="item.stock || 1" />
            </td>
            <td class="num">¥ {{ item.subtotal.toFixed(2) }}</td>
            <td>
              <span v-if="item.warning" class="badge warn">{{ item.warning }}</span>
              <span v-else class="badge ok">可结算</span>
            </td>
            <td class="ops">
              <button type="button" class="btn small" :disabled="busyId === item.id" @click="save(item)">
                更新
              </button>
              <button type="button" class="btn small danger" :disabled="busyId === item.id" @click="remove(item)">
                移除
              </button>
            </td>
          </tr>
        </tbody>
      </table>

      <section class="summary">
        <p>
          共 <strong>{{ cart.totalQuantity }}</strong> 件商品，其中可结算
          <strong>{{ cart.purchasableCount }}</strong> 项
        </p>
        <p class="total">合计：<strong>¥ {{ cart.totalAmount.toFixed(2) }}</strong></p>
        <p class="hint">金额仅供预览，下单时以服务端重新核对的价格与库存为准。</p>
        <button
          type="button"
          class="btn primary"
          :disabled="checkingOut || cart.purchasableCount === 0"
          @click="checkout"
        >
          {{ checkingOut ? '正在下单…' : `去结算（${cart.purchasableCount} 项）` }}
        </button>
      </section>
    </template>
  </main>
</template>
