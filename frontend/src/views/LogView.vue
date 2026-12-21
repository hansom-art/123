<template>
  <el-card shadow="never" class="page-card">
    <PageHeader title="操作日志" description="只增不改：状态变化由后端翻译中文，可按动作、对象、操作人与日期筛选" />
    <div class="toolbar">
      <el-input v-model="query.action" placeholder="动作（模糊）" clearable class="w150" />
      <el-select v-model="query.targetType" placeholder="对象类型" clearable class="w150">
        <el-option v-for="item in TARGET_TYPE_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-input v-model="query.operator" placeholder="操作人（模糊）" clearable class="w150" />
      <el-input-number
        v-model="query.targetId"
        :min="1"
        :controls="false"
        placeholder="对象 ID"
        class="w120"
      />
      <el-date-picker
        v-model="range"
        type="daterange"
        value-format="YYYY-MM-DD"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        class="w260"
      />
      <el-button type="primary" :loading="loading" @click="search">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="操作日志只增不改（R9）：状态变化由后端翻译成中文，非状态类动作状态列显示「—」"
      class="tip"
    />

    <SkeletonTable v-if="loading && rows.length === 0" :rows="6" :columns="6" />
    <el-table v-else-if="rows.length" :data="rows" v-loading="loading">
      <el-table-column label="时间" width="160">
        <template #default="{ row }"><span class="num">{{ formatDateTime(row.createdAt) }}</span></template>
      </el-table-column>
      <el-table-column prop="operatorName" label="操作人" width="110" />
      <el-table-column prop="action" label="动作" width="130" show-overflow-tooltip />
      <el-table-column label="对象" width="150">
        <template #default="{ row }">{{ targetTypeText(row.targetType) }} #{{ row.targetId }}</template>
      </el-table-column>
      <el-table-column label="状态变化" width="190">
        <template #default="{ row }">{{ statusChange(row) }}</template>
      </el-table-column>
      <el-table-column prop="opinion" label="意见 / 说明" min-width="240" show-overflow-tooltip />
    </el-table>
    <EmptyState
      v-else
      title="没有符合条件的日志"
      description="可调整动作、对象类型、操作人或日期范围后重试"
      action-text="清空筛选"
      @action="reset"
    />

    <el-pagination
      v-model:current-page="query.page"
      v-model:page-size="query.size"
      :total="total"
      :page-sizes="[10, 20, 50, 100]"
      layout="total, sizes, prev, pager, next"
      class="pager"
      @current-change="load"
      @size-change="handleSizeChange"
    />
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { pageLogs } from '@/api/log'
import { TARGET_TYPE_OPTIONS, targetTypeText } from '@/utils/dict'
import { formatDateTime } from '@/utils/format'
import PageHeader from '@/components/PageHeader.vue'
import EmptyState from '@/components/EmptyState.vue'
import SkeletonTable from '@/components/SkeletonTable.vue'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const range = ref([])
const query = reactive({
  page: 1,
  size: 10,
  action: '',
  targetType: '',
  operator: '',
  targetId: null
})

onMounted(load)

async function load() {
  loading.value = true
  try {
    const result = await pageLogs(buildParams())
    rows.value = result.records
    total.value = result.total
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

function buildParams() {
  const params = { page: query.page, size: query.size }
  if (query.action && query.action.trim()) params.action = query.action.trim()
  if (query.targetType) params.targetType = query.targetType
  if (query.operator && query.operator.trim()) params.operator = query.operator.trim()
  if (query.targetId) params.targetId = query.targetId
  if (range.value && range.value.length === 2) {
    params.startDate = range.value[0]
    params.endDate = range.value[1]
  }
  return params
}

function search() {
  query.page = 1
  load()
}

function reset() {
  query.page = 1
  query.action = ''
  query.targetType = ''
  query.operator = ''
  query.targetId = null
  range.value = []
  load()
}

function handleSizeChange() {
  query.page = 1
  load()
}

function statusChange(row) {
  if (row.beforeStatus === null && row.afterStatus === null) {
    return '—'
  }
  const before = row.beforeStatusText || (row.beforeStatus === null ? '—' : row.beforeStatus)
  const after = row.afterStatusText || (row.afterStatus === null ? '—' : row.afterStatus)
  return `${before} → ${after}`
}
</script>

<style scoped>
.page-card {
  border-radius: 10px;
}

.toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}

.w120 {
  width: 120px;
}

.w150 {
  width: 150px;
}

.w260 {
  width: 260px;
}

.tip {
  margin-bottom: 14px;
}

.pager {
  margin-top: 14px;
  justify-content: flex-end;
}
</style>
