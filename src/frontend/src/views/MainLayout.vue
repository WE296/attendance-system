<template>
  <el-container class="layout">
    <el-aside :width="isCollapse ? '64px' : '220px'" class="sidebar">
      <div class="logo" @click="$router.push('/dashboard')">
        <span v-if="!isCollapse">🏢 考勤请假系统</span>
        <span v-else>🏢</span>
      </div>
      <el-menu :default-active="activeMenu" :collapse="isCollapse" router background-color="#304156" text-color="#bfcbd9" active-text-color="#409eff">
        <el-menu-item index="/dashboard"><el-icon><DataAnalysis /></el-icon><span>首页仪表盘</span></el-menu-item>

        <el-sub-menu index="leave" v-if="role !== 'admin'">
          <template #title><el-icon><Document /></el-icon><span>我的申请</span></template>
          <el-menu-item index="/leaves/new"><el-icon><Plus /></el-icon><span>请假申请</span></el-menu-item>
          <el-menu-item index="/trips/new"><el-icon><Position /></el-icon><span>出差申请</span></el-menu-item>
          <el-menu-item index="/leaves"><el-icon><List /></el-icon><span>申请记录</span></el-menu-item>
        </el-sub-menu>

        <el-menu-item index="/remedy" v-if="role !== 'admin'">
          <el-icon><EditPen /></el-icon><span>补卡申请</span>
        </el-menu-item>
        <el-menu-item index="/attendance" v-if="role !== 'admin'">
          <el-icon><Calendar /></el-icon><span>我的考勤</span>
        </el-menu-item>

        <el-sub-menu index="approve" v-if="role === 'manager' || role === 'admin'">
          <template #title><el-icon><Checked /></el-icon><span>审批管理</span></template>
          <el-menu-item index="/approvals"><el-icon><List /></el-icon><span>待审批</span></el-menu-item>
          <el-menu-item index="/approvals/history"><el-icon><Clock /></el-icon><span>审批记录</span></el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="team" v-if="role === 'manager' || role === 'admin'">
          <template #title><el-icon><UserFilled /></el-icon><span>团队考勤</span></template>
          <el-menu-item index="/team/today"><el-icon><View /></el-icon><span>今日视图</span></el-menu-item>
          <el-menu-item index="/team/monthly"><el-icon><DataBoard /></el-icon><span>月度视图</span></el-menu-item>
        </el-sub-menu>

        <el-sub-menu index="admin" v-if="role === 'admin' || role === 'hr'">
          <template #title><el-icon><Setting /></el-icon><span>系统管理</span></template>
          <el-menu-item index="/admin/users"><el-icon><Avatar /></el-icon><span>用户管理</span></el-menu-item>
          <el-menu-item index="/admin/leave-types"><el-icon><EditPen /></el-icon><span>请假类型</span></el-menu-item>
          <el-menu-item index="/admin/holidays"><el-icon><Sunny /></el-icon><span>节假日配置</span></el-menu-item>
          <el-menu-item index="/admin/departments"><el-icon><Office /></el-icon><span>部门管理</span></el-menu-item>
          <el-menu-item index="/admin/reports"><el-icon><DataBoard /></el-icon><span>公司报表</span></el-menu-item>
          <el-menu-item index="/admin/anomalies"><el-icon><WarningFilled /></el-icon><span>考勤异常</span></el-menu-item>
          <el-menu-item index="/admin/audit-logs"><el-icon><Search /></el-icon><span>审计日志</span></el-menu-item>
        </el-sub-menu>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="topbar">
        <div class="topbar-left">
          <el-button text @click="isCollapse = !isCollapse">
            <el-icon :size="20"><Expand v-if="isCollapse" /><Fold v-else /></el-icon>
          </el-button>
        </div>
        <div class="topbar-right">
          <el-badge :value="unreadCount" :hidden="unreadCount === 0" :max="99" class="notif-badge">
            <el-button text @click="showNotifications = true"><el-icon :size="18"><Bell /></el-icon></el-button>
          </el-badge>
          <el-dropdown @command="handleCommand">
            <span class="user-info">{{ realName }} <el-icon><ArrowDown /></el-icon></span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人信息</el-dropdown-item>
                <el-dropdown-item command="password">修改密码</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="main-content">
        <router-view />
      </el-main>
    </el-container>

    <!-- 通知弹窗 -->
    <el-drawer v-model="showNotifications" title="消息通知" size="400px">
      <NotificationPanel @update-count="fetchUnread" />
    </el-drawer>
  </el-container>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { getUnreadCount } from '@/api/index'
import NotificationPanel from '@/components/NotificationPanel.vue'

const route = useRoute()
const router = useRouter()
const isCollapse = ref(false)
const showNotifications = ref(false)
const unreadCount = ref(0)
const role = localStorage.getItem('role') || 'employee'
const realName = localStorage.getItem('realName') || '用户'

const activeMenu = computed(() => route.path)

const fetchUnread = async () => {
  try { unreadCount.value = await getUnreadCount() } catch { /* ignore */ }
}

const handleCommand = (cmd) => {
  if (cmd === 'logout') {
    ElMessageBox.confirm('确定要退出登录吗？', '提示', { type: 'warning' }).then(() => {
      localStorage.clear()
      router.push('/login')
    }).catch(() => {})
  } else if (cmd === 'profile') {
    router.push('/profile')
  } else if (cmd === 'password') {
    router.push('/password')
  }
}

onMounted(() => {
  fetchUnread()
  setInterval(fetchUnread, 30000) // 30秒刷新一次未读数
  window.addEventListener('open-notifications', () => { showNotifications.value = true })
})
</script>

<style scoped>
.layout { height: 100vh; }
.sidebar { background: #304156; overflow-y: auto; transition: width 0.3s; }
.logo { height: 60px; display: flex; align-items: center; justify-content: center; color: #fff; font-size: 16px; font-weight: bold; cursor: pointer; border-bottom: 1px solid rgba(255,255,255,0.1); }
.topbar { display: flex; align-items: center; justify-content: space-between; background: #fff; border-bottom: 1px solid #e4e7ed; padding: 0 20px; }
.topbar-left, .topbar-right { display: flex; align-items: center; gap: 12px; }
.user-info { cursor: pointer; display: flex; align-items: center; gap: 4px; font-size: 14px; color: #606266; }
.notif-badge { margin-right: 8px; }
.main-content { background: #f0f2f5; overflow-y: auto; }
</style>
