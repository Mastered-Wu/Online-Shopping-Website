<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { register } from '../api/auth'
import { useAuth } from '../stores/auth'

const router = useRouter()
const auth = useAuth()

const username = ref('')
const email = ref('')
const password = ref('')
const error = ref('')
const submitting = ref(false)

async function submit() {
  if (submitting.value) return
  error.value = ''
  submitting.value = true
  try {
    await register(username.value.trim(), email.value.trim(), password.value)
    await auth.login(username.value.trim(), password.value)
    router.replace('/')
  } catch (e) {
    error.value = e instanceof Error ? e.message : '注册失败'
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <main class="page">
    <section class="card">
      <h2>注册</h2>
      <p class="sub">创建顾客账号，注册后自动登录。</p>

      <form @submit.prevent="submit">
        <p v-if="error" class="alert">{{ error }}</p>

        <div class="field">
          <label for="username">账号</label>
          <input id="username" v-model="username" autocomplete="username" required />
          <p class="hint">3~20 位，仅字母、数字、下划线</p>
        </div>

        <div class="field">
          <label for="email">邮箱</label>
          <input id="email" v-model="email" type="email" autocomplete="email" required />
          <p class="hint">用于接收发货通知</p>
        </div>

        <div class="field">
          <label for="password">密码</label>
          <input
            id="password"
            v-model="password"
            type="password"
            autocomplete="new-password"
            required
          />
          <p class="hint">至少 6 位</p>
        </div>

        <button type="submit" class="btn primary" :disabled="submitting">
          {{ submitting ? '提交中…' : '注册' }}
        </button>
      </form>

      <p class="hint">已有账号？<RouterLink to="/login">去登录</RouterLink></p>
    </section>
  </main>
</template>
