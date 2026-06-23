<template>
  <div class="notif-panel">
    <div class="notif-actions">
      <el-button size="small" text @click="markAll">全部已读</el-button>
    </div>
    <div v-if="list.length === 0" class="empty">暂无通知</div>
    <div v-for="item in list" :key="item.id" class="notif-item" :class="{ unread: !item.isRead }" @click="readIt(item)">
      <div class="notif-title">{{ item.title }}</div>
      <div class="notif-content">{{ item.content }}</div>
      <div class="notif-time">{{ item.createdAt }}</div>
    </div>
    <el-pagination v-if="total > 10" layout="prev,next" :total="total" :page-size="10" v-model:current-page="page" @current-change="load" small />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getNotifications, markRead, markAllRead } from '@/api/index'

const emit = defineEmits(['updateCount'])
const list = ref([])
const page = ref(1)
const total = ref(0)

const load = async () => {
  try {
    const res = await getNotifications({ page: page.value, size: 10 })
    list.value = res.records
    total.value = res.total
  } catch { /* ignore */ }
}

const readIt = async (item) => {
  if (!item.isRead) {
    try { await markRead(item.id); item.isRead = 1; emit('updateCount') } catch { /* ignore */ }
  }
}

const markAll = async () => {
  try { await markAllRead(); list.value.forEach(i => i.isRead = 1); emit('updateCount') } catch { /* ignore */ }
}

onMounted(load)
</script>

<style scoped>
.notif-panel { padding: 0; }
.notif-actions { text-align: right; margin-bottom: 8px; }
.notif-item { padding: 12px; border-bottom: 1px solid #ebeef5; cursor: pointer; border-radius: 4px; }
.notif-item.unread { background: #ecf5ff; }
.notif-title { font-weight: 600; font-size: 14px; color: #303133; }
.notif-content { font-size: 13px; color: #606266; margin: 4px 0; }
.notif-time { font-size: 12px; color: #c0c4cc; }
.empty { text-align: center; padding: 40px; color: #909399; }
</style>
