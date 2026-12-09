<template>
  <el-container class="layout">
    <el-aside width="210px" class="aside">
      <div class="brand">奖助学金评审</div>
      <el-menu :default-active="activeMenu" router class="menu">
        <el-menu-item index="/home">首页</el-menu-item>
        <el-menu-item v-if="role === 3" index="/org">组织架构</el-menu-item>
        <el-menu-item v-if="role === 3" index="/projects">评审项目</el-menu-item>
        <el-menu-item v-if="role === 3" index="/quotas">名额下达</el-menu-item>
        <el-menu-item v-if="role === 0" index="/applications">我的申请</el-menu-item>
        <el-menu-item v-if="role === 3" index="/notices">公示管理</el-menu-item>
        <el-menu-item index="/publicity">公示公告</el-menu-item>
        <el-menu-item v-if="role === 2 || role === 3" index="/application-query">
          申请查询
        </el-menu-item>
        <el-menu-item v-if="role === 2 || role === 3" index="/stats">统计看板</el-menu-item>
        <el-menu-item v-if="role === 3" index="/logs">操作日志</el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header height="56px" class="header">
        <span class="page-title">{{ route.meta.title }}</span>
        <div class="user-area">
          <el-tag size="small" effect="light">{{ roleText }}</el-tag>
          <span class="name">{{ realName }}</span>
          <el-button link type="danger" @click="handleLogout">退出登录</el-button>
        </div>
      </el-header>

      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { storeToRefs } from 'pinia'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const { realName, role, roleText } = storeToRefs(userStore)

const activeMenu = computed(() => route.path)

onMounted(async () => {
  try {
    // 校验 token 并补齐班级等信息；401 由 axios 拦截器统一跳登录页
    await userStore.fetchCurrentUser()
  } catch (e) {
    // 拦截器已处理提示
  }
})

function handleLogout() {
  userStore.logout()
  router.replace('/login')
}
</script>

<style scoped>
.layout {
  height: 100vh;
}

.aside {
  background: #1f2d3d;
  display: flex;
  flex-direction: column;
}

.brand {
  height: 56px;
  line-height: 56px;
  text-align: center;
  color: #fff;
  font-size: 16px;
  letter-spacing: 1px;
  background: #18222c;
}

.menu {
  border-right: none;
  background: transparent;
  flex: 1;
}

.menu :deep(.el-menu-item) {
  color: #c0c4cc;
}

.menu :deep(.el-menu-item:hover) {
  background: #263445;
  color: #fff;
}

.menu :deep(.el-menu-item.is-active) {
  background: #409eff;
  color: #fff;
}

.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
}

.page-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.user-area {
  display: flex;
  align-items: center;
  gap: 12px;
}

.name {
  font-size: 14px;
  color: #606266;
}

.main {
  background: #f5f7fa;
  padding: 16px;
}
</style>
