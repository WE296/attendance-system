<template>
  <div class="page">
    <h2>📜 审批记录</h2>
    <el-card shadow="hover" v-loading="loading">
      <el-table :data="list" stripe>
        <el-table-column prop="requestType" label="类型" width="100">
          <template #default="{ row }"><el-tag :type="row.requestType === 'leave' ? 'primary' : 'success'">{{ row.requestType === 'leave' ? '请假' : '出差' }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="requestId" label="申请ID" width="80" />
        <el-table-column prop="action" label="操作" width="100">
          <template #default="{ row }"><el-tag :type="row.action === 'approved' ? 'success' : 'danger'">{{ row.action === 'approved' ? '✅ 通过' : '❌ 驳回' }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="comment" label="意见" show-overflow-tooltip />
        <el-table-column prop="createdAt" label="审批时间" width="170" />
      </el-table>
      <div v-if="list.length === 0 && !loading" class="empty">暂无审批记录</div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getApprovalHistory } from '@/api/index'

const list = ref([])
const loading = ref(false)

onMounted(async () => {
  loading.value = true
  try { list.value = await getApprovalHistory() } catch { /* ignore */ }
  finally { loading.value = false }
})
</script>

<style scoped>
.page { max-width: 900px; }
.page h2 { margin-bottom: 16px; }
.empty { text-align: center; padding: 40px; color: #909399; }
</style>
