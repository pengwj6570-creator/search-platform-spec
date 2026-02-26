import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  { path: '/', redirect: '/dashboard' },
  { path: '/dashboard', name: 'Dashboard', component: () => import('../views/Dashboard.vue') },
  { path: '/data-sync', name: 'DataSync', component: () => import('../views/DataSyncTest.vue') },
  { path: '/search', name: 'Search', component: () => import('../views/SearchTest.vue') },
  { path: '/performance', name: 'Performance', component: () => import('../views/PerformanceTest.vue') }
]

export default createRouter({
  history: createWebHistory(),
  routes
})
