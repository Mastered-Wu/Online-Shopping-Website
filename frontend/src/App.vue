<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { get } from './api/http'

interface PingData {
  status: string
  app: string
  time: string
}

type Phase = 'loading' | 'ok' | 'error'

const phase = ref<Phase>('loading')
const data = ref<PingData | null>(null)
const message = ref('')

async function check() {
  phase.value = 'loading'
  message.value = ''
  try {
    data.value = await get<PingData>('/ping')
    phase.value = 'ok'
  } catch (error) {
    phase.value = 'error'
    message.value = error instanceof Error ? error.message : '未知错误'
  }
}

onMounted(check)
</script>

<template>
  <main class="page">
    <header class="head">
      <h1>在线购物网站</h1>
      <p class="sub">阶段 0 骨架 · 前后端连通性验证</p>
    </header>

    <section class="card">
      <div class="row">
        <span class="label">后端服务</span>
        <span class="badge" :class="phase">
          {{ phase === 'loading' ? '检测中' : phase === 'ok' ? '已连通' : '不可用' }}
        </span>
      </div>

      <p v-if="phase === 'loading'" class="hint">正在请求 /api/ping …</p>

      <dl v-else-if="phase === 'ok' && data" class="kv">
        <dt>服务名</dt>
        <dd>{{ data.app }}</dd>
        <dt>状态</dt>
        <dd>{{ data.status }}</dd>
        <dt>服务端时间</dt>
        <dd>{{ data.time }}</dd>
      </dl>

      <div v-else class="error">
        <p>{{ message }}</p>
        <p class="hint">确认后端已在 8080 端口启动，或检查 vite 代理配置。</p>
      </div>

      <button type="button" class="btn" :disabled="phase === 'loading'" @click="check">
        重新检测
      </button>
    </section>
  </main>
</template>

<style scoped>
.page {
  max-width: 640px;
  margin: 0 auto;
  padding: 48px 20px;
}

.head h1 {
  font-size: 22px;
  font-weight: 500;
  margin: 0 0 6px;
}

.sub {
  margin: 0 0 28px;
  font-size: 13px;
  color: #5f5e5a;
}

.card {
  border: 1px solid #e3e3e3;
  border-radius: 12px;
  padding: 20px;
  background: #fff;
}

.row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}

.label {
  font-size: 14px;
  font-weight: 500;
}

.badge {
  font-size: 12px;
  padding: 3px 10px;
  border-radius: 999px;
  border: 1px solid transparent;
}

.badge.loading {
  background: #f1efe8;
  color: #5f5e5a;
}

.badge.ok {
  background: #e1f5ee;
  color: #0f6e56;
  border-color: #9fe1cb;
}

.badge.error {
  background: #fcebeb;
  color: #a32d2d;
  border-color: #f7c1c1;
}

.kv {
  display: grid;
  grid-template-columns: 96px 1fr;
  gap: 8px 12px;
  margin: 0 0 18px;
  font-size: 13px;
}

.kv dt {
  color: #5f5e5a;
}

.kv dd {
  margin: 0;
  font-family: ui-monospace, Consolas, monospace;
}

.hint {
  font-size: 12px;
  color: #888780;
  margin: 0 0 12px;
}

.error p {
  font-size: 13px;
  color: #a32d2d;
  margin: 0 0 8px;
}

.btn {
  font: inherit;
  font-size: 13px;
  padding: 7px 16px;
  border-radius: 8px;
  border: 1px solid #b4b2a9;
  background: #f7f7f5;
  cursor: pointer;
}

.btn:disabled {
  opacity: 0.6;
  cursor: default;
}
</style>
