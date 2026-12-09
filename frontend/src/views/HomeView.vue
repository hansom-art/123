<template>
  <div class="home">
    <el-card shadow="never" class="welcome-card">
      <div class="welcome-header">
        <h2 class="welcome">欢迎，{{ realName || '同学' }}</h2>
        <el-tag effect="light">{{ roleText }}</el-tag>
      </div>
      <p class="tip">{{ roleTip }}</p>
      <div class="actions">
        <el-button v-if="role === 3" type="primary" @click="go('/projects')">评审项目</el-button>
        <el-button v-if="role === 3" @click="go('/quotas')">名额下达</el-button>
        <el-button v-if="role === 0" type="primary" @click="go('/applications')">我的申请</el-button>
        <el-button v-if="role === 2 || role === 3" @click="go('/application-query')">
          申请查询
        </el-button>
      </div>
    </el-card>

    <el-card shadow="never" class="info-card">
      <template #header>
        <span class="card-title">本阶段已开放的功能</span>
      </template>
      <ul class="list">
        <li>评审项目：管理员新建项目、设置申请起止时间，未开始状态才能修改</li>
        <li>名额下达：管理员按班级手填人数，系统按人数占比取整并补足余数</li>
        <li>学生申请：申请期内提交、修改、撤回，同一项目不能重复提交</li>
        <li>申请查询：管理员看全部，辅导员看本系</li>
      </ul>
      <p class="note">公示、异议、导出、统计看板与操作日志已开放，具体入口按角色显示。</p>
    </el-card>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { storeToRefs } from 'pinia'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'

const router = useRouter()
const userStore = useUserStore()
const { realName, role, roleText, className } = storeToRefs(userStore)

const roleTip = computed(() => {
  if (role.value === 0) {
    return className.value ? `所属班级：${className.value}` : '账号缺少班级信息，请联系管理员'
  }
  if (role.value === 2) {
    return `辅导员 · ${className.value || '未分配班级'}（只能查看本班申请）`
  }
  if (role.value === 3) {
    return '院系管理员：可维护评审项目、下达名额、查看全部申请'
  }
  return ''
})

function go(path) {
  router.push(path)
}
</script>

<style scoped>
.home {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.welcome-card,
.info-card {
  border-radius: 10px;
}

.welcome-header {
  display: flex;
  align-items: center;
  gap: 12px;
}

.welcome {
  margin: 0;
  font-size: 22px;
  color: #303133;
}

.tip {
  margin: 12px 0 20px;
  font-size: 14px;
  color: #909399;
}

.actions {
  display: flex;
  gap: 12px;
}

.card-title {
  font-size: 15px;
  font-weight: 600;
}

.list {
  margin: 0;
  padding-left: 18px;
  line-height: 2;
  font-size: 14px;
  color: #606266;
}

.note {
  margin: 12px 0 0;
  font-size: 13px;
  color: #c0c4cc;
}
</style>
