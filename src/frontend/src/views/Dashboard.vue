<template>
  <div class="dashboard">
    <h2>👋 欢迎回来，{{ realName }}</h2>

    <!-- 打卡区域 -->
    <el-card shadow="hover" class="clock-card" style="margin-bottom:20px">
      <div class="clock-area">
        <div class="clock-info">
          <div class="clock-status">
            <el-tag :type="clockStatus === '已打卡' ? 'success' : 'warning'" size="large">{{ clockStatus }}</el-tag>
          </div>
          <div class="clock-times" v-if="todayRecord.clockedIn">
            <p>上班打卡：{{ todayRecord.checkInTime || '—' }}
              <span v-if="todayRecord.locationAddress" style="color:#67c23a;font-size:12px">📍 {{ todayRecord.locationAddress }}</span>
            </p>
            <p>下班打卡：{{ todayRecord.checkOutTime || '—' }}</p>
          </div>
        </div>
        <div class="clock-action">
          <el-button type="primary" size="large" :disabled="todayRecord.clockedOut" :loading="clocking" @click="doClock" round>
            {{ todayRecord.clockedOut ? '今日完成' : todayRecord.clockedIn ? '下班打卡' : '上班打卡' }}
          </el-button>
        </div>
      </div>
      <div v-if="wifiStatus.isCompanyWifi" style="margin-top:10px;font-size:13px;color:#67c23a">
        📶 {{ wifiStatus.ssid }} — {{ wifiStatus.message }}
      </div>
    </el-card>

    <el-card v-if="weeklySummary" shadow="hover" style="margin-bottom:20px">
      <template #header><span>📆 本周考勤 （{{ weeklySummary.weekStart }} ~ {{ weeklySummary.weekEnd }}）</span></template>
      <div style="display:flex;gap:32px;font-size:14px">
        <span>✅ 出勤 <b style="color:#67c23a;font-size:20px">{{ weeklySummary.presentDays }}</b> 天</span>
        <span>⏰ 迟到 <b style="color:#e6a23c;font-size:20px">{{ weeklySummary.lateCount }}</b> 次</span>
        <span>⏱ 早退 <b style="color:#f56c6c;font-size:20px">{{ weeklySummary.earlyCount }}</b> 次</span>
      </div>
    </el-card>

    <el-row :gutter="20" class="stats-row">
      <el-col :xs="24" :sm="12" :md="6" v-for="card in cards" :key="card.title">
        <el-card shadow="hover" class="stat-card" :body-style="{ padding: '20px' }" :class="{ clickable: card.link }" @click="handleCardClick(card)">
          <div class="stat-icon">{{ card.icon }}</div>
          <div class="stat-value">{{ card.value }}</div>
          <div class="stat-title">{{ card.title }}</div>
        </el-card>
      </el-col>
    </el-row>
    <el-row :gutter="20" style="margin-top:20px">
      <el-col :span="12">
        <el-card shadow="hover" header="📊 快捷操作">
          <el-row :gutter="12">
            <el-col :span="8" v-for="act in quickActions" :key="act.label">
              <el-button :type="act.type" class="quick-btn" @click="$router.push(act.path)">{{ act.icon }} {{ act.label }}</el-button>
            </el-col>
          </el-row>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="hover" header="📋 请假额度概览">
          <div v-if="balanceList.length === 0" class="empty">暂无额度数据</div>
          <div v-for="item in balanceList" :key="item.leaveTypeId" class="balance-row">
            <div class="balance-head">
              <span class="balance-name">{{ item.leaveTypeName }}</span>
              <span class="balance-remain">剩余 <b>{{ remainingDays(item) }}</b> 天</span>
            </div>
            <el-progress :percentage="balancePercent(item)" :color="progressColor(item)" :stroke-width="16" :format="() => formatBalance(item)" />
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 可视化图表 -->
    <el-row :gutter="20" style="margin-top:20px">
      <el-col :span="12">
        <el-card shadow="hover" header="📈 本周出勤概览" v-if="weeklySummary">
          <div style="padding:8px">
            <div style="display:flex;align-items:center;gap:8px;margin-bottom:10px">
              <span style="font-size:13px;color:#606266;width:50px">出勤</span>
              <el-progress :percentage="weekRate" :color="'#67c23a'" :stroke-width="18" style="flex:1" />
              <span style="font-size:13px;color:#303133;width:40px">{{ weeklySummary.presentDays }}天</span>
            </div>
            <div style="display:flex;align-items:center;gap:8px;margin-bottom:10px">
              <span style="font-size:13px;color:#606266;width:50px">迟到</span>
              <el-progress :percentage="(weeklySummary.lateCount||0)*20" :color="'#e6a23c'" :stroke-width="18" style="flex:1" />
              <span style="font-size:13px;color:#303133;width:40px">{{ weeklySummary.lateCount }}次</span>
            </div>
            <div style="display:flex;align-items:center;gap:8px">
              <span style="font-size:13px;color:#606266;width:50px">早退</span>
              <el-progress :percentage="(weeklySummary.earlyCount||0)*20" :color="'#f56c6c'" :stroke-width="18" style="flex:1" />
              <span style="font-size:13px;color:#303133;width:40px">{{ weeklySummary.earlyCount }}次</span>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="hover" header="🥧 请假额度占比" v-if="balanceList.length">
          <div v-for="item in balanceList" :key="item.leaveTypeId" style="margin-bottom:10px">
            <div style="display:flex;justify-content:space-between;font-size:13px;color:#606266;margin-bottom:3px">
              <span>{{ item.leaveTypeName }}</span>
              <span>{{ (item.totalDays - item.usedDays).toFixed(1) }} / {{ item.totalDays }}天</span>
            </div>
            <el-progress :percentage="balancePercent(item)" :color="progressColor(item)" :stroke-width="16" />
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getLeaveBalance, getUnreadCount, getLeaveList, clockInOut, getTodayStatus, getAttendanceSummary, getWeeklySummary, getWifiStatus } from '@/api/index'
import { ElMessage } from 'element-plus'

const router = useRouter()
const realName = localStorage.getItem('realName') || '用户'
const role = localStorage.getItem('role') || 'employee'

const balanceList = ref([])
const unreadCount = ref(0)
const pendingCount = ref(0)
const clocking = ref(false)
const attendanceRate = ref('—')
const todayRecord = ref({ clockedIn: false, clockedOut: false, checkInTime: null, checkOutTime: null, status: 'not_clocked' })
const weeklySummary = ref(null)
const wifiStatus = ref({ isCompanyWifi: true, ssid: '—', message: '' })

const clockStatus = computed(() => {
  if (todayRecord.value.clockedOut) return '已完成'
  if (todayRecord.value.clockedIn) return '已打卡(上班)'
  return '未打卡'
})
const weekRate = computed(() => {
  if (!weeklySummary.value) return 0
  const days = (new Date(weeklySummary.value.weekEnd) - new Date(weeklySummary.value.weekStart)) / 86400000 + 1
  return Math.round((weeklySummary.value.presentDays || 0) / Math.max(days, 1) * 100)
})

const cards = computed(() => [
  { icon: '📅', value: pendingCount.value, title: '待审批申请', link: '/approvals' },
  { icon: '🔔', value: unreadCount.value, title: '未读通知', link: null },
  { icon: '⏰', value: clockStatus.value, title: '今日打卡', link: null },
  { icon: '📊', value: attendanceRate.value, title: '本月出勤率', link: null }
])

const quickActions = [
  { icon: '📝', label: '请假申请', path: '/leaves/new', type: 'primary' },
  { icon: '✈️', label: '出差申请', path: '/trips/new', type: 'success' },
  { icon: '📋', label: '我的申请', path: '/leaves', type: 'info' }
]

const doClock = async () => {
  clocking.value = true
  try {
    // 获取定位
    let lat = null, lng = null, address = ''
    try {
      const pos = await new Promise((resolve, reject) => {
        navigator.geolocation.getCurrentPosition(resolve, reject, { timeout: 5000, enableHighAccuracy: true })
      })
      lat = pos.coords.latitude
      lng = pos.coords.longitude
      address = `(${lat.toFixed(4)}, ${lng.toFixed(4)})`
    } catch { address = '(定位未授权)' }

    const res = await clockInOut({ lat, lng, address })
    const locText = address !== '(定位未授权)' ? ` 📍${address}` : ''
    ElMessage.success(`${res.type}成功 (${res.time})${locText}`)
    await loadTodayStatus()
  } catch { /* handled */ }
  finally { clocking.value = false }
}

const handleCardClick = (card) => {
  if (card.link) router.push(card.link)
  else if (card.title === '未读通知') window.dispatchEvent(new CustomEvent('open-notifications'))
}

const loadTodayStatus = async () => {
  try {
    todayRecord.value = await getTodayStatus()
  } catch { /* ignore */ }
}

const remainingDays = (item) => {
  const r = (item.totalDays || 0) - (item.usedDays || 0)
  return Math.max(0, r)
}
const balancePercent = (item) => {
  if (item.totalDays === 0) return 0
  return Math.round((item.usedDays / item.totalDays) * 100)
}
const progressColor = (item) => {
  const pct = balancePercent(item)
  if (pct >= 90) return '#f56c6c'
  if (pct >= 60) return '#e6a23c'
  return '#67c23a'
}
const formatBalance = (item) => `剩余 ${remainingDays(item)} 天`

onMounted(async () => {
  const now = new Date()
  try {
    const [bal, unread, summary] = await Promise.all([
      getLeaveBalance({ year: now.getFullYear() }),
      getUnreadCount(),
      loadTodayStatus(),
      getAttendanceSummary({ year: now.getFullYear(), month: now.getMonth() + 1 }).catch(() => null)
    ])
    balanceList.value = bal?.balances || []
    unreadCount.value = unread
    attendanceRate.value = summary?.rate || '—'
    weeklySummary.value = await getWeeklySummary().catch(() => null)
    wifiStatus.value = await getWifiStatus().catch(() => ({ isCompanyWifi: true, ssid: '—', message: '' }))

    if (role === 'manager' || role === 'admin') {
      const pending = await getLeaveList({ page: 1, size: 1 })
      pendingCount.value = pending.total || 0
    }
  } catch { /* ignore */ }
})
</script>

<style scoped>
.dashboard { padding: 0; }
.dashboard h2 { margin-bottom: 20px; }
.stat-card { text-align: center; }
.stat-card.clickable { cursor: pointer; }
.stat-card.clickable:hover { transform: translateY(-2px); transition: transform 0.2s; }
.stat-icon { font-size: 32px; }
.stat-value { font-size: 28px; font-weight: bold; color: #303133; margin: 8px 0; }
.stat-title { font-size: 14px; color: #909399; }
.quick-btn { width: 100%; margin-bottom: 8px; height: 48px; font-size: 14px; }
.balance-row { margin-bottom: 14px; }
.balance-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 4px; }
.balance-name { font-size: 14px; color: #303133; font-weight: 500; }
.balance-remain { font-size: 12px; color: #909399; }
.balance-remain b { color: var(--el-color-primary, #409eff); font-size: 15px; }
.empty { text-align: center; color: #909399; padding: 20px; }
.clock-card { max-width: 600px; }
.clock-area { display: flex; align-items: center; justify-content: space-between; gap: 24px; }
.clock-info { flex: 1; }
.clock-times { margin-top: 8px; font-size: 13px; color: #606266; }
.clock-times p { margin: 2px 0; }
@media (max-width: 768px) {
  .dashboard { padding: 8px; }
  .clock-area { flex-direction: column; align-items: stretch; }
  .stats-row .el-col { margin-bottom: 8px; }
}
</style>
