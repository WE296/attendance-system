<template>
  <div class="page">
    <h2>⚠️ 考勤异常管理</h2>
    <el-card shadow="hover">
      <div class="filters">
        <el-select v-model="filterStatus" placeholder="状态" clearable style="width:120px" @change="load">
          <el-option label="待处理" value="pending" /><el-option label="已确认" value="confirmed" /><el-option label="已忽略" value="ignored" />
        </el-select>
      </div>
      <el-table :data="list" stripe v-loading="loading">
        <el-table-column prop="userId" label="员工ID" width="80" />
        <el-table-column label="类型" width="140"><template #default="{row}">{{anomalyLabel(row.anomalyType)}}</template></el-table-column>
        <el-table-column label="等级" width="80"><template #default="{row}"><el-tag :type="row.anomalyLevel==='severe'?'danger':row.anomalyLevel==='normal'?'warning':'info'">{{row.anomalyLevel}}</el-tag></template></el-table-column>
        <el-table-column label="日期范围" width="200"><template #default="{row}">{{row.startDate}} ~ {{row.endDate||'—'}}</template></el-table-column>
        <el-table-column prop="description" label="描述" />
        <el-table-column label="状态" width="100"><template #default="{row}"><el-tag :type="row.status==='pending'?'warning':row.status==='confirmed'?'success':'info'">{{statusLabel(row.status)}}</el-tag></template></el-table-column>
        <el-table-column label="操作" width="180" v-if="filterStatus==='pending'||!filterStatus">
          <template #default="{row}"><template v-if="row.status==='pending'"><el-button type="success" size="small" @click="handleIt(row,'confirmed')">确认</el-button><el-button type="info" size="small" @click="handleIt(row,'ignored')">忽略</el-button></template></template>
        </el-table-column>
      </el-table>
      <el-pagination v-if="total>0" style="margin-top:16px;justify-content:flex-end" layout="total,prev,pager,next" :total="total" :page-size="10" v-model:current-page="page" @current-change="load" />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getAnomalies, handleAnomaly } from '@/api/index'

const list=ref([]);const loading=ref(false);const page=ref(1);const total=ref(0);const filterStatus=ref(null)

const anomalyLabel=(t)=>({absent_consecutive:'连续缺勤',late_frequent:'频繁迟到',pending_miss:'打卡缺失',absent_suspect:'疑似缺勤'}[t]||t)
const statusLabel=(s)=>({pending:'待处理',confirmed:'已确认',ignored:'已忽略'}[s]||s)

const load=async()=>{loading.value=true;try{const res=await getAnomalies({page:page.value,size:10,status:filterStatus.value||undefined});list.value=res.records;total.value=res.total}catch{}finally{loading.value=false}}

const handleIt=async(row,status)=>{try{await handleAnomaly(row.id,{status,comment:status==='confirmed'?'已确认':''});ElMessage.success('处理完成');load()}catch{}}

onMounted(load)
</script>
<style scoped>.page{max-width:1100px}.page h2{margin-bottom:16px}.filters{display:flex;gap:12px;margin-bottom:12px}</style>
