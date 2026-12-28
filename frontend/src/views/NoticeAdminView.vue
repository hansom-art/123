<template>
  <el-card shadow="never" class="page-card">
    <div class="toolbar">
      <span class="muted">
        {{ isCounselor
          ? '仅显示本系学生提交的申诉，可在此维持原判或改判'
          : '公示天数按项目配置（默认 5 个工作日），期间学生可提申诉' }}
      </span>
      <div class="spacer" />
      <el-button @click="loadAll">刷新</el-button>
      <el-button v-if="isAdmin" type="primary" @click="openCreate">发起公示</el-button>
    </div>

    <template v-if="isAdmin">
    <div class="section-title">公示批次</div>
    <SkeletonTable v-if="loadingNotice && notices.length === 0" :rows="4" :columns="6" />
    <el-table v-else-if="notices.length" :data="notices" v-loading="loadingNotice">
      <el-table-column prop="projectName" label="评审项目" min-width="180" show-overflow-tooltip />
      <el-table-column label="开始日期" width="120">
        <template #default="{ row }"><span class="num">{{ formatDate(row.startDate) }}</span></template>
      </el-table-column>
      <el-table-column label="结束日期（按项目公示天数）" width="190">
        <template #default="{ row }"><span class="num">{{ formatDate(row.endDate) }}</span></template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 0 ? 'warning' : 'success'" effect="light">{{ row.statusText }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="total" label="公示人数" width="90" />
      <el-table-column label="操作" width="180">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row)">查看明细</el-button>
          <el-button v-if="row.status === 0" link type="warning" @click="handleClose(row)">结束公示</el-button>
        </template>
      </el-table-column>
    </el-table>
    <EmptyState
      v-else
      title="还没有公示批次"
      description="选择项目发起公示后，批次会显示在这里；公示期间可查看明细并处理申诉"
    />
    </template>

    <template v-if="isCounselor">
    <div class="section-title">申诉处理</div>
    <div class="toolbar">
      <el-select v-model="objectionStatus" placeholder="全部状态" clearable class="filter" @change="loadObjections">
        <el-option :value="0" label="待处理" />
        <el-option :value="1" label="维持原判" />
        <el-option :value="2" label="改判" />
      </el-select>
    </div>
    <SkeletonTable v-if="loadingObjection && objections.length === 0" :rows="4" :columns="8" />
    <el-table v-else-if="objections.length" :data="objections" v-loading="loadingObjection">
      <el-table-column prop="realName" label="学生" width="90" />
      <el-table-column prop="studentNo" label="学号" width="130" />
      <el-table-column prop="className" label="班级" width="110" />
      <el-table-column prop="projectName" label="评审项目" min-width="160" show-overflow-tooltip />
      <el-table-column prop="content" label="申诉内容" min-width="200" show-overflow-tooltip />
      <el-table-column label="状态" width="95">
        <template #default="{ row }">
          <el-tag :type="objectionType(row.status)" effect="light">{{ row.statusText }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="handleOpinion" label="处理意见" min-width="160" show-overflow-tooltip />
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button v-if="row.status === 0" link type="primary" @click="openHandle(row)">处理</el-button>
          <span v-else class="muted">已处理</span>
        </template>
      </el-table-column>
    </el-table>
    <EmptyState v-else title="没有申诉记录" description="公示期内学生提交的申诉会显示在这里，可在此维持原判或改判" />
    </template>
  </el-card>

  <el-dialog v-if="isAdmin" v-model="createVisible" title="发起公示" width="520px" @closed="resetCreate">
    <el-form label-width="110px">
      <el-form-item label="评审项目" required>
        <el-select v-model="createForm.projectId" placeholder="请选择项目" class="full">
          <el-option
            v-for="item in projects"
            :key="item.id"
            :label="item.needPublicity === 0 ? `${item.name}（不公示）` : item.name"
            :value="item.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="开始日期">
        <el-date-picker
          v-model="createForm.startDate"
          type="date"
          value-format="YYYY-MM-DD"
          placeholder="默认今天"
          class="full"
        />
      </el-form-item>
    </el-form>
    <div v-if="selectedCreateProject && selectedCreateProject.needPublicity === 0" class="hint danger">
      该项目设置为不需要公示，审核通过后直接生效，不能发起公示。
    </div>
    <div v-else class="hint">
      结束后日期自动按 {{ selectedCreateProject?.publicityDays || 5 }} 个工作日计算；发起后项目内全部「已通过」申请转为「公示中」。
    </div>
    <template #footer>
      <el-button @click="createVisible = false">取消</el-button>
      <el-button
        type="primary"
        :loading="creating"
        :disabled="!createForm.projectId || (selectedCreateProject && selectedCreateProject.needPublicity === 0)"
        @click="handleCreate"
      >
        确认发起
      </el-button>
    </template>
  </el-dialog>

  <el-dialog v-if="isAdmin" v-model="detailVisible" title="公示明细（脱敏）" width="720px">
    <el-descriptions v-if="detail" :column="2" border>
      <el-descriptions-item label="评审项目" :span="2">{{ detail.projectName }}</el-descriptions-item>
      <el-descriptions-item label="开始日期">{{ formatDate(detail.startDate) }}</el-descriptions-item>
      <el-descriptions-item label="结束日期">{{ formatDate(detail.endDate) }}</el-descriptions-item>
      <el-descriptions-item label="状态">{{ detail.statusText }}</el-descriptions-item>
      <el-descriptions-item label="公示人数">{{ detail.total }}</el-descriptions-item>
    </el-descriptions>
    <el-table :data="detail ? detail.items : []" border size="small" class="detail-table">
      <el-table-column prop="realName" label="姓名" width="110" />
      <el-table-column prop="studentNo" label="学号" width="110" />
      <el-table-column prop="className" label="班级" width="120" />
      <el-table-column prop="finalLevelText" label="认定等级" width="100" />
      <el-table-column prop="statusText" label="申请状态" width="110" />
    </el-table>
    <template #footer>
      <el-button @click="detailVisible = false">关闭</el-button>
      <el-button
        v-if="detail"
        type="primary"
        :loading="exportingNotice"
        @click="handleExportNotice(detail)"
      >
        导出公示名单
      </el-button>
    </template>
  </el-dialog>

  <el-dialog v-if="isCounselor" v-model="handleVisible" title="处理申诉" width="520px" @closed="resetHandle">
    <el-descriptions v-if="handleTarget.id" :column="1" border class="handle-info">
      <el-descriptions-item label="学生">
        {{ handleTarget.realName }}（{{ handleTarget.className }}）
      </el-descriptions-item>
      <el-descriptions-item label="申诉内容">{{ handleTarget.content }}</el-descriptions-item>
    </el-descriptions>
    <el-form label-width="90px">
      <el-form-item label="处理结果" required>
        <el-radio-group v-model="handleForm.result">
          <el-radio :value="1">维持原判</el-radio>
          <el-radio :value="2">改判</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="处理意见" required>
        <el-input
          v-model="handleForm.opinion"
          type="textarea"
          :rows="3"
          maxlength="500"
          show-word-limit
          placeholder="维持或改判的理由"
        />
      </el-form-item>
    </el-form>
    <div v-if="handleForm.result === 2" class="hint danger">
      改判将把该申请置为「已驳回」并回退 1 个已用名额，学生可修改后重新提交。
    </div>
    <template #footer>
      <el-button @click="handleVisible = false">取消</el-button>
      <el-button type="primary" :loading="handling" @click="handleSubmit">确认处理</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { useUserStore } from '@/store/user'
import { listProjects } from '@/api/project'
import { closeNotice, createNotice, exportNotice, listNotices } from '@/api/notice'
import { handleObjection, listObjections } from '@/api/objection'
import { formatDate } from '@/utils/format'
import { filenameFromResponse, saveBlob } from '@/utils/file'
import EmptyState from '@/components/EmptyState.vue'
import SkeletonTable from '@/components/SkeletonTable.vue'

const userStore = useUserStore()
const { role } = storeToRefs(userStore)
const isAdmin = computed(() => role.value === 3)
const isCounselor = computed(() => role.value === 2)

const notices = ref([])
const objections = ref([])
const projects = ref([])
const loadingNotice = ref(false)
const loadingObjection = ref(false)
const objectionStatus = ref(null)

const createVisible = ref(false)
const creating = ref(false)
const createForm = reactive({ projectId: null, startDate: null })
const selectedCreateProject = computed(() =>
  projects.value.find((item) => item.id === createForm.projectId) || null
)

const detailVisible = ref(false)
const detail = ref(null)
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

const handleVisible = ref(false)
const handling = ref(false)
const handleTarget = reactive({ id: null, realName: '', className: '', content: '' })
const handleForm = reactive({ result: 1, opinion: '' })

onMounted(async () => {
  if (isAdmin.value) {
    try {
      projects.value = await listProjects({})
    } catch (e) {
      ElMessage.error(e.message)
    }
    await loadNotices()
  } else if (isCounselor.value) {
    await loadObjections()
  }
})

async function loadAll() {
  if (isAdmin.value) {
    await loadNotices()
  } else if (isCounselor.value) {
    await loadObjections()
  }
}

async function loadNotices() {
  loadingNotice.value = true
  try {
    notices.value = await listNotices({})
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loadingNotice.value = false
  }
}

async function loadObjections() {
  loadingObjection.value = true
  try {
    objections.value = await listObjections({ status: objectionStatus.value ?? undefined })
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loadingObjection.value = false
  }
}

function openCreate() {
  createForm.projectId = null
  createForm.startDate = null
  createVisible.value = true
}

function resetCreate() {
  createForm.projectId = null
  createForm.startDate = null
}

async function handleCreate() {
  if (!createForm.projectId) {
    ElMessage.warning('请选择评审项目')
    return
  }
  if (selectedCreateProject.value && selectedCreateProject.value.needPublicity === 0) {
    ElMessage.warning('该项目不需要公示')
    return
  }
  creating.value = true
  try {
    await createNotice({
      projectId: createForm.projectId,
      startDate: createForm.startDate || undefined
    })
    ElMessage.success('公示已发起')
    createVisible.value = false
    await loadNotices()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    creating.value = false
  }
}

function openDetail(row) {
  detail.value = row
  detailVisible.value = true
}

async function handleClose(row) {
  try {
    await ElMessageBox.confirm(
      `确定结束「${row.projectName}」的公示吗？结束后公示中的申请将转为「已通过」，公示中通过的建档申请会写入认定结果。`,
      '结束公示',
      { type: 'warning', confirmButtonText: '确认结束', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  try {
    await closeNotice(row.id)
    ElMessage.success('公示已结束')
    await loadAll()
  } catch (e) {
    ElMessage.error(e.message)
  }
}

function openHandle(row) {
  handleTarget.id = row.id
  handleTarget.realName = row.realName
  handleTarget.className = row.className
  handleTarget.content = row.content
  handleForm.result = 1
  handleForm.opinion = ''
  handleVisible.value = true
}

function resetHandle() {
  handleTarget.id = null
  handleForm.result = 1
  handleForm.opinion = ''
}

async function handleSubmit() {
  if (!handleForm.opinion.trim()) {
    ElMessage.warning('处理意见不能为空')
    return
  }
  if (handleForm.result === 2) {
    try {
      await ElMessageBox.confirm(
        '改判会把该申请置为「已驳回」并回退 1 个已用名额，学生可修改后重新提交。',
        '申诉改判',
        { type: 'warning', confirmButtonText: '确认改判', cancelButtonText: '取消' }
      )
    } catch (e) {
      return
    }
  }
  handling.value = true
  try {
    await handleObjection(handleTarget.id, {
      result: handleForm.result,
      opinion: handleForm.opinion.trim()
    })
    ElMessage.success(handleForm.result === 2 ? '已改判并回退名额' : '已维持原判')
    handleVisible.value = false
    await loadAll()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    handling.value = false
  }
}

function objectionType(status) {
  return { 0: 'warning', 1: 'info', 2: 'danger' }[status] || 'info'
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

.section-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--app-text);
  margin: 16px 0 10px;
}

.filter {
  width: 150px;
}

.muted {
  font-size: 13px;
  color: var(--app-text-3);
}

.hint {
  font-size: 12px;
  color: var(--app-text-3);
  margin-top: 4px;
}

.danger {
  color: var(--app-danger);
}

.full {
  width: 100%;
}

.detail-table,
.handle-info {
  margin-top: 12px;
}
</style>
