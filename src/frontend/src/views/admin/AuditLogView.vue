<template>
  <div class="page">
    <h2>📋 审计日志</h2>
    <el-card shadow="hover">
      <div class="filters">
        <el-input v-model="filterUserId" placeholder="操作人ID" clearable style="width:140px" @change="load" />
        <el-input v-model="filterAction" placeholder="操作类型" clearable style="width:200px" @change="load" />
      </div>
      <el-table :data="list" stripe v-loading="loading">
        <el-table-column prop="username" label="操作人" width="120" />
        <el-table-column prop="action" label="操作类型" width="240" />
        <el-table-column prop="targetType" label="目标类型" width="120" />
        <el-table-column prop="targetId" label="目标ID" width="80" />
        <el-table-column prop="ipAddress" label="IP地址" width="140" />
        <el-table-column prop="createdAt" label="操作时间" width="170" />
      </el-table>
      <el-pagination v-if="total>0" style="margin-top:16px;justify-content:flex-end" layout="total,prev,pager,next" :total="total" :page-size="20" v-model:current-page="page" @current-change="load" />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getAuditLogs } from '@/api/index'

const list=ref([]);const loading=ref(false);const page=ref(1);const total=ref(0)
const filterUserId=ref(null);const filterAction=ref(null)

const load=async()=>{loading.value=true;try{const res=await getAuditLogs({page:page.value,size:20,userId:filterUserId.value||undefined,action:filterAction.value||undefined});list.value=res.records;total.value=res.total}catch{}finally{loading.value=false}}

onMounted(load)
</script>
<style scoped>.page{max-width:1100px}.page h2{margin-bottom:16px}.filters{display:flex;gap:12px;margin-bottom:12px}</style>
