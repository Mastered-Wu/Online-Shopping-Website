<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { get } from '../api/http'
import { useAuth } from '../stores/auth'

interface PingData {
  status: string
  app: string
  time: string
}

const auth = useAuth()
const user = computed(() => auth.user.value)

const phase = ref<'loading' | 'ok' | 'error'>('loading')
const ping = ref<PingData | null>(null)
const message = ref('')

async function check() {
  phase.value = 'loading'
  message.value = ''
  try {
    ping.value = await get<PingData>('/ping')
    phase.value = 'ok'
  } catch (e) {
    phase.value = 'error'
    message.value = e instanceof Error ? e.message : '未知错误'
  }
}

onMounted(check)
</script>

<template>
  <main class="page">
    <section class="card">
      <h2>你好，{{ user?.username }}</h2>
      <p class="sub">阶段 1 已完成：注册、登录、注销、角色权限。</p>

      <p v-if="phase === 'loading'" class="hint">正在检测后端…</p>
      <p v-else-if="phase === 'ok'" class="alert ok">
        后端连通：{{ ping?.app }} / {{ ping?.status }}
      </p>
      <p v-else class="alert">{{ message }}</p>

      <p class="hint">
        商品浏览、购物车、下单将在后续阶段接入。管理端入口见顶部导航（仅管理员可见）。
      </p>

      <button type="button" class="btn" :disabled="phase === 'loading'" @click="check">
        重新检测
      </button>
    </section>
  </main>
</template>
