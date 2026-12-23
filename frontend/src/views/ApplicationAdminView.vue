<template>
  <el-card shadow="never" class="page-card">
    <PageHeader
      title="申请查询"
      description="辅导员：审核本系申请；管理员：查看全院申请并按项目导出"
    />
    <FilterBar class="toolbar">
      <el-select v-model="query.projectId" placeholder="全部项目" clearable class="filter-wide">
        <el-option v-for="item in projects" :key="item.id" :label="item.name" :value="item.id" />
      </el-select>
      <el-select v-model="query.status" placeholder="全部状态" clearable class="filter">
        <el-option
          v-for="item in APPLICATION_STATUS_OPTIONS"
          :key="item.value"
          :label="item.label"
          :value="item.value"
        />
      </el-select>
      <el-input
        v-if="role === 3"
        v-model="query.className"
        placeholder="班级，如 计算机24-3"
        clearable
        class="filter-wide"
      />
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="handleReset">重置</el-button>
      <el-button
        v-if="role === 3"
        type="success"
        :disabled="!query.projectId"
        :loading="exporting"
        title="按当前项目、状态、班级筛选条件导出 Excel"
        @click="handleExport"
      >
        导出当前筛选
      </el-button>
      <template v-if="role === 2 && selection.length">
        <el-button type="success" :loading="batchLoading" @click="handleBatchApprove">
          批量通过（{{ selection.length }}）
        </el-button>
        <el-button type="danger" :loading="batchLoading" @click="handleBatchReject">
          批量驳回
        </el-button>
      </template>
    </FilterBar>

    <SkeletonTable v-if="loading && records.length === 0" :rows="6" :columns="8" />
    <EmptyState
      v-else-if="!loading && records.length === 0"
      title="没有符合条件的申请"
      description="当前筛选条件下没有申请记录，可调整条件或清空筛选后重试"
      action-text="清空筛选"
      @action="handleReset"
    />
    <el-table
      v-else
      :data="records"
      v-loading="loading"
      @selection-change="handleSelectionChange"
    >
      <el-table-column v-if="role === 2" type="selection" width="42" :selectable="canSelect" />
      <el-table-column prop="realName" label="姓名" width="72" show-overflow-tooltip />
      <el-table-column prop="studentNo" label="学号" width="106" />
      <el-table-column prop="className" label="班级" width="82" show-overflow-tooltip />
      <el-table-column prop="projectName" label="评审项目" min-width="110" show-overflow-tooltip />
      <el-table-column label="状态" width="76">
        <template #default="{ row }">
          <el-tag :type="applicationStatusType(row.status)" effect="light">{{ row.statusText }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="绩点/排名" width="92">
        <template #default="{ row }">
          <span class="num">{{ row.gpa ?? '—' }} / {{ row.rankNo ?? '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="difficultyText" label="诉求等级" width="80" />
      <el-table-column label="认定等级" width="88">
        <template #default="{ row }">
          <span v-if="row.finalLevel >= 1">{{ row.finalLevelText }}</span>
          <span v-else class="muted">—</span>
        </template>
      </el-table-column>
      <el-table-column label="机器预审" width="96">
        <template #default="{ row }">
          <span v-if="row.projectType === 1" class="muted">—</span>
          <el-tag v-else :type="autoReviewTagType(row.autoReviewStatus)" effect="light">
            {{ row.autoReviewStatusText || '未预审' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="提交时间" width="136">
        <template #default="{ row }">
          <span class="num">{{ formatDateTime(row.createdAt) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" :width="role === 2 ? 140 : 78">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          <el-button v-if="role === 2 && row.status === 0" link type="warning" @click="handleStartReview(row)">
            开始审核
          </el-button>
          <template v-if="role === 2 && row.status === 2">
            <el-button link type="success" @click="handleApprove(row)">通过</el-button>
            <el-button link type="danger" @click="openReject(row)">驳回</el-button>
          </template>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-model:current-page="query.page"
      v-model:page-size="query.size"
      :total="total"
      :page-sizes="[10, 20, 50]"
      layout="total, sizes, prev, pager, next"
      class="pager"
      @current-change="load"
      @size-change="handleSearch"
    />
  </el-card>

  <el-dialog v-model="detailVisible" title="申请详情" width="620px">
    <el-descriptions v-if="detail" :column="2" border>
      <el-descriptions-item label="姓名">{{ detail.realName }}</el-descriptions-item>
      <el-descriptions-item label="学号">{{ detail.studentNo }}</el-descriptions-item>
      <el-descriptions-item label="班级">{{ detail.className }}</el-descriptions-item>
      <el-descriptions-item label="状态">{{ detail.statusText }}</el-descriptions-item>
      <el-descriptions-item label="评审项目" :span="2">{{ detail.projectName }}</el-descriptions-item>
      <el-descriptions-item label="绩点">{{ detail.gpa }}</el-descriptions-item>
      <el-descriptions-item label="排名">{{ detail.rankNo }}</el-descriptions-item>
      <el-descriptions-item label="诉求等级">{{ detail.difficultyText }}</el-descriptions-item>
      <el-descriptions-item label="认定等级">
        {{ detail.finalLevelText || '—' }}
      </el-descriptions-item>
      <el-descriptions-item label="机器预审">
        <span v-if="detail.projectType === 1" class="muted">不适用（建档）</span>
        <el-tag v-else :type="autoReviewTagType(detail.autoReviewStatus)" effect="light">
          {{ detail.autoReviewStatusText || '未预审' }}
        </el-tag>
      </el-descriptions-item>
      <el-descriptions-item v-if="detail.autoReviewReason" label="预审原因" :span="2">
        {{ detail.autoReviewReason }}
      </el-descriptions-item>
      <el-descriptions-item label="提交时间" :span="2">{{ formatDateTime(detail.createdAt) }}</el-descriptions-item>
      <el-descriptions-item label="申请理由" :span="2">{{ detail.reason }}</el-descriptions-item>
      <el-descriptions-item
        v-for="item in detail.formValues || []"
        :key="item.code"
        :label="item.label"
      >
        <span class="form-value">{{ item.value }}</span>
      </el-descriptions-item>
      <el-descriptions-item label="证明材料" :span="2">
        <template v-if="detail.materialPaths && detail.materialPaths.length">
          <el-button
            v-for="(path, index) in detail.materialPaths"
            :key="path"
            link
            type="primary"
            @click="handleDownload(detail, index)"
          >
            材料{{ index + 1 }}
          </el-button>
          <el-button link type="success" :loading="zipLoading" @click="handleZip(detail)">
            打包下载
          </el-button>
        </template>
        <span v-else class="muted">未上传</span>
      </el-descriptions-item>
      <el-descriptions-item v-if="detail.rejectReason" label="驳回原因" :span="2">
        {{ detail.rejectReason }}
      </el-descriptions-item>
    </el-descriptions>
    <template #footer>
      <el-button @click="detailVisible = false">关闭</el-button>
      <el-button v-if="detail" type="primary" plain @click="handlePrint(detail)">打印申请</el-button>
      <el-button
        v-if="role === 2 && detail && detail.projectType === 0"
        type="primary"
        plain
        :loading="autoReviewing"
        @click="handleAutoReview"
      >
        重新预审
      </el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="rejectVisible" title="驳回申请" width="480px" @closed="resetReject">
    <el-form label-width="90px">
      <el-form-item label="申请人">
        <span>{{ rejectTarget.realName }}（{{ rejectTarget.projectName }}）</span>
      </el-form-item>
      <el-form-item label="驳回意见" required>
        <el-input
          v-model="rejectReason"
          type="textarea"
          :rows="4"
          maxlength="500"
          show-word-limit
          placeholder="请填写驳回原因，学生可在「我的申请」中看到"
        />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="rejectVisible = false">取消</el-button>
      <el-button type="danger" :loading="rejecting" @click="handleReject">确认驳回</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="approveVisible" title="审核通过" width="460px" @closed="resetApprove">
    <el-form label-width="90px">
      <el-form-item label="申请人">
        <span>{{ approveTarget.realName }}（{{ approveTarget.projectName }}）</span>
      </el-form-item>
      <el-form-item v-if="approveTarget.projectType === 1" label="认定等级" required>
        <el-radio-group v-model="approveLevel">
          <el-radio :value="1">A</el-radio>
          <el-radio :value="2">B</el-radio>
          <el-radio :value="3">C</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item v-else label="说明">
        奖学金项目通过后占用本系 1 个名额。
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="approveVisible = false">取消</el-button>
      <el-button type="primary" :loading="approving" @click="confirmApprove">确认通过</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { listProjects } from '@/api/project'
import { downloadMaterial, downloadMaterialsZip } from '@/api/file'
import { filenameFromResponse, materialBlob, materialDownloadName, saveBlob } from '@/utils/file'
import {
  approveApplication,
  autoReviewApplication,
  batchReviewApplications,
  exportApplications,
  getApplication,
  pageApplications,
  rejectApplication,
  startReviewApplication
} from '@/api/application'
import { APPLICATION_STATUS_OPTIONS, applicationStatusType } from '@/utils/dict'
import { formatDateTime } from '@/utils/format'
import PageHeader from '@/components/PageHeader.vue'
import FilterBar from '@/components/FilterBar.vue'
import EmptyState from '@/components/EmptyState.vue'
import SkeletonTable from '@/components/SkeletonTable.vue'

const router = useRouter()
const userStore = useUserStore()
const { role } = storeToRefs(userStore)

const projects = ref([])
const records = ref([])
const total = ref(0)
const loading = ref(false)

const query = reactive({
  projectId: null,
  status: null,
  className: '',
  page: 1,
  size: 10
})

const detailVisible = ref(false)
const detail = ref(null)
const autoReviewing = ref(false)
const zipLoading = ref(false)

function autoReviewTagType(status) {
  if (status === 1) return 'success'
  if (status === 2) return 'warning'
  if (status === 3) return 'danger'
  return 'info'
}

const rejectVisible = ref(false)
const rejecting = ref(false)
const rejectReason = ref('')
const rejectTarget = reactive({ id: null, realName: '', projectName: '' })
const approveVisible = ref(false)
const approving = ref(false)
const approveLevel = ref(null)
const approveTarget = reactive({ id: null, realName: '', projectName: '', projectType: 0 })
const exporting = ref(false)
const selection = ref([])
const batchLoading = ref(false)

onMounted(async () => {
  try {
    projects.value = await listProjects({})
  } catch (e) {
    ElMessage.error(e.message)
  }
  await load()
})

async function load() {
  loading.value = true
  try {
    const data = await pageApplications({
      projectId: query.projectId ?? undefined,
      status: query.status ?? undefined,
      className: query.className || undefined,
      page: query.page,
      size: query.size
    })
    records.value = data.records
    total.value = data.total
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.page = 1
  load()
}

function handleReset() {
  query.projectId = null
  query.status = null
  query.className = ''
  query.page = 1
  load()
}

async function openDetail(row) {
  try {
    detail.value = await getApplication(row.id)
    detailVisible.value = true
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function handleExport() {
  if (!query.projectId) {
    ElMessage.warning('请先选择评审项目')
    return
  }
  exporting.value = true
  try {
    const response = await exportApplications({
      projectId: query.projectId,
      status: query.status ?? undefined,
      className: query.className || undefined
    })
    const blob = new Blob([response.data], {
      type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
    })
    const project = projects.value.find((item) => item.id === query.projectId)
    const today = new Date()
    const date = `${today.getFullYear()}${String(today.getMonth() + 1).padStart(2, '0')}${String(today.getDate()).padStart(2, '0')}`
    saveBlob(
      blob,
      filenameFromResponse(response, `${project ? project.name : '评审项目'}-申请导出-${date}.xlsx`)
    )
    ElMessage.success('导出成功')
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    exporting.value = false
  }
}

async function handleDownload(row, index) {
  try {
    const response = await downloadMaterial(row.id, index)
    const path = row.materialPaths && row.materialPaths[index]
    saveBlob(materialBlob(response.data, path), materialDownloadName(row.realName || '材料', path, index))
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function handleZip(row) {
  zipLoading.value = true
  try {
    const response = await downloadMaterialsZip(row.id)
    saveBlob(
      new Blob([response.data], { type: 'application/zip' }),
      filenameFromResponse(response, `${row.realName || '学生'}_材料.zip`)
    )
    ElMessage.success('已打包下载')
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    zipLoading.value = false
  }
}

function handlePrint(row) {
  const resolved = router.resolve({ name: 'print-application', params: { id: row.id } })
  window.open(resolved.href, '_blank')
}

function handleSelectionChange(rows) {
  selection.value = rows
}

function canSelect(row) {
  // 建档项目必须逐份录入认定等级，不参与批量审核
  return role.value === 2 && row.status === 2 && row.projectType !== 1
}

async function runBatch(action, reason) {
  batchLoading.value = true
  try {
    const result = await batchReviewApplications({
      ids: selection.value.map((item) => item.id),
      action,
      reason
    })
    const failed = result.failed || []
    if (failed.length === 0) {
      ElMessage.success(`处理成功 ${result.successCount} 条`)
    } else {
      const detail = failed
        .slice(0, 5)
        .map((item) => `#${item.id}：${item.reason}`)
        .join('\n')
      ElMessageBox.alert(
        `成功 ${result.successCount} 条，失败 ${failed.length} 条：\n${detail}`,
        '批量处理结果',
        { type: 'warning' }
      )
    }
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    batchLoading.value = false
  }
}

async function handleBatchApprove() {
  try {
    await ElMessageBox.confirm(
      `确定批量通过选中的 ${selection.value.length} 条申请吗？每条都会占用学生所在系的 1 个名额，名额不足的会失败。`,
      '批量通过',
      { type: 'warning', confirmButtonText: '确认通过', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  await runBatch('approve', '')
}

async function handleBatchReject() {
  let reason = ''
  try {
    const res = await ElMessageBox.prompt(
      `将驳回选中的 ${selection.value.length} 条申请，请填写统一意见（学生可见）。驳回后学生可修改重提。`,
      '批量驳回',
      {
        inputType: 'textarea',
        inputPlaceholder: '驳回必须填写意见',
        inputValidator: (value) => (value && value.trim() ? true : '驳回必须填写意见'),
        confirmButtonText: '确认驳回',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    reason = res.value.trim()
  } catch (e) {
    return
  }
  await runBatch('reject', reason)
}

async function handleAutoReview() {
  if (!detail.value) return
  autoReviewing.value = true
  try {
    detail.value = await autoReviewApplication(detail.value.id)
    ElMessage.success(`机器预审：${detail.value.autoReviewStatusText}`)
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    autoReviewing.value = false
  }
}

async function handleStartReview(row) {
  try {
    await ElMessageBox.confirm(
      `确定开始审核「${row.realName}」在「${row.projectName}」的申请吗？开始后学生不能撤回。`,
      '开始审核',
      { type: 'warning', confirmButtonText: '确认开始', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  try {
    await startReviewApplication(row.id)
    ElMessage.success('已进入待审核')
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function handleApprove(row) {
  if (row.projectType === 1) {
    approveTarget.id = row.id
    approveTarget.realName = row.realName
    approveTarget.projectName = row.projectName
    approveTarget.projectType = row.projectType
    approveLevel.value = null
    approveVisible.value = true
    return
  }
  try {
    await ElMessageBox.confirm(
      `确定通过「${row.realName}」在「${row.projectName}」的申请吗？通过后将占用本系 1 个名额。`,
      '审核通过',
      { type: 'warning', confirmButtonText: '确认通过', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  await doApprove(row.id, null)
}

async function confirmApprove() {
  if (approveTarget.projectType === 1 && !approveLevel.value) {
    ElMessage.warning('请选择认定等级 A/B/C')
    return
  }
  await doApprove(approveTarget.id, approveLevel.value)
}

async function doApprove(id, finalLevel) {
  approving.value = true
  try {
    await approveApplication(id, finalLevel)
    ElMessage.success('已通过')
    approveVisible.value = false
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    approving.value = false
  }
}

function resetApprove() {
  approveLevel.value = null
  approveTarget.id = null
}

function openReject(row) {
  rejectTarget.id = row.id
  rejectTarget.realName = row.realName
  rejectTarget.projectName = row.projectName
  rejectReason.value = ''
  rejectVisible.value = true
}

function resetReject() {
  rejectTarget.id = null
  rejectReason.value = ''
}

async function handleReject() {
  if (!rejectReason.value.trim()) {
    ElMessage.warning('驳回必须填写意见')
    return
  }
  rejecting.value = true
  try {
    await rejectApplication(rejectTarget.id, { reason: rejectReason.value.trim() })
    ElMessage.success('已驳回')
    rejectVisible.value = false
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    rejecting.value = false
  }
}
</script>

<style scoped>
.page-card {
  border-radius: 10px;
}

.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}

.filter {
  width: 130px;
}

.filter-wide {
  width: 220px;
}

.pager {
  margin-top: 16px;
  justify-content: flex-end;
}

.form-value {
  white-space: pre-wrap;
  word-break: break-word;
}
</style>
