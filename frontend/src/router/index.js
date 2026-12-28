import { createRouter, createWebHistory } from 'vue-router'

const LayoutView = () => import('@/views/LayoutView.vue')

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
    meta: { title: '登录', public: true }
  },
  {
    path: '/',
    component: LayoutView,
    redirect: '/home',
    children: [
      {
        path: 'home',
        name: 'home',
        component: () => import('@/views/HomeView.vue'),
        meta: { title: '首页' }
      },
      {
        path: 'projects',
        name: 'projects',
        component: () => import('@/views/ProjectView.vue'),
        meta: { title: '评审项目', roles: [3] }
      },
      {
        path: 'quotas',
        name: 'quotas',
        component: () => import('@/views/QuotaView.vue'),
        meta: { title: '名额下达', roles: [3] }
      },
      {
        path: 'applications',
        name: 'applications',
        component: () => import('@/views/ApplicationView.vue'),
        meta: { title: '我的申请', roles: [0] }
      },
      {
        path: 'application-query',
        name: 'applicationQuery',
        component: () => import('@/views/ApplicationAdminView.vue'),
        meta: { title: '申请查询', roles: [2, 3] }
      },
      {
        path: 'students',
        name: 'students',
        component: () => import('@/views/StudentAccountView.vue'),
        meta: { title: '学生账号', roles: [2, 3] }
      },
      {
        path: 'stats',
        name: 'stats',
        component: () => import('@/views/StatsView.vue'),
        meta: { title: '统计看板', roles: [2, 3] }
      },
      {
        path: 'logs',
        name: 'logs',
        component: () => import('@/views/LogView.vue'),
        meta: { title: '操作日志', roles: [3] }
      },
      {
        path: 'org',
        name: 'org',
        component: () => import('@/views/OrgView.vue'),
        meta: { title: '组织架构', roles: [3] }
      },
      {
        path: 'notices',
        name: 'notices',
        component: () => import('@/views/NoticeAdminView.vue'),
        meta: { title: '公示与申诉', roles: [2, 3] }
      },
      {
        path: 'publicity',
        name: 'publicity',
        component: () => import('@/views/PublicityView.vue'),
        meta: { title: '公示公告' }
      },
      {
        path: 'notifications',
        name: 'notifications',
        component: () => import('@/views/NotificationView.vue'),
        meta: { title: '消息中心' }
      }
    ]
  },
  {
    path: '/print/application/:id',
    name: 'print-application',
    component: () => import('@/views/PrintApplicationView.vue'),
    meta: { title: '打印申请审批表', roles: [2, 3] }
  },
  {
    // 未匹配到的地址统一回首页（未登录时会被守卫再导向 /login）
    path: '/:pathMatch(.*)*',
    redirect: '/home'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

function readUser() {
  try {
    return JSON.parse(localStorage.getItem('userInfo') || 'null')
  } catch (e) {
    return null
  }
}

// 路由守卫：未登录只能停留在白名单页面；已登录按角色放行
router.beforeEach((to) => {
  const token = localStorage.getItem('token')

  if (!to.meta.public && !token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  if (to.path === '/login' && token) {
    return { path: '/home' }
  }

  const user = readUser()
  const role = user ? user.role : null

  // 首次登录 / 密码被重置后必须先在首页完成改密，避免直接改地址进入业务页面
  if (user && user.mustChangePassword && to.path !== '/home') {
    return { path: '/home' }
  }

  if (Array.isArray(to.meta.roles)) {
    if (role === null || !to.meta.roles.includes(role)) {
      return { path: '/home' }
    }
  }

  return true
})

router.afterEach((to) => {
  const base = '奖助学金评审流程管理系统'
  document.title = to.meta.title ? `${to.meta.title} - ${base}` : base
})

export default router
