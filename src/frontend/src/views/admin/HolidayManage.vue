<template>
  <div class="page">
    <div class="page-header"><h2>🏖️ 节假日配置</h2><el-button type="primary" @click="openDialog()">+ 新增</el-button></div>
    <el-card shadow="hover">
      <div class="filters"><el-radio-group v-model="year" @change="load"><el-radio-button :value="2026">2026</el-radio-button><el-radio-button :value="2027">2027</el-radio-button></el-radio-group></div>
      <el-table :data="list" stripe v-loading="loading">
        <el-table-column prop="holidayDate" label="日期" width="140" />
        <el-table-column label="类型" width="140"><template #default="{row}"><el-tag :type="row.holidayType==='holiday'?'danger':'success'">{{row.holidayType==='holiday'?'节假日':'调休工作日'}}</el-tag></template></el-table-column>
        <el-table-column prop="description" label="说明" />
        <el-table-column label="操作" width="80"><template #default="{row}"><el-button text type="danger" size="small" @click="handleDelete(row)">删除</el-button></template></el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" title="新增节假日" width="400px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="日期"><el-date-picker v-model="form.holidayDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
        <el-form-item label="类型"><el-select v-model="form.holidayType" style="width:100%"><el-option label="节假日" value="holiday" /><el-option label="调休工作日" value="workday_swap" /></el-select></el-form-item>
        <el-form-item label="说明"><el-input v-model="form.description" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="dialogVisible=false">取消</el-button><el-button type="primary" @click="handleSave" :loading="saving">保存</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getHolidays, createHoliday, deleteHoliday } from '@/api/index'

const list=ref([]);const loading=ref(false);const year=ref(new Date().getFullYear());const dialogVisible=ref(false);const saving=ref(false)
const form=reactive({holidayDate:'',holidayType:'holiday',description:'',year:year.value})

const load=async()=>{loading.value=true;try{list.value=await getHolidays({year:year.value})}catch{}finally{loading.value=false}}

const openDialog=()=>{form.holidayDate='';form.holidayType='holiday';form.description='';form.year=year.value;dialogVisible.value=true}

const handleSave=async()=>{saving.value=true;try{await createHoliday(form);ElMessage.success('新增成功');dialogVisible.value=false;load()}catch{}finally{saving.value=false}}

const handleDelete=async(row)=>{try{await deleteHoliday(row.id);ElMessage.success('已删除');load()}catch{}}

onMounted(load)
</script>
<style scoped>.page{max-width:1100px}.page-header{display:flex;justify-content:space-between;align-items:center;margin-bottom:16px}.page-header h2{margin:0}.filters{margin-bottom:12px}</style>
