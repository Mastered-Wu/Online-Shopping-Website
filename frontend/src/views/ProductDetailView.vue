<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { fetchProduct, type Product } from '../api/products'
import { addToCart } from '../api/cart'
import { useAuth } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuth()

const phase = ref<'loading' | 'ok' | 'error'>('loading')
const error = ref('')
const product = ref<Product | null>(null)
const quantity = ref(1)
const submitting = ref(false)
const notice = ref('')
const failedImage = ref(false)

const soldOut = computed(() => (product.value?.stock ?? 0) === 0)
const offShelf = computed(() => product.value?.status === 'OFF_SHELF')

async function load() {
  phase.value = 'loading'
  error.value = ''
  try {
    product.value = await fetchProduct(route.params.id as string)
    phase.value = 'ok'
  } catch (e) {
    phase.value = 'error'
    error.value = e instanceof Error ? e.message : '加载失败'
  }
}

async function handleAdd() {
  notice.value = ''
  if (!auth.user.value) {
    router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  if (!product.value) {
    return
  }
  if (!Number.isInteger(quantity.value) || quantity.value < 1) {
    error.value = '数量必须为正整数'
    return
  }

  submitting.value = true
  try {
    await addToCart(product.value.id, quantity.value)
    router.push({ name: 'cart' })
  } catch (e) {
    notice.value = e instanceof Error ? e.message : '加入购物车失败'
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<template>
  <main class="page">
    <p class="hint"><RouterLink to="/products">← 返回商品列表</RouterLink></p>

    <p v-if="phase === 'loading'" class="hint block">正在加载商品…</p>
    <p v-else-if="phase === 'error'" class="alert">{{ error }}</p>

    <section v-else-if="product" class="card">
      <div class="detail">
        <div class="thumb large">
          <img
            v-if="product.imageUrl && !failedImage"
            :src="product.imageUrl"
            :alt="product.name"
            @error="failedImage = true"
          />
          <span v-else class="thumb-ph">无图片</span>
        </div>

        <div class="detail-body">
          <h2>{{ product.name }}</h2>
          <p class="price big">¥ {{ product.price.toFixed(2) }}</p>
          <p class="stock" :class="{ out: soldOut }">{{ soldOut ? '暂时缺货' : `库存 ${product.stock}` }}</p>
          <p v-if="offShelf" class="alert">该商品已下架，无法加入购物车。</p>
          <p v-if="notice" class="alert">{{ notice }}</p>

          <p class="desc">{{ product.description || '暂无商品描述。' }}</p>

          <div class="buy">
            <label for="qty">数量</label>
            <input id="qty" v-model.number="quantity" type="number" min="1" :max="product.stock || 1" />
            <button
              type="button"
              class="btn primary"
              :disabled="offShelf || soldOut || submitting"
              @click="handleAdd"
            >
              {{ submitting ? '加入中…' : '加入购物车' }}
            </button>
          </div>
        </div>
      </div>
    </section>
  </main>
</template>
