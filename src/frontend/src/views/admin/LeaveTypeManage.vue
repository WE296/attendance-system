<template>
  <div class="page">
    <div class="page-header"><h2>📝 请假类型配置</h2><el-button type="primary" @click="openDialog()">+ 新增类型</el-button></div>
    <el-card shadow="hover">
      <el-table :data="list" stripe v-loading="loading">
        <el-table-column prop="name" label="类型名称" width="120" />
        <el-table-column prop="defaultDays" label="年度额度(天)" width="120" />
        <el-table-column label="启用" width="80"><template #default="{row}"><el-switch :model-value="row.isEnabled===1" disabled /></template></el-table-column>
        <el-table-column label="超额" width="80"><template #default="{row}"><el-tag :type="row.allowOverdraft===1?'warning':'info'">{{row.allowOverdraft===1?'允许':'禁止'}}</el-tag></template></el-table-column>
        <el-table-column label="审批层级" width="100"><template #default="{row}">{{row.approvalLevel}}级</template></el-table-column>
        <el-table-column prop="description" label="说明" />
        <el-table-column label="操作" width="100"><template #default="{row}"><el-button text type="primary" size="small" @click="openDialog(row)">编辑</el-button></template></el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="editing?'编辑请假类型':'新增请假类型'" width="500px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="年度额度"><el-input-number v-model="form.defaultDays" :min="0" :step="0.5" /></el-form-item>
        <el-form-item label="启用"><el-switch v-model="form.isEnabled" :active-value="1" :inactive-value="0" /></el-form-item>
        <el-form-item label="允许超额"><el-switch v-model="form.allowOverdraft" :active-value="1" :inactive-value="0" /></el-form-item>
        <el-form-item label="需要附件"><el-switch v-model="form.requireAttachment" :active-value="1" :inactive-value="0" /></el-form-item>
        <el-form-item label="审批层级"><el-input-number v-model="form.approvalLevel" :min="1" :max="2" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="form.sortOrder" :min="0" /></el-form-item>
        <el-form-item label="说明"><el-input v-model="form.description" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="dialogVisible=false">取消</el-button><el-button type="primary" @click="handleSave" :loading="saving">保存</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getLeaveTypes, createLeaveType, updateLeaveType } from '@/api/index'

const list=ref([]); const loading=ref(false); const dialogVisible=ref(false); const editing=ref(false); const saving=ref(false)
const editingId=ref(null)
const form=reactive({name:'',defaultDays:0,isEnabled:1,allowOverdraft:0,requireAttachment:0,approvalLevel:1,sortOrder:0,description:''})

const load=async()=>{loading.value=true;try{list.value=await getLeaveTypes()}catch{}finally{loading.value=false}}

const openDialog=(row)=>{editing.value=!!row;editingId.value=row?.id;if(row)Object.assign(form,row);else Object.assign(form,{name:'',defaultDays:0,isEnabled:1,allowOverdraft:0,requireAttachment:0,approvalLevel:1,sortOrder:0,description:''});dialogVisible.value=true}

const handleSave=async()=>{saving.value=true;try{if(editing.value){await updateLeaveType(editingId.value,form);ElMessage.success('更新成功')}else{await createLeaveType(form);ElMessage.success('新增成功')}dialogVisible.value=false;load()}catch{}finally{saving.value=false}}

onMounted(load)
</script>
<style scoped>.page{max-width:1100px}.page-header{display:flex;justify-content:space-between;align-items:center;margin-bottom:16px}.page-header h2{margin:0}</style>
