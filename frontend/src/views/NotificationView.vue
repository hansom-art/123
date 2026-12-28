<template>
  <div class="notification-page">
    <el-card shadow="never" class="page-card">
      <PageHeader title="消息中心" description="站内消息提醒：申请审核、公示开始/结束、申诉提交与处理结果" />
      <FilterBar>
        <el-radio-group v-model="onlyUnread" @change="handleFilterChange">
          <el-radio-button :value="false">全部</el-radio-button>
          <el-radio-button :value="true">未读</el-radio-button>
        </el-radio-group>
        <el-button :loading="loading" @click="load">刷新</el-button>
        <el-button type="primary" plain :disabled="unreadTotal === 0" :loading="markingAll" @click="handleMarkAll">
          全部标为已读
        </el-button>
        <span class="muted">共 {{ total }} 条，未读 {{ unreadTotal }} 条</span>
      </FilterBar>

      <SkeletonTable v-if="loading && list.length === 0" :rows="5" :columns="3" />
      <div v-else-if="list.length" class="notice-list">
        <div
          v-for="item in list"
          :key="item.id"
          class="notice-item"
          :class="{ unread: item.readFlag === 0, clickable: !!item.bizType }"
          @click="handleOpen(item)"
        >
          <span class="dot" :class="{ active: item.readFlag === 0 }" aria-hidden="true" />
          <div class="notice-main">
            <div class="notice-head">
              <span class="notice-title">{{ item.title }}</span>
              <span class="notice-time num">{{ formatDateTime(item.createdAt) }}</span>
            </div>
            <div class="notice-content">{{ item.content }}</div>
          </div>
          <div class="notice-actions">
            <el-button v-if="item.readFlag === 0" link type="primary" @click.stop="handleRead(item)">
              标为已读
            </el-button>
            <span v-else class="muted">已读</span>
          </div>
        </div>
      </div>
      <EmptyState
        v-else
        :title="onlyUnread ? '没有未读消息' : '暂无消息'"
        :description="onlyUnread ? '所有消息都已读，可切换到「全部」查看历史消息' : '审核结果、公示与申诉处理提醒会显示在这里'"
        :action-text="onlyUnread ? '查看全部' : ''"
        @action="showAll"
      />
      <el-pagination
        v-if="total > pageSize"
        v-model:current-page="page"
        v-model:page-size="pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        class="pager"
        @current-change="load"
        @size-change="handleFilterChange"
      />
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import { useUserStore } from '@/store/user'
import {
  getUnreadCount,
  listNotifications,
  markAllNotificationsRead,
  markNotificationRead
} from '@/api/notification'
import { formatDateTime } from '@/utils/format'
import PageHeader from '@/components/PageHeader.vue'
import FilterBar from '@/components/FilterBar.vue'
import SkeletonTable from '@/components/SkeletonTable.vue'
import EmptyState from '@/components/EmptyState.vue'

const router = useRouter()
const { role } = storeToRefs(useUserStore())

const onlyUnread = ref(false)
const list = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const unreadTotal = ref(0)
const loading = ref(false)
const markingAll = ref(false)

onMounted(load)

function handleFilterChange() {
  page.value = 1
  load()
}

async function load() {
  loading.value = true
  try {
    const data = await listNotifications({
      onlyUnread: onlyUnread.value ? 1 : 0,
      page: page.value,
      size: pageSize.value
    })
    list.value = data.records || []
    total.value = data.total || 0
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
  await refreshUnread()
}

async function refreshUnread() {
  try {
    const data = await getUnreadCount()
    unreadTotal.value = data && typeof data.count === 'number' ? data.count : 0
  } catch (e) {
    unreadTotal.value = 0
  }
}

function showAll() {
  onlyUnread.value = false
  page.value = 1
  load()
}

async function handleRead(item) {
  if (item.readFlag === 1) return
  try {
    await markNotificationRead(item.id)
    item.readFlag = 1
    await refreshUnread()
    if (onlyUnread.value) {
      await load()
    }
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function handleMarkAll() {
  markingAll.value = true
  try {
    await markAllNotificationsRead()
    ElMessage.success('已全部标为已读')
    page.value = 1
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    markingAll.value = false
  }
}

function targetRoute(item) {
  if (item.bizType === 'NOTICE') return '/publicity'
  if (item.bizType === 'OBJECTION') return role.value === 2 ? '/notices' : '/publicity'
  if (item.bizType === 'APPLICATION') return role.value === 0 ? '/applications' : '/application-query'
  return ''
}

async function handleOpen(item) {
  const path = targetRoute(item)
  if (!path) return
  if (item.readFlag === 0) {
    try {
      await markNotificationRead(item.id)
      item.readFlag = 1
    } catch (e) {
      // 标记失败不阻断跳转
    }
  }
  router.push(path)
}
</script>

<style scoped>
.page-card {
  border-radius: var(--app-radius-m);
}

.muted {
  font-size: 13px;
  color: var(--app-text-3);
}

.notice-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.notice-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 14px 16px;
  border: 1px solid var(--app-border-light);
  border-radius: var(--app-radius-s);
  background: var(--app-surface);
}

.notice-item.unread {
  background: var(--app-primary-weak);
  border-color: color-mix(in srgb, var(--app-primary) 32%, var(--app-surface));
}

.notice-item.clickable {
  cursor: pointer;
}

.dot {
  width: 8px;
  height: 8px;
  margin-top: 6px;
  border-radius: 50%;
  background: var(--app-border);
  flex-shrink: 0;
}

.dot.active {
  background: var(--app-primary);
}

.notice-main {
  flex: 1;
  min-width: 0;
}

.notice-head {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  justify-content: space-between;
  gap: 8px;
}

.notice-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--app-text);
}

.notice-time {
  font-size: 12px;
  color: var(--app-text-3);
  white-space: nowrap;
}

.notice-content {
  margin-top: 6px;
  font-size: 13px;
  line-height: 1.6;
  color: var(--app-text-2);
  word-break: break-word;
}

.notice-actions {
  flex-shrink: 0;
  font-size: 13px;
}

.pager {
  margin-top: 16px;
  justify-content: flex-end;
}

@media (max-width: 640px) {
  .notice-item {
    flex-wrap: wrap;
  }

  .notice-actions {
    width: 100%;
    text-align: right;
  }
}
</style>
