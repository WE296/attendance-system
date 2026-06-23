<template>
  <div class="page">
    <h2>📊 团队考勤 — 月度视图</h2>
    <div class="picker">
      <el-button text @click="prevMonth"><el-icon><ArrowLeft /></el-icon></el-button>
      <span>{{ year }}年 {{ month }}月</span>
      <el-button text @click="nextMonth"><el-icon><ArrowRight /></el-icon></el-button>
    </div>
    <el-card shadow="hover" v-loading="loading">
      <el-table :data="list" stripe>
        <el-table-column prop="realName" label="姓名" width="120" />
        <el-table-column prop="totalDays" label="总天数" width="80" />
        <el-table-column prop="presentDays" label="出勤" width="80" />
        <el-table-column prop="lateCount" label="迟到" width="80" />
        <el-table-column prop="earlyCount" label="早退" width="80" />
        <el-table-column prop="leaveDays" label="请假" width="80" />
        <el-table-column prop="tripDays" label="出差" width="80" />
        <el-table-column prop="absentDays" label="缺勤" width="80" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getTeamMonthly } from '@/api/index'
import { ArrowLeft, ArrowRight } from '@element-plus/icons-vue'

const year = ref(new Date().getFullYear())
const month = ref(new Date().getMonth() + 1)
const list = ref([])
const loading = ref(false)

const prevMonth = () => { if (month.value === 1) { year.value--; month.value = 12 } else month.value--; load() }
const nextMonth = () => { if (month.value === 12) { year.value++; month.value = 1 } else month.value++; load() }

const load = async () => {
  loading.value = true
  try { list.value = await getTeamMonthly({ year: year.value, month: month.value }) } catch { /* ignore */ }
  finally { loading.value = false }
}

onMounted(load)
</script>
<style scoped>
.page h2 { margin-bottom: 16px; }
.picker { display: flex; align-items: center; gap: 12px; margin-bottom: 12px; font-size: 16px; font-weight: bold; }
</style>
