<script setup lang="ts">
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuth } from '../stores/auth'

const auth = useAuth()
const router = useRouter()
const route = useRoute()

const username = ref('')
const password = ref('')
const error = ref('')
const submitting = ref(false)

async function submit() {
  if (submitting.value) return
  error.value = ''
  submitting.value = true
  try {
    await auth.login(username.value.trim(), password.value)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/'
    router.replace(redirect)
  } catch (e) {
    error.value = e instanceof Error ? e.message : '登录失败'
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <main class="page">
    <section class="card">
      <h2>登录</h2>
      <p class="sub">使用账号密码登录，管理员与顾客共用入口。</p>

      <form @submit.prevent="submit">
        <p v-if="error" class="alert">{{ error }}</p>

        <div class="field">
          <label for="username">账号</label>
          <input id="username" v-model="username" autocomplete="username" required />
        </div>

        <div class="field">
          <label for="password">密码</label>
          <input
            id="password"
            v-model="password"
            type="password"
            autocomplete="current-password"
            required
          />
        </div>

        <button type="submit" class="btn primary" :disabled="submitting">
          {{ submitting ? '登录中…' : '登录' }}
        </button>
      </form>

      <p class="hint">还没有账号？<RouterLink to="/register">去注册</RouterLink></p>
    </section>
  </main>
</template>
