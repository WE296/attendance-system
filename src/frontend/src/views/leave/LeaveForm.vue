<template>
  <div class="leave-form-container">
    <div class="page-header">
      <h2>📋 提交请假申请</h2>
      <p class="subtitle">请填写以下信息，提交后将由直属经理审批</p>
    </div>

    <el-card shadow="hover" class="form-card">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" size="large">
        <!-- 请假类型 -->
        <el-form-item label="请假类型" prop="leaveTypeId">
          <el-select v-model="form.leaveTypeId" placeholder="请选择请假类型" style="width: 320px" @change="onTypeChange">
            <el-option v-for="lt in leaveTypes" :key="lt.id" :label="lt.name" :value="lt.id" />
          </el-select>
        </el-form-item>

        <!-- 日期范围 -->
        <el-form-item label="日期范围" prop="dateRange">
          <el-date-picker
            v-model="form.dateRange" type="daterange" range-separator="至"
            start-placeholder="开始日期" end-placeholder="结束日期"
            format="YYYY-MM-DD" value-format="YYYY-MM-DD"
            :disabled-date="disabledDate" style="width: 360px" @change="onDateChange"
          />
          <span class="day-count" v-if="dayCount > 0">共 <strong>{{ dayCount }}</strong> 天</span>
        </el-form-item>

        <!-- 时段 -->
        <el-form-item label="时段">
          <el-row :gutter="12" style="width:360px">
            <el-col :span="12">
              <span style="font-size:13px;color:#909399;margin-right:4px">开始</span>
              <el-radio-group v-model="form.startPeriod" size="small">
                <el-radio-button :value="1">上午</el-radio-button>
                <el-radio-button :value="2">下午</el-radio-button>
              </el-radio-group>
            </el-col>
            <el-col :span="12">
              <span style="font-size:13px;color:#909399;margin-right:4px">结束</span>
              <el-radio-group v-model="form.endPeriod" size="small">
                <el-radio-button :value="1">上午</el-radio-button>
                <el-radio-button :value="2">下午</el-radio-button>
              </el-radio-group>
            </el-col>
          </el-row>
        </el-form-item>

        <!-- 附件 -->
        <el-form-item label="附件">
          <el-upload :auto-upload="false" :limit="1" :on-change="onFileChange" :on-remove="()=>{form.attachmentUrl=''}"
            accept=".jpg,.jpeg,.png,.pdf" drag style="max-width:400px">
            <div style="padding:12px">📎 点击或拖拽上传（JPG/PNG/PDF ≤5MB）</div>
          </el-upload>
        </el-form-item>

        <!-- 事由 -->
        <el-form-item label="事由" prop="reason">
          <el-input v-model="form.reason" type="textarea" placeholder="请填写请假事由（1～500字）"
            :rows="4" :maxlength="500" show-word-limit style="max-width: 600px" />
        </el-form-item>

        <!-- 按钮 -->
        <el-form-item>
          <el-button type="primary" :loading="submitting" @click="handleSubmit">
            {{ submitting ? '提交中...' : '提交申请' }}
          </el-button>
          <el-button @click="handleReset">重置</el-button>
          <el-button text type="info" @click="$router.back()">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 额度卡片 -->
    <el-card v-if="balanceList.length > 0" shadow="hover" class="balance-card">
      <template #header><span>📊 请假额度一览（{{ currentYear }} 年）</span></template>
      <div class="balance-grid">
        <div v-for="item in balanceList" :key="item.leaveTypeId" class="balance-item">
          <div class="balance-name">{{ item.leaveTypeName }}</div>
          <el-progress :percentage="balancePercent(item)" :color="progressColor(item)"
            :stroke-width="20" :format="() => formatBalance(item)" />
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { submitLeave, getLeaveTypes, getLeaveBalance } from '@/api/index'

const router = useRouter()
const formRef = ref(null)
const submitting = ref(false)
const dayCount = ref(0)
const currentYear = new Date().getFullYear()
const leaveTypes = ref([])
const balanceList = ref([])

const form = reactive({
  leaveTypeId: null,
  dateRange: null,
  startPeriod: 1,
  endPeriod: 2,
  reason: ''
})

const rules = {
  leaveTypeId: [{ required: true, message: '请选择请假类型', trigger: 'change' }],
  dateRange: [{ required: true, message: '请选择日期范围', trigger: 'change' }],
  reason: [
    { required: true, message: '请填写事由', trigger: 'blur' },
    { min: 1, max: 500, message: '事由长度 1～500 字', trigger: 'blur' }
  ]
}

const disabledDate = (time) => {
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  return time.getTime() < today.getTime()
}

const balancePercent = (item) => {
  if (item.totalDays === 0) return 100
  return Math.round((item.usedDays / item.totalDays) * 100)
}
const progressColor = (item) => {
  const pct = balancePercent(item)
  if (pct >= 90) return '#f56c6c'
  if (pct >= 60) return '#e6a23c'
  return '#67c23a'
}
const formatBalance = (item) => `已用 ${item.usedDays} / 总额 ${item.totalDays} 天`

const onDateChange = (val) => {
  if (val && val.length === 2) {
    const diff = Math.ceil((new Date(val[1]) - new Date(val[0])) / 86400000) + 1
    dayCount.value = diff
  } else {
    dayCount.value = 0
  }
}

const onTypeChange = () => {}
const onFileChange = (file) => { form.attachmentUrl = file?.name || '' }

const handleSubmit = async () => {
  if (!formRef.value) return
  try { await formRef.value.validate() } catch {
    ElMessage.warning('请完善必填信息后再提交')
    return
  }
  try {
    const typeName = leaveTypes.value.find(lt => lt.id === form.leaveTypeId)?.name || '—'
    await ElMessageBox.confirm(
      `<div style="line-height:1.8">
        <p><b>请假类型：</b>${typeName}</p>
        <p><b>日期：</b>${form.dateRange[0]} ~ ${form.dateRange[1]}（${dayCount.value} 天）</p>
        <p><b>事由：</b>${form.reason}</p>
      </div>`,
      '确认提交',
      { confirmButtonText: '确认提交', cancelButtonText: '再检查一下', type: 'info', dangerouslyUseHTMLString: true }
    )
  } catch { return }

  submitting.value = true
  try {
    const payload = {
      leaveTypeId: form.leaveTypeId,
      startDate: form.dateRange[0],
      endDate: form.dateRange[1],
      startPeriod: form.startPeriod,
      endPeriod: form.endPeriod,
      reason: form.reason
    }
    const result = await submitLeave(payload)
    ElMessage.success({ message: `申请提交成功！单号：${result.requestNo}`, duration: 5000, showClose: true })
    setTimeout(() => router.push('/leaves'), 1500)
  } catch (error) {
    console.error('提交失败:', error)
  } finally {
    submitting.value = false
  }
}

const handleReset = () => {
  formRef.value?.resetFields()
  form.leaveTypeId = null
  form.dateRange = null
  form.startPeriod = 1
  form.endPeriod = 2
  dayCount.value = 0
}

onMounted(async () => {
  try {
    leaveTypes.value = await getLeaveTypes()
    const data = await getLeaveBalance({ year: currentYear })
    balanceList.value = data?.balances || []
  } catch { /* ignore */ }
})
</script>

<style scoped>
.leave-form-container { max-width: 720px; margin: 0 auto; padding: 24px 16px 48px; }
.page-header { margin-bottom: 24px; }
.page-header h2 { margin: 0 0 4px; font-size: 22px; color: #303133; }
.subtitle { margin: 0; font-size: 14px; color: #909399; }
.form-card { margin-bottom: 20px; }
.day-count { margin-left: 12px; font-size: 14px; color: #606266; }
.day-count strong { color: #409eff; font-size: 18px; }
.balance-card { background: #fafafa; }
.balance-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(260px, 1fr)); gap: 16px; }
.balance-item { padding: 4px 0; }
.balance-name { font-size: 13px; color: #606266; margin-bottom: 6px; }
@media (max-width: 768px) {
  .leave-form-container { padding: 16px 8px; }
}
</style>
