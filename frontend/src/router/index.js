import { createRouter, createWebHashHistory } from 'vue-router'
import { useAuth } from '@/stores/auth'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/pages/Login.vue'),
    meta: { public: true, title: 'Sign in' }
  },
  {
    path: '/',
    component: () => import('@/layouts/MainLayout.vue'),
    children: [
      {
        path: '',
        name: 'dashboard',
        component: () => import('@/pages/Dashboard.vue'),
        meta: { title: 'Dashboard' }
      },
      {
        path: 'admin/majors',
        name: 'admin-majors',
        component: () => import('@/pages/AdminMajors.vue'),
        meta: { title: 'Majors', roles: ['ADMIN'] }
      },
      {
        path: 'admin/classes',
        name: 'admin-classes',
        component: () => import('@/pages/AdminClasses.vue'),
        meta: { title: 'Classes', roles: ['ADMIN'] }
      },
      {
        path: 'admin/users',
        name: 'admin-users',
        component: () => import('@/pages/AdminUsers.vue'),
        meta: { title: 'User accounts', roles: ['ADMIN'] }
      },
      {
        path: 'admin/categories',
        name: 'admin-categories',
        component: () => import('@/pages/AdminCategories.vue'),
        meta: { title: 'Evaluation rules', roles: ['ADMIN'] }
      },
      {
        path: 'reviews/first',
        name: 'first-review',
        component: () => import('@/pages/ReviewQueue.vue'),
        props: { tier: 'first' },
        meta: { title: 'First-tier review', roles: ['CLASS_REP'] }
      },
      {
        path: 'reviews/second',
        name: 'second-review',
        component: () => import('@/pages/ReviewQueue.vue'),
        props: { tier: 'second' },
        meta: { title: 'Second-tier review', roles: ['ADVISOR'] }
      },
      {
        path: 'scores',
        name: 'scores',
        component: () => import('@/pages/ScoreManagement.vue'),
        meta: { title: 'Score management', roles: ['ADMIN', 'ADVISOR'] }
      },
      {
        path: 'rankings',
        name: 'rankings',
        component: () => import('@/pages/Rankings.vue'),
        meta: { title: 'Rankings', roles: ['ADMIN', 'ADVISOR'] }
      },
      {
        path: 'student/applications',
        name: 'student-applications',
        component: () => import('@/pages/StudentApplications.vue'),
        meta: { title: 'My applications', roles: ['STUDENT'] }
      },
      {
        path: 'student/evaluation',
        name: 'student-evaluation',
        component: () => import('@/pages/MyEvaluation.vue'),
        meta: { title: 'My evaluation', roles: ['STUDENT'] }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/'
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach(async (to) => {
  const auth = useAuth()
  document.title = to.meta.title ? `${to.meta.title} | CampusEval` : 'CampusEval'

  if (to.meta.public) {
    if (auth.state.token && to.name === 'login') {
      return '/'
    }
    return true
  }

  if (!auth.state.token) {
    return { path: '/login', query: to.fullPath !== '/' ? { redirect: to.fullPath } : {} }
  }

  if (!auth.state.loaded || !auth.state.user) {
    try {
      await auth.refreshUser()
    } catch {
      auth.logout()
      return { path: '/login', query: { redirect: to.fullPath } }
    }
  }

  if (to.meta.roles && !to.meta.roles.includes(auth.state.user.role)) {
    return '/'
  }
  return true
})

export default router
