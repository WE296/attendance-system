<template>
  <div class="page">
    <div class="page-header"><h2>🏢 部门管理</h2><el-button type="primary" @click="openDialog()">+ 新增部门</el-button></div>
    <el-card shadow="hover">
      <el-table :data="list" stripe v-loading="loading">
        <el-table-column prop="name" label="部门名称" />
        <el-table-column prop="sortOrder" label="排序" width="80" />
        <el-table-column label="操作" width="100"><template #default="{row}"><el-button text type="primary" size="small" @click="openDialog(row)">编辑</el-button></template></el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="editing?'编辑部门':'新增部门'" width="400px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="form.sortOrder" :min="0" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="dialogVisible=false">取消</el-button><el-button type="primary" @click="handleSave" :loading="saving">保存</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getDepartments, createDepartment } from '@/api/index'

const list=ref([]);const loading=ref(false);const dialogVisible=ref(false);const editing=ref(false);const editingId=ref(null);const saving=ref(false)
const form=reactive({name:'',sortOrder:0})

const load=async()=>{loading.value=true;try{list.value=await getDepartments()}catch{}finally{loading.value=false}}

const openDialog=(row)=>{editing.value=!!row;editingId.value=row?.id;if(row)Object.assign(form,row);else Object.assign(form,{name:'',sortOrder:0});dialogVisible.value=true}

const handleSave=async()=>{saving.value=true;try{if(editing.value){/*update*/}else{await createDepartment(form);ElMessage.success('新增成功')}dialogVisible.value=false;load()}catch{}finally{saving.value=false}}

onMounted(load)
</script>
<style scoped>.page{max-width:1100px}.page-header{display:flex;justify-content:space-between;align-items:center;margin-bottom:16px}.page-header h2{margin:0}</style>
