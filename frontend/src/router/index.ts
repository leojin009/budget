import { createRouter, createWebHashHistory } from 'vue-router'

const router = createRouter({
  history: createWebHashHistory(),
  routes: [
    { path: '/login', name: 'Login', component: () => import('@/views/Login.vue'), meta: { public: true } },
    {
      path: '/',
      component: () => import('@/views/Layout.vue'),
      redirect: '/home',
      children: [
        { path: 'home', name: 'Home', component: () => import('@/views/Home.vue'), meta: { title: '首页' } },
        { path: 'departments', name: 'Departments', component: () => import('@/views/DepartmentList.vue'), meta: { title: '部门管理' } },
        { path: 'subjects', name: 'Subjects', component: () => import('@/views/SubjectList.vue'), meta: { title: '科目管理' } },
        { path: 'projects', name: 'Projects', component: () => import('@/views/ProjectList.vue'), meta: { title: '项目管理' } },
        { path: 'budget-plans', name: 'BudgetPlans', component: () => import('@/views/BudgetPlanList.vue'), meta: { title: '预算编制' } },
        { path: 'budget-executions', name: 'BudgetExecutions', component: () => import('@/views/BudgetExecutionList.vue'), meta: { title: '预算执行' } },
        { path: 'reports', name: 'Reports', component: () => import('@/views/Reports.vue'), meta: { title: '报表分析' } },
        { path: 'dashboard', name: 'Dashboard', component: () => import('@/views/Dashboard.vue'), meta: { title: '可视化大屏' } },
      ],
    },
  ],
})

router.beforeEach(async (to, _from, next) => {
  if (to.meta.public) {
    next()
    return
  }
  const token = localStorage.getItem('token')
  if (!token) {
    next({ path: '/login' })
    return
  }
  next()
})

export default router
