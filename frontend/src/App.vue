<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useAuth } from './stores/auth'

const auth = useAuth()
const router = useRouter()

const user = computed(() => auth.user.value)

async function handleLogout() {
  await auth.logout()
  router.push({ name: 'products' })
}
</script>

<template>
  <header class="topbar">
    <RouterLink to="/products" class="brand">在线购物网站</RouterLink>
    <nav class="nav">
      <RouterLink to="/products">商品</RouterLink>
      <template v-if="user">
        <RouterLink to="/cart">购物车</RouterLink>
        <RouterLink to="/orders">我的订单</RouterLink>
        <RouterLink v-if="user.role === 'ADMIN'" to="/admin/products">商品管理</RouterLink>
        <RouterLink v-if="user.role === 'ADMIN'" to="/admin/orders">订单管理</RouterLink>
        <RouterLink v-if="user.role === 'ADMIN'" to="/admin/stats">销售统计</RouterLink>
        <span class="who">{{ user.username }}（{{ user.role === 'ADMIN' ? '管理员' : '顾客' }}）</span>
        <button type="button" class="btn small" @click="handleLogout">退出登录</button>
      </template>
      <template v-else>
        <RouterLink to="/login">登录</RouterLink>
        <RouterLink to="/register">注册</RouterLink>
      </template>
    </nav>
  </header>

  <RouterView />
</template>
