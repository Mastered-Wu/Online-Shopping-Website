import { createRouter, createWebHistory } from 'vue-router'
import { useAuth } from '../stores/auth'
import ProductListView from '../views/ProductListView.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    // 商品列表对未登录用户公开（FR-02）
    { path: '/', redirect: '/products' },
    { path: '/products', name: 'products', component: ProductListView },
    {
      path: '/products/:id',
      name: 'product-detail',
      component: () => import('../views/ProductDetailView.vue'),
    },
    { path: '/cart', name: 'cart', component: () => import('../views/CartView.vue'), meta: { requiresAuth: true } },
    { path: '/orders', name: 'orders', component: () => import('../views/OrdersView.vue'), meta: { requiresAuth: true } },
    {
      path: '/orders/:id',
      name: 'order-detail',
      component: () => import('../views/OrderDetailView.vue'),
      meta: { requiresAuth: true },
    },
    {
      path: '/admin/products',
      name: 'admin-products',
      component: () => import('../views/AdminProductsView.vue'),
      meta: { requiresAuth: true, requiresAdmin: true },
    },
    {
      path: '/admin/orders',
      name: 'admin-orders',
      component: () => import('../views/AdminOrdersView.vue'),
      meta: { requiresAuth: true, requiresAdmin: true },
    },
    {
      path: '/admin/orders/:id',
      name: 'admin-order-detail',
      component: () => import('../views/AdminOrderDetailView.vue'),
      meta: { requiresAuth: true, requiresAdmin: true },
    },
    {
      path: '/admin/stats',
      name: 'admin-stats',
      component: () => import('../views/AdminStatsView.vue'),
      meta: { requiresAuth: true, requiresAdmin: true },
    },
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/LoginView.vue'),
      meta: { guestOnly: true },
    },
    {
      path: '/register',
      name: 'register',
      component: () => import('../views/RegisterView.vue'),
      meta: { guestOnly: true },
    },
    { path: '/:pathMatch(.*)*', redirect: '/products' },
  ],
})

router.beforeEach(async (to) => {
  const auth = useAuth()
  // 首帧加载登录态，用于顶部导航与后续判定；结果会缓存，不会每次导航都请求
  const current = await auth.loadMe()

  if (!current) {
    if (to.meta.requiresAuth || to.meta.requiresAdmin) {
      return { name: 'login', query: { redirect: to.fullPath } }
    }
    return true
  }

  // 已登录访问登录/注册页：按角色送回各自首页
  if (to.meta.guestOnly) {
    return { name: current.role === 'ADMIN' ? 'admin-products' : 'products' }
  }

  // 管理员只保留后台功能（商品管理 / 统计）；访问顾客侧页面一律导回后台
  if (current.role === 'ADMIN' && !to.meta.requiresAdmin) {
    return { name: 'admin-products' }
  }

  // 顾客不得进入 /admin/**
  if (to.meta.requiresAdmin && current.role !== 'ADMIN') {
    return { name: 'products' }
  }

  return true
})

export default router
