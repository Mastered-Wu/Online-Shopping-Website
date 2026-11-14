<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { get } from '../api/http'

const phase = ref<'loading' | 'ok' | 'error'>('loading')
const message = ref('')

async function probe() {
  phase.value = 'loading'
  message.value = ''
  try {
    // 该路径不存在，但管理员访问应返回 404（说明已过鉴权），非管理员会得到 403
    await get('/admin/probe')
    phase.value = 'ok'
  } catch (e) {
    const text = e instanceof Error ? e.message : '未知错误'
    if (text.includes('404') || text.includes('不存在')) {
      phase.value = 'ok'
      message.value = '角色校验通过（管理端接口尚未实现）'
    } else {
      phase.value = 'error'
      message.value = text
    }
  }
}

onMounted(probe)
</script>

<template>
  <main class="page">
    <section class="card">
      <h2>管理端</h2>
      <p class="sub">阶段 2 起在此实现商品目录管理、订单处理与销售统计。</p>

      <p v-if="phase === 'loading'" class="hint">正在校验管理员权限…</p>
      <p v-else-if="phase === 'ok'" class="alert ok">{{ message || '管理员权限正常' }}</p>
      <p v-else class="alert">{{ message }}</p>

      <p class="hint">
        权限说明：前端隐藏入口只是体验优化，真正的控制在后端拦截器（AGENTS.md R-02）。
      </p>
    </section>
  </main>
</template>
