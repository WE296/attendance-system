<template>
  <div class="page">
    <div class="page-header"><h2>👤 用户管理</h2><el-button type="primary" @click="openDialog()">+ 新增用户</el-button></div>
    <el-card shadow="hover">
      <div class="filters">
        <el-input v-model="keyword" placeholder="搜索用户名/姓名/工号" clearable style="width:240px" @change="load" />
        <el-select v-model="filterStatus" placeholder="状态" clearable style="width:120px" @change="load">
          <el-option label="在职" :value="1" /><el-option label="离职" :value="0" /><el-option label="冻结" :value="2" />
        </el-select>
      </div>
      <el-table :data="list" stripe v-loading="loading">
        <el-table-column prop="username" label="用户名" width="120" />
        <el-table-column prop="realName" label="姓名" width="100" />
        <el-table-column prop="employeeNo" label="工号" width="120" />
        <el-table-column prop="email" label="邮箱" />
        <el-table-column label="状态" width="80">
          <template #default="{ row }"><el-tag :type="row.status===1?'success':row.status===2?'danger':'info'">{{ ['离职','在职','冻结'][row.status] }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="160">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="openDialog(row)">编辑</el-button>
            <el-button text type="danger" size="small" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination v-if="total>0" style="margin-top:16px;justify-content:flex-end" layout="total,prev,pager,next" :total="total" :page-size="10" v-model:current-page="page" @current-change="load" />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="editingUser ? '编辑用户' : '新增用户'" width="500px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="用户名"><el-input v-model="form.username" /></el-form-item>
        <el-form-item label="姓名"><el-input v-model="form.realName" /></el-form-item>
        <el-form-item label="密码"><el-input v-model="form.password" type="password" :placeholder="editingUser?'留空则不改':''" /></el-form-item>
        <el-form-item label="工号"><el-input v-model="form.employeeNo" /></el-form-item>
        <el-form-item label="邮箱"><el-input v-model="form.email" /></el-form-item>
        <el-form-item label="手机"><el-input v-model="form.phone" /></el-form-item>
        <el-form-item label="角色">
          <el-select v-model="form.roleId" style="width:100%">
            <el-option v-for="r in roles" :key="r.id" :label="r.displayName" :value="r.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="部门">
          <el-select v-model="form.departmentId" style="width:100%" clearable>
            <el-option v-for="d in departments" :key="d.id" :label="d.name" :value="d.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible=false">取消</el-button>
        <el-button type="primary" @click="handleSave" :loading="saving">{{ editingUser ? '更新' : '创建' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getUserList, createUser, updateUser, deleteUser, getDepartments, getRoles } from '@/api/index'

const list = ref([]); const loading = ref(false); const page = ref(1); const total = ref(0)
const keyword = ref(''); const filterStatus = ref(null)
const dialogVisible = ref(false); const editingUser = ref(null); const saving = ref(false)
const departments = ref([]); const roles = ref([])

const form = reactive({ username:'', realName:'', password:'', employeeNo:'', email:'', phone:'', roleId:null, departmentId:null, managerId:null })

const load = async () => {
  loading.value = true
  try {
    const res = await getUserList({ page: page.value, size: 10, keyword: keyword.value||undefined, status: filterStatus.value })
    list.value = res.records; total.value = res.total
  } catch {} finally { loading.value = false }
}

const openDialog = (user) => {
  editingUser.value = user
  if (user) {
    Object.assign(form, { username:user.username, realName:user.realName, password:'', employeeNo:user.employeeNo||'', email:user.email||'', phone:user.phone||'', roleId:user.roleId, departmentId:user.departmentId })
  } else {
    Object.assign(form, { username:'', realName:'', password:'', employeeNo:'', email:'', phone:'', roleId:null, departmentId:null })
  }
  dialogVisible.value = true
}

const handleSave = async () => {
  saving.value = true
  try {
    if (editingUser.value) {
      await updateUser(editingUser.value.id, form)
      ElMessage.success('更新成功')
    } else {
      await createUser(form)
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false; load()
  } catch {} finally { saving.value = false }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除用户 ${row.realName}？`, '确认', { type: 'warning' })
    await deleteUser(row.id)
    ElMessage.success('已删除'); load()
  } catch {}
}

onMounted(async () => {
  load()
  try { departments.value = await getDepartments(); roles.value = await getRoles() } catch {}
})
</script>
<style scoped>
.page { max-width: 1100px; }
.page-header { display:flex; justify-content:space-between; align-items:center; margin-bottom:16px; }
.page-header h2 { margin:0; }
.filters { display:flex; gap:12px; margin-bottom:12px; }
</style>
