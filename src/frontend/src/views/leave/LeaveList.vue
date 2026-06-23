<template>
  <div class="leave-list-page">
    <div class="page-header">
      <h2>📋 我的申请记录</h2>
      <el-button type="primary" @click="$router.push('/leaves/new')">+ 新建请假申请</el-button>
    </div>

    <el-card shadow="hover">
      <div class="filters">
        <el-select v-model="filterStatus" placeholder="审批状态" clearable style="width:140px" @change="load">
          <el-option label="待审批" value="pending" />
          <el-option label="已通过" value="approved" />
          <el-option label="已驳回" value="rejected" />
          <el-option label="已撤回" value="withdrawn" />
        </el-select>
        <el-date-picker v-model="dateRange" type="daterange" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期"
          value-format="YYYY-MM-DD" style="width:280px;margin-left:12px" @change="load" />
      </div>

      <el-empty v-if="!loading && list.length === 0" description="还没有申请记录">
        <el-button type="primary" @click="$router.push('/leaves/new')">去提交第一条请假申请</el-button>
      </el-empty>
      <el-table v-else :data="list" stripe v-loading="loading" @row-click="goDetail" style="cursor:pointer">
        <el-table-column prop="requestNo" label="单号" width="180" />
        <el-table-column label="类型" width="80">
          <template #default="{ row }"><el-tag :type="row.leaveTypeId ? 'primary' : 'success'">{{ row.leaveTypeId ? '请假' : '出差' }}</el-tag></template>
        </el-table-column>
        <el-table-column label="日期范围" width="220">
          <template #default="{ row }">{{ row.startDate }} ~ {{ row.endDate }}（{{ row.totalDays }}天）</template>
        </el-table-column>
        <el-table-column prop="reason" label="事由" show-overflow-tooltip />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="submittedAt" label="提交时间" width="170" />
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'pending'" text type="warning" size="small" @click.stop="handleWithdraw(row)">撤回</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination v-if="total > 0" style="margin-top:16px;justify-content:flex-end"
        layout="total, prev, pager, next" :total="total" :page-size="10" v-model:current-page="page" @current-change="load" />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getLeaveList, withdrawLeave } from '@/api/index'

const router = useRouter()
const list = ref([])
const loading = ref(false)
const page = ref(1)
const total = ref(0)
const filterStatus = ref(null)
const dateRange = ref(null)

const statusType = (s) => ({ pending: 'warning', approved: 'success', rejected: 'danger', withdrawn: 'info' }[s] || 'info')
const statusLabel = (s) => ({ pending: '待审批', approved: '已通过', rejected: '已驳回', withdrawn: '已撤回' }[s] || s)

const load = async () => {
  loading.value = true
  try {
    const params = { page: page.value, size: 10, status: filterStatus.value || undefined }
    if (dateRange.value?.length === 2) {
      params.startDate = dateRange.value[0]; params.endDate = dateRange.value[1]
    }
    const res = await getLeaveList(params)
    list.value = res.records
    total.value = res.total
  } catch { /* ignore */ }
  finally { loading.value = false }
}

const goDetail = (row) => router.push(`/leaves/${row.id}`)

const handleWithdraw = async (row) => {
  try {
    await ElMessageBox.confirm(`确定撤回申请 ${row.requestNo}？`, '确认撤回', { type: 'warning' })
    await withdrawLeave(row.id)
    ElMessage.success('已撤回')
    load()
  } catch { /* cancel or error */ }
}

onMounted(load)
</script>

<style scoped>
.leave-list-page { max-width: 1100px; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.page-header h2 { margin: 0; }
.filters { margin-bottom: 12px; }
</style>
