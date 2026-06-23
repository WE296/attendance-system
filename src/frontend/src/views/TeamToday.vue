<template>
  <div class="page">
    <h2>👥 团队考勤 — 今日视图</h2>
    <el-card shadow="hover" v-loading="loading">
      <el-table :data="list" stripe>
        <el-table-column prop="realName" label="姓名" width="120" />
        <el-table-column label="今日状态" width="120">
          <template #default="{ row }"><el-tag :type="statusTag(row.status)">{{ row.status || '无记录' }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="checkInTime" label="上班打卡" width="120" />
        <el-table-column prop="checkOutTime" label="下班打卡" width="120" />
      </el-table>
      <div v-if="list.length === 0" class="empty">暂无下属或今日无数据</div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getTeamToday } from '@/api/index'

const list = ref([])
const loading = ref(false)

const statusTag = (s) => {
  const m = { present: 'success', late: 'warning', early: 'danger', late_early: 'danger', leave: 'primary', business_trip: '', absent: 'info' }
  return m[s] || 'info'
}

onMounted(async () => {
  loading.value = true
  try { list.value = await getTeamToday() } catch { /* ignore */ }
  finally { loading.value = false }
})
</script>
<style scoped>
.page h2 { margin-bottom: 16px; }
.empty { text-align: center; padding: 40px; color: #909399; }
</style>
