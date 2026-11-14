<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useAuth } from './stores/auth'

const auth = useAuth()
const router = useRouter()

const user = computed(() => auth.user.value)

async function handleLogout() {
  await auth.logout()
  router.push({ name: 'login' })
}
</script>

<template>
  <header class="topbar">
    <span class="brand">在线购物网站</span>
    <nav class="nav">
      <template v-if="user">
        <RouterLink to="/">首页</RouterLink>
        <RouterLink v-if="user.role === 'ADMIN'" to="/admin">管理端</RouterLink>
        <span class="who">{{ user.username }}（{{ user.role === 'ADMIN' ? '管理员' : '顾客' }}）</span>
        <button type="button" class="btn" @click="handleLogout">退出登录</button>
      </template>
      <template v-else>
        <RouterLink to="/login">登录</RouterLink>
        <RouterLink to="/register">注册</RouterLink>
      </template>
    </nav>
  </header>

  <RouterView />
</template>
