<template>
  <div class="attendance-page">
    <h2>📅 我的考勤</h2>
    <el-card shadow="hover">
      <div class="month-picker">
        <el-button text @click="prevMonth"><el-icon><ArrowLeft /></el-icon></el-button>
        <span class="month-label">{{ year }}年 {{ month }}月</span>
        <el-button text @click="nextMonth"><el-icon><ArrowRight /></el-icon></el-button>
      </div>

      <div class="calendar-grid">
        <div class="day-header" v-for="d in dayHeaders" :key="d">{{ d }}</div>
        <div v-for="(day, idx) in calendarDays" :key="idx" class="day-cell" :class="dayClass(day)" @click="showDayDetail(day)">
          <span class="day-num">{{ day.day }}</span>
          <span v-if="day.status" class="day-badge">{{ statusShort(day.status) }}</span>
        </div>
      </div>

      <div class="legend">
        <span v-for="item in legend" :key="item.label" class="legend-item">
          <span class="legend-dot" :style="{background:item.color}"></span> {{ item.label }}
        </span>
      </div>

      <!-- 月度汇总 -->
      <el-divider />
      <h4>📊 {{ year }}年{{ month }}月 汇总</h4>
      <el-row :gutter="16" v-if="summary">
        <el-col :span="4" v-for="s in summaryCards" :key="s.label">
          <div class="summary-card"><div class="s-val">{{ s.value }}</div><div class="s-label">{{ s.label }}</div></div>
        </el-col>
      </el-row>
    </el-card>

    <!-- 单日详情弹窗 -->
    <el-dialog v-model="dayVisible" title="考勤详情" width="400px">
      <template v-if="selectedDay">
        <p><b>日期：</b>{{ selectedDay.fullDate }}</p>
        <p><b>状态：</b><el-tag :type="statusTag(selectedDay.status)">{{ selectedDay.status || '无记录' }}</el-tag></p>
        <p><b>上班打卡：</b>{{ selectedDay.checkInTime || '—' }}</p>
        <p><b>下班打卡：</b>{{ selectedDay.checkOutTime || '—' }}</p>
        <p><b>工时：</b>{{ selectedDay.workHours ? selectedDay.workHours + 'h' : '—' }}</p>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { getAttendanceCalendar, getAttendanceSummary } from '@/api/index'
import { ArrowLeft, ArrowRight } from '@element-plus/icons-vue'

const year = ref(new Date().getFullYear())
const month = ref(new Date().getMonth() + 1)
const records = ref([])
const summary = ref(null)
const dayVisible = ref(false)
const selectedDay = ref(null)

const dayHeaders = ['一', '二', '三', '四', '五', '六', '日']

const legend = [
  { label: '出勤', color: '#67c23a' },
  { label: '迟到', color: '#e6a23c' },
  { label: '早退', color: '#f56c6c' },
  { label: '请假', color: '#409eff' },
  { label: '出差', color: '#9b59b6' },
  { label: '缺勤', color: '#909399' },
  { label: '节假日', color: '#c0c4cc' }
]

const calendarDays = computed(() => {
  const daysInMonth = new Date(year.value, month.value, 0).getDate()
  const firstDow = new Date(year.value, month.value - 1, 1).getDay() || 7
  const days = []
  // 前置空白
  for (let i = 1; i < firstDow; i++) days.push({ day: '', status: null })
  // 日期格
  for (let d = 1; d <= daysInMonth; d++) {
    const dateStr = `${year.value}-${String(month.value).padStart(2, '0')}-${String(d).padStart(2, '0')}`
    const rec = records.value.find(r => r.attendanceDate === dateStr)
    days.push({
      day: d,
      fullDate: dateStr,
      status: rec?.status || null,
      checkInTime: rec?.checkInTime || null,
      checkOutTime: rec?.checkOutTime || null,
      workHours: rec?.workHours || null
    })
  }
  return days
})

const summaryCards = computed(() => {
  if (!summary.value) return []
  return [
    { label: '总天数', value: summary.value.totalDays },
    { label: '出勤', value: summary.value.presentDays },
    { label: '迟到', value: summary.value.lateCount },
    { label: '早退', value: summary.value.earlyCount },
    { label: '请假', value: summary.value.leaveDays },
    { label: '出差', value: summary.value.tripDays },
    { label: '缺勤', value: summary.value.absentDays }
  ]
})

const dayClass = (day) => {
  if (!day.status) return ''
  return 'status-' + day.status
}

const statusShort = (s) => {
  const m = { present: '✓', late: '迟', early: '早', late_early: '迟早', leave: '假', business_trip: '差', absent: '缺', holiday: '休' }
  return m[s] || ''
}

const statusTag = (s) => {
  const m = { present: 'success', late: 'warning', early: 'danger', late_early: 'danger', leave: 'primary', business_trip: '', absent: 'info', holiday: 'info' }
  return m[s] || 'info'
}

const prevMonth = () => { if (month.value === 1) { year.value--; month.value = 12 } else { month.value-- }; load() }
const nextMonth = () => { if (month.value === 12) { year.value++; month.value = 1 } else { month.value++ }; load() }

const showDayDetail = (day) => {
  if (!day.fullDate) return
  selectedDay.value = day
  dayVisible.value = true
}

const load = async () => {
  try {
    const [cal, sum] = await Promise.all([
      getAttendanceCalendar({ year: year.value, month: month.value }),
      getAttendanceSummary({ year: year.value, month: month.value })
    ])
    records.value = Array.isArray(cal) ? cal : []
    summary.value = sum
  } catch { /* ignore */ }
}

onMounted(load)
</script>

<style scoped>
.attendance-page h2 { margin-bottom: 16px; }
.month-picker { display: flex; align-items: center; justify-content: center; gap: 16px; margin-bottom: 16px; }
.month-label { font-size: 18px; font-weight: bold; }
.calendar-grid { display: grid; grid-template-columns: repeat(7, 1fr); gap: 2px; }
.day-header { text-align: center; font-weight: 600; padding: 8px; color: #606266; background: #f5f7fa; }
.day-cell { text-align: center; padding: 10px 4px; min-height: 56px; border-radius: 4px; cursor: pointer; transition: background 0.2s; display: flex; flex-direction: column; align-items: center; }
.day-cell:hover { background: #ecf5ff; }
.day-num { font-size: 14px; color: #303133; }
.day-badge { font-size: 11px; margin-top: 2px; }
.status-present { background: #e1f3d8; }
.status-late, .status-late_early { background: #fdf6ec; }
.status-early { background: #fef0f0; }
.status-leave { background: #d9ecff; }
.status-business_trip { background: #f3e8ff; }
.status-absent { background: #f0f0f0; }
.status-holiday { background: #f5f5f5; }
.legend { display: flex; gap: 16px; margin-top: 12px; flex-wrap: wrap; }
.legend-dot { display: inline-block; width: 12px; height: 12px; border-radius: 50%; margin-right: 4px; }
.legend-item { font-size: 13px; color: #606266; }
.summary-card { text-align: center; padding: 12px; background: #f5f7fa; border-radius: 8px; }
.s-val { font-size: 22px; font-weight: bold; color: #303133; }
.s-label { font-size: 12px; color: #909399; margin-top: 2px; }
</style>
