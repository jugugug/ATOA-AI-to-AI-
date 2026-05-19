import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const SEEKER_HOME = '/resume'
const RECRUITER_HOME = '/jobs/manage'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/auth/LoginView.vue'),
    meta: { guest: true },
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/auth/RegisterView.vue'),
    meta: { guest: true },
  },
  {
    path: '/',
    component: () => import('@/components/layout/AppLayout.vue'),
    meta: { requiresAuth: true },
    children: [
      {
        path: '',
        name: 'Dashboard',
        component: () => import('@/views/common/DashboardView.vue'),
      },
      {
        path: 'notifications',
        name: 'Notifications',
        component: () => import('@/views/common/NotificationsView.vue'),
      },
      {
        path: 'resume',
        name: 'Resume',
        component: () => import('@/views/seeker/ResumeView.vue'),
        meta: { role: 'SEEKER' },
      },
      {
        path: 'matches',
        name: 'SeekerMatches',
        component: () => import('@/views/seeker/MatchesView.vue'),
        meta: { role: 'SEEKER' },
      },
      {
        path: 'match/:id',
        name: 'SeekerMatchDetail',
        component: () => import('@/views/seeker/MatchDetailView.vue'),
        meta: { role: 'SEEKER' },
      },
      {
        path: 'jobs',
        name: 'BrowseJobs',
        component: () => import('@/views/seeker/BrowseJobsView.vue'),
        meta: { role: 'SEEKER' },
      },
      {
        path: 'jobs/manage',
        name: 'ManageJobs',
        component: () => import('@/views/recruiter/ManageJobsView.vue'),
        meta: { role: 'RECRUITER' },
      },
      {
        path: 'jobs/create',
        name: 'CreateJob',
        component: () => import('@/views/recruiter/CreateJobView.vue'),
        meta: { role: 'RECRUITER' },
      },
      {
        path: 'jobs/:id/edit',
        name: 'EditJob',
        component: () => import('@/views/recruiter/EditJobView.vue'),
        meta: { role: 'RECRUITER' },
      },
      {
        path: 'recruiter/matches',
        name: 'RecruiterMatches',
        component: () => import('@/views/recruiter/MatchesView.vue'),
        meta: { role: 'RECRUITER' },
      },
      {
        path: 'recruiter/match/:id',
        name: 'RecruiterMatchDetail',
        component: () => import('@/views/recruiter/MatchDetailView.vue'),
        meta: { role: 'RECRUITER' },
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/',
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

let userFetched = false

router.beforeEach(async (to, _from, next) => {
  const auth = useAuthStore()
  const loggedIn = !!auth.accessToken && !!auth.user

  if (auth.accessToken && !auth.user && !userFetched) {
    userFetched = true
    await auth.fetchCurrentUser()
  }

  if (to.meta.requiresAuth && !loggedIn) {
    return next({ name: 'Login', query: { redirect: to.fullPath } })
  }

  if (to.meta.guest && loggedIn) {
    const home = auth.isSeeker ? SEEKER_HOME : RECRUITER_HOME
    return next(home)
  }

  if (to.meta.role && auth.user?.role !== to.meta.role) {
    const home = auth.isSeeker ? SEEKER_HOME : RECRUITER_HOME
    return next(home)
  }

  if (to.name === 'Dashboard' && loggedIn) {
    const home = auth.isSeeker ? SEEKER_HOME : RECRUITER_HOME
    return next(home)
  }

  next()
})

export default router
export { SEEKER_HOME, RECRUITER_HOME }
