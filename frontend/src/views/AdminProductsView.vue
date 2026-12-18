<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  changeProductStatus,
  createProduct,
  deleteProduct,
  fetchAdminProducts,
  restockProduct,
  updateProduct,
  type Product,
  type ProductSavePayload,
  type ProductStatus,
} from '../api/products'

const PAGE_SIZE = 10

const phase = ref<'loading' | 'ok' | 'empty' | 'error'>('loading')
const error = ref('')
const notice = ref('')
const items = ref<Product[]>([])
const total = ref(0)
const page = ref(1)
const keyword = ref('')
const statusFilter = ref<ProductStatus | ''>('')

const formOpen = ref(false)
const editingId = ref<number | null>(null)
const saving = ref(false)
const formError = ref('')
const busyId = ref<number | null>(null)

const form = reactive({
  name: '',
  description: '',
  price: 0,
  stock: 0,
  imageUrl: '',
  status: 'ON_SALE' as ProductStatus,
})

// 补货弹窗
const restockTarget = ref<Product | null>(null)
const restockQty = ref<number | null>(10)
const restockError = ref('')
const restocking = ref(false)

const totalPages = computed(() => Math.max(Math.ceil(total.value / PAGE_SIZE), 1))
/** 本页缺货与低库存数量（仅作提示，数据来自当前页） */
const pageHint = computed(() => {
  const out = items.value.filter((p) => p.stock === 0).length
  const low = items.value.filter((p) => p.stock > 0 && p.stock < 20).length
  return { out, low }
})

async function load() {
  phase.value = 'loading'
  error.value = ''
  try {
    const result = await fetchAdminProducts({
      keyword: keyword.value,
      status: statusFilter.value,
      page: page.value,
      size: PAGE_SIZE,
    })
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

function resetFilters() {
  keyword.value = ''
  statusFilter.value = ''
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

function openCreate() {
  editingId.value = null
  formError.value = ''
  Object.assign(form, { name: '', description: '', price: 0, stock: 0, imageUrl: '', status: 'ON_SALE' })
  formOpen.value = true
}

function openEdit(product: Product) {
  editingId.value = product.id
  formError.value = ''
  Object.assign(form, {
    name: product.name,
    description: product.description ?? '',
    price: product.price,
    stock: product.stock,
    imageUrl: product.imageUrl ?? '',
    status: product.status,
  })
  formOpen.value = true
}

async function submit() {
  formError.value = ''

  if (!form.name.trim()) {
    formError.value = '商品名称不能为空'
    return
  }
  if (!Number.isFinite(form.price) || form.price < 0) {
    formError.value = '价格必须是不小于 0 的数字'
    return
  }
  if (!Number.isInteger(form.stock) || form.stock < 0) {
    formError.value = '库存必须是不小于 0 的整数'
    return
  }

  const payload: ProductSavePayload = {
    name: form.name.trim(),
    description: form.description.trim() || undefined,
    price: form.price,
    stock: form.stock,
    imageUrl: form.imageUrl.trim() || undefined,
    status: form.status,
  }

  saving.value = true
  try {
    if (editingId.value === null) {
      await createProduct(payload)
      notice.value = `已新增商品：${payload.name}`
    } else {
      await updateProduct(editingId.value, payload)
      notice.value = `已保存商品：${payload.name}`
    }
    formOpen.value = false
    await load()
  } catch (e) {
    formError.value = e instanceof Error ? e.message : '保存失败'
  } finally {
    saving.value = false
  }
}

async function toggleStatus(product: Product) {
  notice.value = ''
  busyId.value = product.id
  const target: ProductStatus = product.status === 'ON_SALE' ? 'OFF_SHELF' : 'ON_SALE'
  try {
    await changeProductStatus(product.id, target)
    notice.value = target === 'ON_SALE' ? `已上架：${product.name}` : `已下架：${product.name}`
    await load()
  } catch (e) {
    notice.value = e instanceof Error ? e.message : '状态修改失败'
  } finally {
    busyId.value = null
  }
}

// ---------- 补货弹窗 ----------

function openRestock(product: Product) {
  notice.value = ''
  restockError.value = ''
  restockQty.value = 10
  restockTarget.value = product
}

function closeRestock() {
  if (restocking.value) {
    return
  }
  restockTarget.value = null
  restockError.value = ''
}

function bumpRestock(step: number) {
  const base = Number(restockQty.value) || 0
  restockQty.value = Math.min(100000, Math.max(1, base + step))
}

async function submitRestock() {
  const target = restockTarget.value
  if (!target) {
    return
  }
  const qty = Number(restockQty.value)
  if (!Number.isInteger(qty) || qty < 1) {
    restockError.value = '补货数量必须是正整数'
    return
  }
  if (qty > 100000) {
    restockError.value = '单次补货不能超过 100000'
    return
  }

  restockError.value = ''
  restocking.value = true
  try {
    const updated = await restockProduct(target.id, qty)
    notice.value = `已补货：${target.name} +${qty}，当前库存 ${updated.stock}`
    restockTarget.value = null
    await load()
  } catch (e) {
    restockError.value = e instanceof Error ? e.message : '补货失败'
  } finally {
    restocking.value = false
  }
}

async function remove(product: Product) {
  notice.value = ''
  if (!window.confirm(`确定删除商品「${product.name}」？已有订单引用的商品只能下架。`)) {
    return
  }
  busyId.value = product.id
  try {
    await deleteProduct(product.id)
    notice.value = `已删除：${product.name}`
    await load()
  } catch (e) {
    notice.value = e instanceof Error ? e.message : '删除失败'
  } finally {
    busyId.value = null
  }
}

onMounted(load)
</script>

<template>
  <main class="page wide">
    <div class="toolbar">
      <div>
        <h2 class="title">商品管理</h2>
        <p class="page-sub">共 {{ total }} 件商品 · 本页缺货 {{ pageHint.out }} 件、低库存 {{ pageHint.low }} 件</p>
      </div>
      <div class="filters-inline">
        <RouterLink to="/admin/stats" class="btn">看销售统计</RouterLink>
        <button type="button" class="btn primary" @click="openCreate">新增商品</button>
      </div>
    </div>

    <p v-if="notice" class="alert ok">{{ notice }}</p>

    <div class="filters panel">
      <input v-model.trim="keyword" type="text" placeholder="按名称前缀查询，如「机械」" @keyup.enter="search" />
      <select v-model="statusFilter">
        <option value="">全部状态</option>
        <option value="ON_SALE">在售</option>
        <option value="OFF_SHELF">已下架</option>
      </select>
      <button type="button" class="btn primary" @click="search">查询</button>
      <button type="button" class="btn" @click="resetFilters">重置</button>
    </div>

    <section v-if="formOpen" class="card form-card">
      <h3>{{ editingId === null ? '新增商品' : `编辑商品 #${editingId}` }}</h3>
      <p v-if="formError" class="alert">{{ formError }}</p>

      <div class="form-grid">
        <div class="field">
          <label for="f-name">名称</label>
          <input id="f-name" v-model="form.name" type="text" maxlength="120" />
        </div>
        <div class="field">
          <label for="f-price">价格（元）</label>
          <input id="f-price" v-model.number="form.price" type="number" min="0" step="0.01" />
        </div>
        <div class="field">
          <label for="f-stock">库存</label>
          <input id="f-stock" v-model.number="form.stock" type="number" min="0" step="1" />
        </div>
        <div class="field">
          <label for="f-status">状态</label>
          <select id="f-status" v-model="form.status">
            <option value="ON_SALE">在售</option>
            <option value="OFF_SHELF">已下架</option>
          </select>
        </div>
        <div class="field span2">
          <label for="f-image">图片地址（可空）</label>
          <input id="f-image" v-model="form.imageUrl" type="text" maxlength="255" />
        </div>
        <div class="field span2">
          <label for="f-desc">描述（可空）</label>
          <textarea id="f-desc" v-model="form.description" rows="3" maxlength="2000"></textarea>
        </div>
      </div>

      <div class="form-actions">
        <button type="button" class="btn primary" :disabled="saving" @click="submit">
          {{ saving ? '保存中…' : '保存' }}
        </button>
        <button type="button" class="btn" :disabled="saving" @click="formOpen = false">取消</button>
      </div>
    </section>

    <p v-if="phase === 'loading' && !formOpen" class="hint block">正在加载商品…</p>
    <p v-else-if="phase === 'error'" class="alert">{{ error }}</p>
    <p v-else-if="phase === 'empty'" class="empty">没有符合条件的商品。</p>

    <template v-else-if="phase === 'ok'">
      <table class="table admin-table">
        <thead>
          <tr>
            <th>ID</th>
            <th>商品</th>
            <th class="num">价格</th>
            <th class="num">库存</th>
            <th>状态</th>
            <th class="ops">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="product in items" :key="product.id">
            <td class="mono">{{ product.id }}</td>
            <td>
              <div class="product-cell">
                <div class="cell-thumb">
                  <img v-if="product.imageUrl" :src="product.imageUrl" :alt="product.name" loading="lazy" />
                </div>
                <div>
                  <div class="product-name-cell">{{ product.name }}</div>
                  <div class="muted-text">商品 #{{ product.id }} · {{ product.status === 'ON_SALE' ? '在售' : '已下架' }}</div>
                </div>
              </div>
            </td>
            <td class="num">¥ {{ product.price.toFixed(2) }}</td>
            <td class="num">
              <span class="stock-num" :class="{ out: product.stock === 0, low: product.stock > 0 && product.stock < 20 }">
                {{ product.stock }}
              </span>
              <span v-if="product.stock === 0" class="badge danger-badge">缺货</span>
              <span v-else-if="product.stock < 20" class="badge warn">偏低</span>
            </td>
            <td>
              <span class="badge" :class="product.status === 'ON_SALE' ? 'ok' : 'muted'">
                {{ product.status === 'ON_SALE' ? '在售' : '已下架' }}
              </span>
            </td>
            <td class="ops">
              <button type="button" class="btn small primary" @click="openRestock(product)">补货</button>
              <button type="button" class="btn small" @click="openEdit(product)">编辑</button>
              <button
                type="button"
                class="btn small"
                :disabled="busyId === product.id"
                @click="toggleStatus(product)"
              >
                {{ product.status === 'ON_SALE' ? '下架' : '上架' }}
              </button>
              <button
                type="button"
                class="btn small danger"
                :disabled="busyId === product.id"
                @click="remove(product)"
              >
                删除
              </button>
            </td>
          </tr>
        </tbody>
      </table>

      <div class="pager">
        <button type="button" class="btn" :disabled="page <= 1" @click="go(page - 1)">上一页</button>
        <span>第 {{ page }} / {{ totalPages }} 页 · 共 {{ total }} 件</span>
        <button type="button" class="btn" :disabled="page >= totalPages" @click="go(page + 1)">下一页</button>
      </div>
    </template>

    <!-- 补货弹窗 -->
    <div v-if="restockTarget" class="modal-mask" @click.self="closeRestock">
      <div class="modal" role="dialog" aria-modal="true">
        <h3>补货 · {{ restockTarget.name }}</h3>
        <p class="modal-sub">当前库存 <strong>{{ restockTarget.stock }}</strong> 件，补货后在现有库存上累加。</p>
        <p v-if="restockError" class="alert">{{ restockError }}</p>
        <label class="field-label" for="restock-qty">补货数量</label>
        <div class="restock-row">
          <button type="button" class="btn small" @click="bumpRestock(-10)">-10</button>
          <button type="button" class="btn small" @click="bumpRestock(-1)">-1</button>
          <input id="restock-qty" v-model.number="restockQty" type="number" min="1" max="100000" step="1" />
          <button type="button" class="btn small" @click="bumpRestock(1)">+1</button>
          <button type="button" class="btn small" @click="bumpRestock(10)">+10</button>
          <button type="button" class="btn small" @click="bumpRestock(50)">+50</button>
        </div>
        <p class="hint">补货后库存将为 <strong>{{ Math.max(0, (Number(restockQty) || 0) + restockTarget.stock) }}</strong></p>
        <div class="form-actions">
          <button type="button" class="btn primary" :disabled="restocking" @click="submitRestock">
            {{ restocking ? '补货中…' : '确认补货' }}
          </button>
          <button type="button" class="btn" :disabled="restocking" @click="closeRestock">取消</button>
        </div>
      </div>
    </div>
  </main>
</template>
