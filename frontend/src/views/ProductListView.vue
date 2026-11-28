<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { fetchProducts, type Product } from '../api/products'
import { addToCart } from '../api/cart'
import { useAuth } from '../stores/auth'

const PAGE_SIZE = 8

const router = useRouter()
const auth = useAuth()

const phase = ref<'loading' | 'ok' | 'empty' | 'error'>('loading')
const error = ref('')
const items = ref<Product[]>([])
const total = ref(0)
const page = ref(1)
const keyword = ref('')
const submitting = ref<number | null>(null)
const notice = ref('')
const noticeError = ref('')
const failedImages = ref<Set<number>>(new Set())

const totalPages = computed(() => Math.max(Math.ceil(total.value / PAGE_SIZE), 1))

async function load() {
  phase.value = 'loading'
  error.value = ''
  noticeError.value = ''
  try {
    const result = await fetchProducts({ keyword: keyword.value, page: page.value, size: PAGE_SIZE })
    items.value = result.items
    total.value = result.total
    phase.value = result.items.length > 0 ? 'ok' : 'empty'
  } catch (e) {
    phase.value = 'error'
    error.value = e instanceof Error ? e.message : '加载失败'
  }
}

function search() {
  page.value = 1
  load()
}

function reset() {
  keyword.value = ''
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

function markImageFailed(id: number) {
  failedImages.value = new Set(failedImages.value).add(id)
}

async function handleAdd(product: Product) {
  notice.value = ''
  noticeError.value = ''

  if (!auth.user.value) {
    router.push({ name: 'login', query: { redirect: '/products' } })
    return
  }

  submitting.value = product.id
  try {
    await addToCart(product.id, 1)
    notice.value = `已加入购物车：${product.name}`
  } catch (e) {
    noticeError.value = e instanceof Error ? e.message : '加入购物车失败'
  } finally {
    submitting.value = null
  }
}

onMounted(load)
</script>

<template>
  <main class="page wide">
    <div class="toolbar">
      <h2 class="title">商品列表</h2>
      <div class="search">
        <input v-model.trim="keyword" type="text" placeholder="按名称前缀查询，如「机械」" @keyup.enter="search" />
        <button type="button" class="btn primary" @click="search">查询</button>
        <button type="button" class="btn" @click="reset">重置</button>
      </div>
    </div>

    <p v-if="notice" class="alert ok">{{ notice }} —— <RouterLink to="/cart">去购物车</RouterLink></p>
    <p v-if="noticeError" class="alert">{{ noticeError }}</p>

    <p v-if="phase === 'loading'" class="hint block">正在加载商品…</p>
    <p v-else-if="phase === 'error'" class="alert">{{ error }}</p>
    <p v-else-if="phase === 'empty'" class="empty">
      没有符合条件的商品。{{ keyword ? '换个关键词试试。' : '' }}
    </p>

    <template v-else>
      <div class="grid">
        <article v-for="product in items" :key="product.id" class="product">
          <div class="thumb">
            <img
              v-if="product.imageUrl && !failedImages.has(product.id)"
              :src="product.imageUrl"
              :alt="product.name"
              loading="lazy"
              @error="markImageFailed(product.id)"
            />
            <span v-else class="thumb-ph">无图片</span>
          </div>
          <div class="product-body">
            <RouterLink :to="`/products/${product.id}`" class="product-name">{{ product.name }}</RouterLink>
            <p class="price">¥ {{ product.price.toFixed(2) }}</p>
            <p class="stock" :class="{ out: product.stock === 0 }">
              {{ product.stock > 0 ? `库存 ${product.stock}` : '暂时缺货' }}
            </p>
            <button
              type="button"
              class="btn primary block"
              :disabled="product.stock === 0 || submitting === product.id"
              @click="handleAdd(product)"
            >
              {{ product.stock === 0 ? '已售罄' : submitting === product.id ? '加入中…' : '加入购物车' }}
            </button>
          </div>
        </article>
      </div>

      <div class="pager">
        <button type="button" class="btn" :disabled="page <= 1" @click="go(page - 1)">上一页</button>
        <span>第 {{ page }} / {{ totalPages }} 页 · 共 {{ total }} 件</span>
        <button type="button" class="btn" :disabled="page >= totalPages" @click="go(page + 1)">下一页</button>
      </div>
    </template>
  </main>
</template>
