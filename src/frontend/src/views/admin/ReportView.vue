<template>
  <div class="page">
    <h2>📊 公司考勤报表</h2>
    <el-card shadow="hover">
      <div class="filters">
        <el-select v-model="periodType" style="width:120px" @change="load"><el-option label="月度" value="monthly" /><el-option label="年度" value="yearly" /></el-select>
        <el-input v-model="periodValue" :placeholder="periodType==='monthly'?'YYYY-MM':'YYYY'" style="width:140px" @change="load" />
      </div>
      <el-table :data="list" stripe v-loading="loading">
        <el-table-column prop="userId" label="员工ID" width="80" />
        <el-table-column prop="shouldAttend" label="应出勤" width="80" />
        <el-table-column prop="actualAttend" label="实际出勤" width="80" />
        <el-table-column prop="lateCount" label="迟到" width="60" />
        <el-table-column prop="earlyCount" label="早退" width="60" />
        <el-table-column prop="absentCount" label="缺勤" width="60" />
        <el-table-column prop="tripDays" label="出差" width="60" />
        <el-table-column label="出勤率" width="100"><template #default="{row}">{{row.attendanceRate}}%</template></el-table-column>
      </el-table>
      <el-pagination v-if="total>0" style="margin-top:16px;justify-content:flex-end" layout="total,prev,pager,next" :total="total" :page-size="20" v-model:current-page="page" @current-change="load" />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getReports } from '@/api/index'

const list=ref([]);const loading=ref(false);const page=ref(1);const total=ref(0)
const periodType=ref('monthly');const periodValue=ref(new Date().toISOString().slice(0,7))

const load=async()=>{loading.value=true;try{const res=await getReports({periodType:periodType.value,periodValue:periodValue.value||undefined,page:page.value,size:20});list.value=res.records;total.value=res.total}catch{}finally{loading.value=false}}

onMounted(load)
</script>
<style scoped>.page{max-width:1100px}.page h2{margin-bottom:16px}.filters{display:flex;gap:12px;margin-bottom:12px}</style>
