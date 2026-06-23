<template>
  <div class="page">
    <h2>👤 个人信息</h2>
    <el-card shadow="hover" style="max-width:600px">
      <el-form :model="form" ref="fRef" label-width="90px" size="large" v-loading="loading">
        <el-form-item label="用户名"><el-input v-model="form.username" disabled /></el-form-item>
        <el-form-item label="真实姓名"><el-input v-model="form.realName" /></el-form-item>
        <el-form-item label="工号"><el-input v-model="form.employeeNo" /></el-form-item>
        <el-form-item label="邮箱"><el-input v-model="form.email" placeholder="example@company.com" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="form.phone" placeholder="13800138000" /></el-form-item>
        <el-form-item label="性别">
          <el-radio-group v-model="form.gender"><el-radio value="M">男</el-radio><el-radio value="F">女</el-radio></el-radio-group>
        </el-form-item>
        <el-form-item label="入职日期"><el-date-picker v-model="form.hireDate" value-format="YYYY-MM-DD" /></el-form-item>
        <el-form-item label="角色"><el-input :model-value="roleMap[form.roleId]||form.roleId" disabled /></el-form-item>
        <el-form-item label="部门">
          <el-select v-model="form.departmentId" disabled style="width:100%">
            <el-option v-for="d in deptList" :key="d.id" :label="d.name" :value="d.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="直属经理">
          <el-select v-model="form.managerId" disabled style="width:100%">
            <el-option v-for="u in userList" :key="u.id" :label="u.realName" :value="u.id" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="saving" @click="handleSave">保存修改</el-button>
          <el-button @click="$router.back()">返回</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getCurrentUser, getUserDetail, updateUser, getDepartments, getUserList, getRoles } from '@/api/index'

const loading = ref(true)
const saving = ref(false)
const userId = Number(localStorage.getItem('userId'))
const deptList = ref([])
const userList = ref([])
const roleMap = ref({})
const form = reactive({
  username: '', realName: '', employeeNo: '', email: '', phone: '',
  gender: '', hireDate: '', roleId: null, departmentId: null, managerId: null
})

onMounted(async () => {
  try {
    const [user, depts, users, roles] = await Promise.all([
      getUserDetail(userId),
      getDepartments().catch(() => []),
      getUserList({ page: 1, size: 200 }).catch(() => ({ records: [] })),
      getRoles().catch(() => [])
    ])
    deptList.value = depts
    userList.value = users.records || []
    roles.forEach(r => { roleMap.value[r.id] = r.displayName || r.name })
    Object.assign(form, {
      username: user.username || '', realName: user.realName || '',
      employeeNo: user.employeeNo || '', email: user.email || '',
      phone: user.phone || '', gender: user.gender || '',
      hireDate: user.hireDate || '', roleId: user.roleId,
      departmentId: user.departmentId, managerId: user.managerId
    })
  } catch { /* ignore */ }
  finally { loading.value = false }
})

const handleSave = async () => {
  saving.value = true
  try {
    await updateUser(userId, {
      username: form.username, realName: form.realName,
      employeeNo: form.employeeNo, email: form.email,
      phone: form.phone, gender: form.gender,
      hireDate: form.hireDate, roleId: form.roleId, departmentId: form.departmentId, managerId: form.managerId
    })
    localStorage.setItem('realName', form.realName)
    ElMessage.success('个人信息已更新')
  } catch { /* handled */ }
  finally { saving.value = false }
}
</script>
<style scoped>.page{max-width:700px;margin:0 auto;padding:16px}.page h2{margin-bottom:16px}</style>
