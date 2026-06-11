import { createRouter, createWebHistory } from 'vue-router'

import Login from '../views/LoginPage.vue'
import Register from '../views/RegisterPage.vue'
import MyStrategy from '../views/MyStrategyPage.vue'
import Data from '../views/DataPage.vue'
import Code from '../views/CodePage.vue'
import Factor from '../views/FactorPage.vue'

const routes = [
  {
    path: '/',
    redirect: '/login',
  },
  {
    path: '/login',
    name: 'login',
    component: Login,
  },
  {
    path: '/register',
    name: 'register',
    component: Register,
  },
  {
    path: '/my_strategy',
    name: 'myStrategy',
    component: MyStrategy,
  },
  {
    path: '/data',
    name: 'data',
    component: Data,
  },
  {
    path: '/code',
    name: 'code',
    component: Code,
  },
  {
  path: '/backtest-detail/:backtestId',
  name: 'backtestDetail',
  component: () => import('../views/BacktestDetailPage.vue'),
  },
  {
  path: '/forum',
  name: 'forum',
  component: () => import('../views/ForumListPage.vue'),
  },
  {
    path: '/forum/create',
    name: 'forumCreate',
    component: () => import('../views/ForumCreatePage.vue'),
  },
  {
    path: '/forum/:postId',
    name: 'forumDetail',
    component: () => import('../views/ForumDetailPage.vue'),
  },
  {
    path: '/forum/me',
    name: 'forumMe',
    component: () => import('../views/ForumMePage.vue'),
  },
  {
  path: '/factor',
  name: 'factor',
  component: Factor,
},
  {
    path: '/admin',
    component: () => import('../views/admin/AdminLayout.vue'),
    meta: { requiresAdmin: true },
    redirect: '/admin/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'adminDashboard',
        component: () => import('../views/admin/AdminDashboardPage.vue'),
      },
      {
        path: 'backtests',
        name: 'adminBacktests',
        component: () => import('../views/admin/AdminBacktestsPage.vue'),
      },
      {
        path: 'backtests/:backtestId',
        name: 'adminBacktestDetail',
        component: () => import('../views/admin/AdminBacktestDetailPage.vue'),
      },
      {
        path: 'data',
        name: 'adminData',
        component: () => import('../views/admin/AdminDataPage.vue'),
      },
      {
        path: 'forum',
        name: 'adminForum',
        component: () => import('../views/admin/AdminForumPage.vue'),
      },
      {
        path: 'users',
        name: 'adminUsers',
        component: () => import('../views/admin/AdminUsersPage.vue'),
      },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to, from, next) => {
  if (!to.matched.some((record) => record.meta.requiresAdmin)) {
    next()
    return
  }

  const role = sessionStorage.getItem('user_role')
  if (role === 'ADMIN') {
    next()
    return
  }

  next('/login')
})

export default router
