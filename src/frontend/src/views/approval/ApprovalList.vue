<template>
  <div class="approval-page">
    <h2>✅ 待审批列表</h2>
    <el-card shadow="hover">
      <div style="margin-bottom:12px">
        <el-button type="success" :disabled="selected.length === 0" @click="batchHandle">批量通过 ({{ selected.length }})</el-button>
      </div>

      <el-table :data="list" stripe v-loading="loading" @selection-change="onSelect" ref="tableRef">
        <el-table-column type="selection" width="50" />
        <el-table-column prop="_userName" label="申请人" width="80" />
        <el-table-column prop="requestNo" label="单号" width="180" />
        <el-table-column label="类型" width="80">
          <template #default="{ row }"><el-tag :type="row._type === 'leave' ? 'primary' : 'success'">{{ row._type === 'leave' ? '请假' : '出差' }}</el-tag></template>
        </el-table-column>
        <el-table-column label="日期" width="200">
          <template #default="{ row }">{{ row.startDate }} ~ {{ row.endDate }}（{{ row.totalDays }}天）</template>
        </el-table-column>
        <el-table-column prop="reason" label="事由" show-overflow-tooltip />
        <el-table-column prop="submittedAt" label="提交时间" width="170" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button type="success" size="small" @click="handleApprove(row, 'approved')">通过</el-button>
            <el-button type="danger" size="small" @click="handleReject(row)">驳回</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination v-if="total > 0" style="margin-top:16px;justify-content:flex-end"
        layout="total, prev, pager, next" :total="total" :page-size="10" v-model:current-page="page" @current-change="load" />
    </el-card>

    <!-- 驳回弹窗 -->
    <el-dialog v-model="rejectVisible" title="驳回申请" width="450px">
      <el-input v-model="rejectComment" type="textarea" :rows="3" placeholder="请填写驳回原因（必填）" />
      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="danger" @click="confirmReject" :disabled="!rejectComment.trim()">确认驳回</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getPendingLeaves, getPendingTrips, approveRequest, batchApprove, getUserList } from '@/api/index'

const userMap = ref({})
const list = ref([])
const loading = ref(false)
const page = ref(1)
const total = ref(0)
const selected = ref([])
const rejectVisible = ref(false)
const rejectComment = ref('')
const currentReject = ref(null)

const load = async () => {
  loading.value = true
  try {
    // 构建用户名映射
    if (!Object.keys(userMap.value).length) {
      const users = await getUserList({ page: 1, size: 200 }).catch(() => ({ records: [] }))
      users.records.forEach(u => { userMap.value[u.id] = u.realName })
    }
    const [leaveRes, tripRes] = await Promise.allSettled([
      getPendingLeaves({ page: 1, size: 50 }),
      getPendingTrips({ page: 1, size: 50 })
    ])
    const leaves = leaveRes?.value?.records || []
    const trips = tripRes?.value?.records || []
    // 合并请假和出差，按提交时间排序，标记类型
    const merged = [
      ...leaves.map(r => ({ ...r, _type: 'leave', _userName: userMap.value[r.userId] || `用户${r.userId}` })),
      ...trips.map(r => ({ ...r, _type: 'trip', _userName: userMap.value[r.userId] || `用户${r.userId}` }))
    ].sort((a, b) => new Date(a.submittedAt || 0) - new Date(b.submittedAt || 0))
    list.value = merged
    total.value = merged.length
  } catch { /* ignore */ }
  finally { loading.value = false }
}

const onSelect = (rows) => { selected.value = rows }

const handleApprove = async (row, action) => {
  try {
    await approveRequest({ requestId: row.id, requestType: row._type, action, comment: '同意' })
    ElMessage.success('审批通过')
    load()
  } catch { /* ignore */ }
}

const handleReject = (row) => {
  currentReject.value = row
  rejectComment.value = ''
  rejectVisible.value = true
}

const confirmReject = async () => {
  try {
    await approveRequest({ requestId: currentReject.value.id, requestType: currentReject.value._type, action: 'rejected', comment: rejectComment.value })
    ElMessage.success('已驳回')
    rejectVisible.value = false
    load()
  } catch { /* ignore */ }
}

const batchHandle = async () => {
  try {
    await ElMessageBox.confirm(`确定批量通过 ${selected.value.length} 条申请？`, '确认', { type: 'info' })
    const ids = selected.value.map(r => r.id)
    await batchApprove({ requestIds: ids, requestType: selected.value[0]?._type || 'leave', comment: '批量通过' })
    ElMessage.success('批量审批完成')
    load()
  } catch { /* ignore */ }
}

onMounted(load)
</script>

<style scoped>
.approval-page h2 { margin-bottom: 16px; }
</style>
