<template>
  <el-card shadow="never" class="page-card">
    <div class="toolbar">
      <span class="muted">姓名全显、学号脱敏（如 ******2102）；公示期内可对本人申请提申诉</span>
      <div class="spacer" />
      <el-button @click="load">刷新</el-button>
    </div>

    <SkeletonTable v-if="loading && notices.length === 0" :rows="5" :columns="6" />
    <el-table v-else-if="notices.length" :data="notices" v-loading="loading">
      <el-table-column prop="projectName" label="评审项目" min-width="220" show-overflow-tooltip />
      <el-table-column label="开始日期" width="120">
        <template #default="{ row }"><span class="num">{{ formatDate(row.startDate) }}</span></template>
      </el-table-column>
      <el-table-column label="结束日期" width="120">
        <template #default="{ row }"><span class="num">{{ formatDate(row.endDate) }}</span></template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 0 ? 'warning' : 'success'" effect="light">{{ row.statusText }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="total" label="公示人数" width="90" />
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row)">查看公示</el-button>
        </template>
      </el-table-column>
    </el-table>
    <EmptyState
      v-else
      title="还没有公示"
      description="管理员发起公示后，公示批次会显示在这里，学生可在公示期内查看明细"
    />
  </el-card>

  <el-dialog v-model="detailVisible" title="公示明细（脱敏）" width="760px">
    <el-descriptions v-if="current" :column="2" border>
      <el-descriptions-item label="评审项目" :span="2">{{ current.projectName }}</el-descriptions-item>
      <el-descriptions-item label="公示期">{{ formatDateRange(current.startDate, current.endDate) }}</el-descriptions-item>
      <el-descriptions-item label="状态">{{ current.statusText }}</el-descriptions-item>
    </el-descriptions>
    <el-table :data="current ? current.items : []" size="small" class="detail-table">
      <el-table-column prop="realName" label="姓名" width="110" />
      <el-table-column prop="studentNo" label="学号" width="110" />
      <el-table-column prop="className" label="班级" width="120" />
      <el-table-column prop="finalLevelText" label="认定等级" width="100" />
      <el-table-column prop="statusText" label="申请状态" width="110" />
      <el-table-column label="操作" width="110">
        <template #default="{ row }">
          <el-button
            v-if="canObject(row)"
            link
            type="primary"
            @click="openObjection(row)"
          >
            提申诉
          </el-button>
          <span v-else class="muted">—</span>
        </template>
      </el-table-column>
    </el-table>
    <template #footer>
      <el-button @click="detailVisible = false">关闭</el-button>
      <el-button
        v-if="role === 3 && current"
        type="primary"
        :loading="exportingNotice"
        @click="handleExportNotice(current)"
      >
        导出公示名单
      </el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="objectionVisible" title="提交申诉" width="500px" @closed="objectionContent = ''">
    <el-form label-width="90px">
      <el-form-item label="评审项目">
        <span>{{ current ? current.projectName : '' }}</span>
      </el-form-item>
      <el-form-item label="申诉内容" required>
        <el-input
          v-model="objectionContent"
          type="textarea"
          :rows="4"
          maxlength="500"
          show-word-limit
          placeholder="请说明对公示结果的申诉理由"
        />
      </el-form-item>
    </el-form>
    <div class="hint">同一申请在公示期内只能有一条待处理申诉，处理结果可在「我的申请」中查看。</div>
    <template #footer>
      <el-button @click="objectionVisible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="handleObjection">提交</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { useUserStore } from '@/store/user'
import { exportNotice, listNotices } from '@/api/notice'
import { submitObjection } from '@/api/objection'
import { formatDate, formatDateRange } from '@/utils/format'
import { filenameFromResponse, saveBlob } from '@/utils/file'
import EmptyState from '@/components/EmptyState.vue'
import SkeletonTable from '@/components/SkeletonTable.vue'

const userStore = useUserStore()
const { role } = storeToRefs(userStore)

const notices = ref([])
const loading = ref(false)
const current = ref(null)
const detailVisible = ref(false)

const objectionVisible = ref(false)
const objectionContent = ref('')
const objectionTarget = ref(null)
const submitting = ref(false)

const isStudent = computed(() => role.value === 0)

onMounted(load)

async function load() {
  loading.value = true
  try {
    notices.value = await listNotices({})
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

function openDetail(row) {
  current.value = row
  detailVisible.value = true
}

const exportingNotice = ref(false)

async function handleExportNotice(row) {
  exportingNotice.value = true
  try {
    const response = await exportNotice(row.id)
    saveBlob(
      new Blob([response.data], {
        type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
      }),
      filenameFromResponse(response, `${row.projectName || '评审项目'}-公示名单.xlsx`)
    )
    ElMessage.success('导出成功')
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    exportingNotice.value = false
  }
}

function canObject(item) {
  return isStudent.value && item.mine && item.status === 3 && current.value && current.value.status === 0
}

function openObjection(item) {
  objectionTarget.value = item
  objectionContent.value = ''
  objectionVisible.value = true
}

async function handleObjection() {
  if (!objectionContent.value.trim()) {
    ElMessage.warning('申诉内容不能为空')
    return
  }
  submitting.value = true
  try {
    await submitObjection({
      applicationId: objectionTarget.value.applicationId,
      content: objectionContent.value.trim()
    })
    ElMessage.success('申诉已提交')
    objectionVisible.value = false
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.page-card {
  min-height: calc(100vh - 88px);
  border-radius: 10px;
}

.toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.spacer {
  flex: 1;
}

.muted {
  font-size: 13px;
  color: var(--app-text-3);
}

.hint {
  font-size: 12px;
  color: var(--app-text-3);
}

.detail-table {
  margin-top: 12px;
}
</style>
