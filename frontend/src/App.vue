<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useAuth } from './stores/auth'

const auth = useAuth()
const router = useRouter()

const user = computed(() => auth.user.value)
const isAdmin = computed(() => user.value?.role === 'ADMIN')
/** 管理员进后台，顾客/游客进商品页 */
const home = computed(() => (isAdmin.value ? '/admin/products' : '/products'))

async function handleLogout() {
  await auth.logout()
  router.push({ name: 'login' })
}
</script>

<template>
  <header class="topbar">
    <RouterLink :to="home" class="brand">在线购物网站</RouterLink>
    <nav class="nav">
      <!-- 管理员：后台三个入口 -->
      <template v-if="isAdmin">
        <RouterLink to="/admin/products" class="nav-strong">商品管理</RouterLink>
        <RouterLink to="/admin/orders" class="nav-strong">订单管理</RouterLink>
        <RouterLink to="/admin/stats" class="nav-strong">销售统计</RouterLink>
      </template>
      <!-- 顾客 / 未登录：顾客侧功能 -->
      <template v-else>
        <RouterLink to="/products">商品</RouterLink>
        <template v-if="user">
          <RouterLink to="/cart">购物车</RouterLink>
          <RouterLink to="/orders">我的订单</RouterLink>
        </template>
      </template>

      <template v-if="user">
        <span class="who">{{ user.username }}（{{ isAdmin ? '管理员' : '顾客' }}）</span>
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
