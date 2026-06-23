<template>
  <div class="form-container">
    <div class="page-header">
      <h2> 出差申请</h2>
      <p class="subtitle">请填写出差信息，提交后将由直属经理审批（不扣额度）</p>
    </div>

    <el-card shadow="hover" class="form-card">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" size="large">
        <el-form-item label="目的地" prop="destination">
          <el-input v-model="form.destination" placeholder="出差目的地" style="width: 360px" maxlength="128" />
        </el-form-item>

        <el-form-item label="日期范围" prop="dateRange">
          <el-date-picker v-model="form.dateRange" type="daterange" range-separator="至"
            start-placeholder="开始日期" end-placeholder="结束日期"
            format="YYYY-MM-DD" value-format="YYYY-MM-DD"
            :disabled-date="disabledDate" style="width: 360px" @change="onDateChange" />
          <span class="day-count" v-if="dayCount > 0">共 <strong>{{ dayCount }}</strong> 天</span>
        </el-form-item>

        <el-form-item label="预计费用" prop="estimatedCost">
          <el-input-number v-model="form.estimatedCost" :min="0" :precision="2" style="width: 200px" />
          <span style="margin-left:8px;font-size:13px;color:#909399">元（可选）</span>
        </el-form-item>

        <el-form-item label="事由" prop="reason">
          <el-input v-model="form.reason" type="textarea" placeholder="请填写出差事由（1～500字）"
            :rows="4" :maxlength="500" show-word-limit style="max-width: 600px" />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :loading="submitting" @click="handleSubmit">
            {{ submitting ? '提交中...' : '提交申请' }}
          </el-button>
          <el-button @click="handleReset">重置</el-button>
          <el-button text type="info" @click="$router.back()">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { submitTrip } from '@/api/index'

const router = useRouter()
const formRef = ref(null)
const submitting = ref(false)
const dayCount = ref(0)

const form = reactive({
  destination: '',
  dateRange: null,
  estimatedCost: null,
  reason: ''
})

const rules = {
  destination: [{ required: true, message: '请输入目的地', trigger: 'blur' }],
  dateRange: [{ required: true, message: '请选择日期范围', trigger: 'change' }],
  reason: [
    { required: true, message: '请填写事由', trigger: 'blur' },
    { min: 1, max: 500, message: '事由长度 1～500 字', trigger: 'blur' }
  ]
}

const disabledDate = (time) => {
  const today = new Date(); today.setHours(0,0,0,0)
  return time.getTime() < today.getTime()
}

const onDateChange = (val) => {
  if (val && val.length === 2) {
    dayCount.value = Math.ceil((new Date(val[1]) - new Date(val[0])) / 86400000) + 1
  } else {
    dayCount.value = 0
  }
}

const handleSubmit = async () => {
  if (!formRef.value) return
  try { await formRef.value.validate() } catch { ElMessage.warning('请完善必填信息'); return }

  try {
    await ElMessageBox.confirm(
      `<div style="line-height:1.8">
        <p><b>目的地：</b>${form.destination}</p>
        <p><b>日期：</b>${form.dateRange[0]} ~ ${form.dateRange[1]}（${dayCount.value} 天）</p>
        <p><b>事由：</b>${form.reason}</p>
      </div>`,
      '确认提交', { confirmButtonText: '确认提交', cancelButtonText: '再检查一下', type: 'info', dangerouslyUseHTMLString: true }
    )
  } catch { return }

  submitting.value = true
  try {
    const payload = {
      destination: form.destination,
      startDate: form.dateRange[0],
      endDate: form.dateRange[1],
      estimatedCost: form.estimatedCost,
      reason: form.reason
    }
    const result = await submitTrip(payload)
    ElMessage.success({ message: `出差申请提交成功！单号：${result.requestNo}`, duration: 5000, showClose: true })
    setTimeout(() => router.push('/leaves'), 1500)
  } catch { /* handled by interceptor */ }
  finally { submitting.value = false }
}

const handleReset = () => { formRef.value?.resetFields(); form.destination = ''; form.dateRange = null; dayCount.value = 0 }
</script>

<style scoped>
.form-container { max-width: 720px; margin: 0 auto; padding: 24px 16px 48px; }
.page-header { margin-bottom: 24px; }
.page-header h2 { margin: 0 0 4px; font-size: 22px; color: #303133; }
.subtitle { margin: 0; font-size: 14px; color: #909399; }
.form-card { margin-bottom: 20px; }
.day-count { margin-left: 12px; font-size: 14px; color: #606266; }
.day-count strong { color: #409eff; font-size: 18px; }
</style>
