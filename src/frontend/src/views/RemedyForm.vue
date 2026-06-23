<template>
  <div class="page">
    <h2>📝 补卡申请</h2>
    <el-card shadow="hover">
      <el-form :model="form" ref="fRef" label-width="100px" size="large">
        <el-form-item label="补卡日期" prop="attendanceDate" :rules="[{required:true,message:'请选择'}]">
          <el-date-picker v-model="form.attendanceDate" value-format="YYYY-MM-DD" :disabled-date="d => d.getTime() > Date.now()"/>
        </el-form-item>
        <el-form-item label="补卡类型" prop="clockType" :rules="[{required:true}]">
          <el-radio-group v-model="form.clockType"><el-radio value="in">上班签到</el-radio><el-radio value="out">下班签退</el-radio></el-radio-group>
        </el-form-item>
        <el-form-item label="实际时间" prop="actualTime" :rules="[{required:true}]">
          <el-time-picker v-model="form.actualTime" value-format="HH:mm"/>
        </el-form-item>
        <el-form-item label="补卡理由" prop="reason" :rules="[{required:true,message:'请填写理由'}]">
          <el-input v-model="form.reason" type="textarea" :rows="3" maxlength="300" show-word-limit />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="submit">提交申请</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card v-if="list.length" shadow="hover" style="margin-top:20px" header="📋 我的补卡记录">
      <el-table :data="list" stripe>
        <el-table-column prop="attendanceDate" label="日期" width="120"/>
        <el-table-column label="类型" width="100"><template #default="{row}">{{ row.clockType==='in'?'上班签到':'下班签退' }}</template></el-table-column>
        <el-table-column prop="actualTime" label="实际时间" width="100"/>
        <el-table-column prop="reason" label="理由" show-overflow-tooltip/>
        <el-table-column label="状态" width="100"><template #default="{row}"><el-tag :type="row.status==='approved'?'success':row.status==='rejected'?'danger':'warning'">{{ {pending:'待审批',approved:'已通过',rejected:'已驳回'}[row.status] }}</el-tag></template></el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { submitRemedy, getMyRemedies } from '@/api/index'

const form = reactive({ attendanceDate: '', clockType: 'in', actualTime: '', reason: '' })
const list = ref([])
const loading = ref(false)
const fRef = ref(null)

const submit = async () => {
  try { await fRef.value.validate() } catch { return }
  loading.value = true
  try {
    await submitRemedy({ ...form })
    ElMessage.success('补卡申请已提交')
    form.attendanceDate = ''; form.reason = ''
    loadList()
  } catch { /* ignore */ }
  finally { loading.value = false }
}

const loadList = async () => { try { list.value = await getMyRemedies() } catch { /* ignore */ } }
onMounted(loadList)
</script>
<style scoped>.page{max-width:700px;margin:0 auto;padding:16px}.page h2{margin-bottom:16px}</style>
