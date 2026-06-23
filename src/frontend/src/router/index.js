import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  // ---- 登录 ----
  { path: '/login', name: 'Login', component: () => import('@/views/Login.vue'), meta: { title: '登录' } },

  // ---- 主布局 ----
  {
    path: '/',
    component: () => import('@/views/MainLayout.vue'),
    children: [
      // 仪表盘
      { path: '', redirect: '/dashboard' },
      { path: 'dashboard', name: 'Dashboard', component: () => import('@/views/Dashboard.vue'), meta: { title: '仪表盘' } },

      // 请假
      { path: 'leaves', name: 'LeaveList', component: () => import('@/views/leave/LeaveList.vue'), meta: { title: '我的申请' } },
      { path: 'leaves/new', name: 'LeaveForm', component: () => import('@/views/leave/LeaveForm.vue'), meta: { title: '请假申请' } },
      { path: 'leaves/:id', name: 'LeaveDetail', component: () => import('@/views/leave/LeaveDetail.vue'), meta: { title: '申请详情' } },

      // 出差
      { path: 'trips/new', name: 'TripForm', component: () => import('@/views/TripForm.vue'), meta: { title: '出差申请' } },

      // 考勤
      { path: 'attendance', name: 'AttendanceCalendar', component: () => import('@/views/AttendanceCalendar.vue'), meta: { title: '我的考勤' } },
      { path: 'profile', name: 'Profile', component: () => import('@/views/Profile.vue'), meta: { title: '个人信息' } },
      { path: 'password', name: 'PasswordChange', component: () => import('@/views/PasswordChange.vue'), meta: { title: '修改密码' } },
      { path: 'remedy', name: 'RemedyForm', component: () => import('@/views/RemedyForm.vue'), meta: { title: '补卡申请' } },

      // 审批
      { path: 'approvals', name: 'ApprovalList', component: () => import('@/views/approval/ApprovalList.vue'), meta: { title: '待审批', roles: ['manager', 'admin'] } },
      { path: 'approvals/history', name: 'ApprovalHistory', component: () => import('@/views/approval/ApprovalHistory.vue'), meta: { title: '审批记录', roles: ['manager', 'admin'] } },

      // 团队考勤
      { path: 'team/today', name: 'TeamToday', component: () => import('@/views/TeamToday.vue'), meta: { title: '团队今日', roles: ['manager', 'admin'] } },
      { path: 'team/monthly', name: 'TeamMonthly', component: () => import('@/views/TeamMonthly.vue'), meta: { title: '团队月度', roles: ['manager', 'admin'] } },

      // 系统管理
      { path: 'admin/users', name: 'AdminUsers', component: () => import('@/views/admin/UserManage.vue'), meta: { title: '用户管理', roles: ['admin', 'hr'] } },
      { path: 'admin/leave-types', name: 'AdminLeaveTypes', component: () => import('@/views/admin/LeaveTypeManage.vue'), meta: { title: '请假类型', roles: ['admin'] } },
      { path: 'admin/holidays', name: 'AdminHolidays', component: () => import('@/views/admin/HolidayManage.vue'), meta: { title: '节假日配置', roles: ['admin'] } },
      { path: 'admin/departments', name: 'AdminDepartments', component: () => import('@/views/admin/DepartmentManage.vue'), meta: { title: '部门管理', roles: ['admin'] } },
      { path: 'admin/reports', name: 'AdminReports', component: () => import('@/views/admin/ReportView.vue'), meta: { title: '公司报表', roles: ['admin', 'hr'] } },
      { path: 'admin/anomalies', name: 'AdminAnomalies', component: () => import('@/views/admin/AnomalyManage.vue'), meta: { title: '考勤异常', roles: ['admin', 'hr'] } },
      { path: 'admin/audit-logs', name: 'AdminAuditLogs', component: () => import('@/views/admin/AuditLogView.vue'), meta: { title: '审计日志', roles: ['admin'] } }
    ]
  },

  // 403
  { path: '/403', component: { template: '<div style="text-align:center;padding:100px"><h1>403</h1><p>无权访问</p></div>' }, meta: { title: '403' } },
  // 404
  { path: '/:pathMatch(.*)*', component: { template: '<div style="text-align:center;padding:100px"><h1>404</h1><p>页面不存在</p></div>' }, meta: { title: '404' } }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach((to, _from, next) => {
  const token = localStorage.getItem('token')
  if (!token && to.path !== '/login') {
    next('/login')
    return
  }
  if (to.path === '/login' && token) {
    next('/dashboard')
    return
  }
  if (to.meta.roles) {
    const userRole = localStorage.getItem('role') || 'employee'
    if (!to.meta.roles.includes(userRole)) {
      next('/403')
      return
    }
  }
  document.title = to.meta.title ? `${to.meta.title} — 考勤请假系统` : '企业员工考勤与请假系统'
  next()
})

export default router
