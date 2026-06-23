<template>
  <div class="detail-page" v-loading="loading">
    <el-page-header @back="$router.back()" content="申请详情" style="margin-bottom:20px" />

    <el-card shadow="hover" v-if="detail">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="申请单号">{{ detail.requestNo }}</el-descriptions-item>
        <el-descriptions-item label="申请类型">
          <el-tag :type="detail.leaveTypeId ? 'primary' : 'success'">{{ detail.leaveTypeId ? '请假' : '出差' }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="开始日期">{{ detail.startDate }}</el-descriptions-item>
        <el-descriptions-item label="结束日期">{{ detail.endDate }}</el-descriptions-item>
        <el-descriptions-item label="天数">{{ detail.totalDays }} 天</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="statusType(detail.status)">{{ statusLabel(detail.status) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="事由" :span="2">{{ detail.reason }}</el-descriptions-item>
        <el-descriptions-item label="提交时间">{{ detail.submittedAt }}</el-descriptions-item>
        <el-descriptions-item label="撤回时间">{{ detail.withdrawnAt || '—' }}</el-descriptions-item>
      </el-descriptions>

      <div v-if="detail.status === 'pending'" style="margin-top:16px">
        <el-button type="warning" @click="handleWithdraw">撤回申请</el-button>
      </div>
    </el-card>

    <el-card shadow="hover" style="margin-top:20px" header="📜 审批记录" v-if="approvalLogs.length > 0">
      <el-timeline>
        <el-timeline-item v-for="log in approvalLogs" :key="log.id" :timestamp="log.createdAt" placement="top"
          :type="log.action === 'approved' ? 'success' : 'danger'">
          <p>{{ log.action === 'approved' ? '✅ 审批通过' : '❌ 驳回' }}</p>
          <p v-if="log.comment" style="color:#909399">{{ log.comment }}</p>
        </el-timeline-item>
      </el-timeline>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getLeaveDetail, withdrawLeave, getApprovalLogs } from '@/api/index'

const route = useRoute()
const router = useRouter()
const detail = ref(null)
const approvalLogs = ref([])
const loading = ref(false)

const statusType = (s) => ({ pending: 'warning', approved: 'success', rejected: 'danger', withdrawn: 'info' }[s])
const statusLabel = (s) => ({ pending: '待审批', approved: '已通过', rejected: '已驳回', withdrawn: '已撤回' }[s])

const handleWithdraw = async () => {
  try {
    await ElMessageBox.confirm('确定撤回此申请？', '确认', { type: 'warning' })
    await withdrawLeave(detail.value.id)
    ElMessage.success('已撤回')
    detail.value.status = 'withdrawn'
  } catch { /* ignore */ }
}

onMounted(async () => {
  loading.value = true
  try {
    const id = route.params.id
    detail.value = await getLeaveDetail(id)
    const logs = await getApprovalLogs({ requestType: 'leave', requestId: id })
    approvalLogs.value = Array.isArray(logs) ? logs : []
  } catch { /* ignore */ }
  finally { loading.value = false }
})
</script>

<style scoped>
.detail-page { max-width: 900px; }
</style>
