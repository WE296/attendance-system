import request from '@/utils/request'

// ========== 认证 ==========
export const login = (data) => request({ url: '/auth/login', method: 'post', data })
export const logout = () => request({ url: '/auth/logout', method: 'post' })
export const getCurrentUser = () => request({ url: '/auth/me', method: 'get' })

// ========== 请假 ==========
export const submitLeave = (data) => request({ url: '/leaves', method: 'post', data })
export const getLeaveList = (params) => request({ url: '/leaves', method: 'get', params })
export const getLeaveDetail = (id) => request({ url: `/leaves/${id}`, method: 'get' })
export const withdrawLeave = (id) => request({ url: `/leaves/${id}/withdraw`, method: 'put' })
export const getPendingLeaves = (params) => request({ url: '/leaves/pending', method: 'get', params })
export const getLeaveBalance = (params) => request({ url: '/leaves/balance', method: 'get', params })

// ========== 出差 ==========
export const submitTrip = (data) => request({ url: '/trips', method: 'post', data })
export const getTripList = (params) => request({ url: '/trips', method: 'get', params })
export const getTripDetail = (id) => request({ url: `/trips/${id}`, method: 'get' })
export const withdrawTrip = (id) => request({ url: `/trips/${id}/withdraw`, method: 'put' })
export const getPendingTrips = (params) => request({ url: '/trips/pending', method: 'get', params })

// ========== 审批 ==========
export const approveRequest = (data) => request({ url: '/approvals', method: 'post', data })
export const batchApprove = (data) => request({ url: '/approvals/batch', method: 'post', data })
export const getApprovalLogs = (params) => request({ url: '/approvals/logs', method: 'get', params })
export const getApprovalHistory = () => request({ url: '/approvals/history', method: 'get' })

// ========== 考勤 ==========
export const clockInOut = (params) => request({ url: '/attendances/clock', method: 'post', params })
export const getTodayStatus = () => request({ url: '/attendances/today', method: 'get' })
export const getAttendanceCalendar = (params) => request({ url: '/attendances/calendar', method: 'get', params })
export const getAttendanceSummary = (params) => request({ url: '/attendances/summary', method: 'get', params })
export const getTeamToday = () => request({ url: '/attendances/team/today', method: 'get' })
export const getTeamMonthly = (params) => request({ url: '/attendances/team/monthly', method: 'get', params })

// ========== 通知 ==========
export const getNotifications = (params) => request({ url: '/notifications', method: 'get', params })
export const getUnreadCount = () => request({ url: '/notifications/unread-count', method: 'get' })
export const markRead = (id) => request({ url: `/notifications/${id}/read`, method: 'put' })
export const markAllRead = () => request({ url: '/notifications/read-all', method: 'put' })

// ========== 用户管理 ==========
export const getUserList = (params) => request({ url: '/admin/users', method: 'get', params })
export const getUserDetail = (id) => request({ url: `/admin/users/${id}`, method: 'get' })
export const createUser = (data) => request({ url: '/admin/users', method: 'post', data })
export const updateUser = (id, data) => request({ url: `/admin/users/${id}`, method: 'put', data })
export const deleteUser = (id) => request({ url: `/admin/users/${id}`, method: 'delete' })
export const changePassword = (params) => request({ url: '/admin/users/password', method: 'put', params })

// ========== 系统管理 ==========
export const getConfigs = () => request({ url: '/admin/configs', method: 'get' })
export const updateConfig = (key, value) => request({ url: `/admin/configs/${key}?value=${value}`, method: 'put' })
export const getLeaveTypes = () => request({ url: '/admin/leave-types', method: 'get' })
export const createLeaveType = (data) => request({ url: '/admin/leave-types', method: 'post', data })
export const updateLeaveType = (id, data) => request({ url: `/admin/leave-types/${id}`, method: 'put', data })
export const getHolidays = (params) => request({ url: '/admin/holidays', method: 'get', params })
export const createHoliday = (data) => request({ url: '/admin/holidays', method: 'post', data })
export const deleteHoliday = (id) => request({ url: `/admin/holidays/${id}`, method: 'delete' })
export const getDepartments = () => request({ url: '/admin/departments', method: 'get' })
export const createDepartment = (data) => request({ url: '/admin/departments', method: 'post', data })
export const getRoles = () => request({ url: '/admin/roles', method: 'get' })
export const getAnomalies = (params) => request({ url: '/admin/anomalies', method: 'get', params })
export const handleAnomaly = (id, params) => request({ url: `/admin/anomalies/${id}/handle`, method: 'put', params })
export const getAuditLogs = (params) => request({ url: '/admin/audit-logs', method: 'get', params })
export const getReports = (params) => request({ url: '/admin/reports', method: 'get', params })

// ========== 补卡 ==========
export const submitRemedy = (data) => request({ url: '/remedies', method: 'post', data })
export const getMyRemedies = () => request({ url: '/remedies', method: 'get' })
export const getPendingRemedies = () => request({ url: '/remedies/pending', method: 'get' })
export const approveRemedy = (id, action) => request({ url: `/remedies/${id}/approve?action=${action}`, method: 'put' })

// ========== 周报 & WiFi ==========
export const getWeeklySummary = () => request({ url: '/attendances/weekly', method: 'get' })
export const getWifiStatus = () => request({ url: '/attendances/wifi-status', method: 'get' })
