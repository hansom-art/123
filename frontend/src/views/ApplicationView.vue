<template>
  <el-card shadow="never" class="page-card">
    <PageHeader title="我的申请" description="在申请期内提交、修改、撤回申请；被驳回后可修改重提" />
    <div class="toolbar">
      <span class="muted">同一项目仅保留一条有效申请，撤回或驳回后可重新提交</span>
      <div class="spacer" />
      <el-button @click="loadMine">刷新</el-button>
      <el-button type="primary" @click="openCreate">提交申请</el-button>
    </div>

    <el-alert
      v-if="cert"
      type="success"
      :closable="false"
      show-icon
      class="cert"
      :title="`当前认定：${cert.levelText}（${cert.academicYear} 学年）`"
    />
    <el-alert
      v-else
      type="info"
      :closable="false"
      show-icon
      class="cert"
      title="尚未通过家庭经济困难认定（建档）；申请国家励志奖学金前，需要先完成建档并公示结束。"
    />

    <SkeletonTable v-if="loading && mine.length === 0" :rows="5" :columns="6" />
    <el-table v-else-if="mine.length" :data="mine" v-loading="loading">
      <el-table-column prop="projectName" label="评审项目" min-width="140" show-overflow-tooltip />
      <el-table-column label="状态" width="84">
        <template #default="{ row }">
          <el-tag :type="applicationStatusType(row.status)" effect="light">{{ row.statusText }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column v-if="showGpa" prop="gpa" label="绩点" width="68" />
      <el-table-column v-if="showRank" prop="rankNo" label="排名" width="68" />
      <el-table-column v-if="showDifficulty" prop="difficultyText" label="诉求等级" width="84" />
      <el-table-column v-if="showFinalLevel" label="认定等级" width="84">
        <template #default="{ row }">
          <span v-if="hasFinalLevel(row)">{{ row.finalLevelText }}</span>
          <span v-else class="muted">—</span>
        </template>
      </el-table-column>
      <el-table-column prop="rejectReason" label="驳回原因" min-width="120" show-overflow-tooltip>
        <template #default="{ row }">
          <span v-if="row.rejectReason" class="reject">{{ row.rejectReason }}</span>
          <span v-else class="muted">—</span>
        </template>
      </el-table-column>
      <el-table-column label="材料" width="160">
        <template #default="{ row }">
          <template v-if="row.materialPaths && row.materialPaths.length">
            <el-dropdown
              v-if="row.materialPaths.length > 1"
              trigger="click"
              @command="(index) => handleDownload(row, index)"
            >
              <el-button link type="primary">查看材料({{ row.materialPaths.length }})</el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item
                    v-for="(path, index) in row.materialPaths"
                    :key="path"
                    :command="index"
                  >
                    材料 {{ index + 1 }}
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
            <el-button v-else link type="primary" @click="handleDownload(row, 0)">材料 1</el-button>
            <el-button link type="success" :loading="zipLoadingId === row.id" @click="handleZip(row)">
              打包下载
            </el-button>
          </template>
          <span v-else class="muted">—</span>
        </template>
      </el-table-column>
      <el-table-column label="提交时间" width="160">
        <template #default="{ row }">
          <span class="num">{{ formatDateTime(row.createdAt) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="140">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          <el-button v-if="row.status === 0 || row.status === 5" link type="primary" @click="openEdit(row)">
            修改
          </el-button>
          <el-button v-if="row.status === 0" link type="danger" @click="handleWithdraw(row)">撤回</el-button>
        </template>
      </el-table-column>
    </el-table>
    <EmptyState
      v-else
      title="还没有提交过申请"
      description="查看处于申请期的项目并提交材料与申请理由"
      action-text="提交申请"
      @action="openCreate"
    />
  </el-card>

  <el-dialog v-model="dialogVisible" :title="form.id ? '修改申请' : '提交申请'" width="560px" @closed="resetForm">
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-form-item label="评审项目" prop="projectId">
        <el-select v-model="form.projectId" :disabled="!!form.id" placeholder="请选择申请中的项目" class="full">
          <el-option v-for="item in openProjects" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
        <div v-if="openProjects.length === 0" class="hint">当前没有处于申请期的项目</div>
      </el-form-item>
      <el-form-item
        v-if="fieldMode('reason') > 0"
        label="申请理由"
        :required="fieldMode('reason') === 2"
      >
        <el-input
          v-model="form.reason"
          type="textarea"
          :rows="4"
          maxlength="500"
          show-word-limit
          :placeholder="fieldMode('reason') === 2 ? '请填写申请理由' : '可留空'"
        />
      </el-form-item>
      <el-form-item v-if="fieldMode('gpa') > 0" label="绩点" :required="fieldMode('gpa') === 2">
        <el-input-number v-model="form.gpa" :min="0" :max="5" :precision="2" :step="0.1" />
      </el-form-item>
      <el-form-item v-if="fieldMode('rank') > 0" label="班级排名" :required="fieldMode('rank') === 2">
        <el-input-number v-model="form.rankNo" :min="1" :step="1" />
      </el-form-item>
      <el-form-item
        v-if="fieldMode('difficulty') > 0 || isRequirePoverty"
        :label="isPovertyProject ? '诉求等级' : '困难等级'"
        :required="fieldMode('difficulty') === 2"
      >
        <el-select
          v-model="form.difficultyLevel"
          class="full"
          :disabled="isRequirePoverty"
          :placeholder="isRequirePoverty ? '以建档认定结果为准' : '请选择'"
        >
          <el-option v-for="item in levelOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <div v-if="isRequirePoverty" class="hint">
          该项目要求已通过建档，等级由认定结果自动带入，不能手工修改。
        </div>
      </el-form-item>
      <el-form-item
        v-if="fieldMode('material') > 0"
        label="证明材料"
        :required="fieldMode('material') === 2"
      >
        <el-upload
          :show-file-list="false"
          :http-request="handleUpload"
          :disabled="uploading || form.materialPaths.length >= 3"
          accept=".pdf,.doc,.docx,.jpg,.jpeg,.png"
        >
          <el-button :loading="uploading" :disabled="form.materialPaths.length >= 3">上传材料</el-button>
        </el-upload>
        <div class="file-list">
          <el-tag
            v-for="(path, index) in form.materialPaths"
            :key="path"
            closable
            type="info"
            @close="removeMaterial(index)"
          >
            {{ fileName(path) }}
          </el-tag>
        </div>
        <div class="hint">支持 pdf / doc / docx / jpg / png，单个不超过 10MB，最多 3 个</div>
      </el-form-item>
      <el-form-item
        v-for="field in customFields"
        :key="field.code"
        :label="field.label"
        :required="field.mode === 2"
      >
        <el-input
          v-if="field.type === 'text'"
          v-model="form.extraFields[field.code]"
          maxlength="200"
          placeholder="请输入内容"
        />
        <el-input
          v-else-if="field.type === 'textarea'"
          v-model="form.extraFields[field.code]"
          type="textarea"
          :rows="3"
          maxlength="200"
          show-word-limit
          placeholder="请输入内容"
        />
        <el-input-number
          v-else-if="field.type === 'number'"
          v-model="form.extraFields[field.code]"
          controls-position="right"
          class="full"
          placeholder="请输入数字"
        />
        <el-date-picker
          v-else-if="field.type === 'date'"
          v-model="form.extraFields[field.code]"
          type="date"
          value-format="YYYY-MM-DD"
          placeholder="请选择日期"
          class="full"
        />
        <el-select
          v-else-if="field.type === 'select'"
          v-model="form.extraFields[field.code]"
          placeholder="请选择"
          class="full"
        >
          <el-option v-for="opt in field.options || []" :key="opt" :label="opt" :value="opt" />
        </el-select>
        <el-input
          v-else
          v-model="form.extraFields[field.code]"
          maxlength="200"
          placeholder="请输入内容"
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="handleSave">提交</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="detailVisible" title="申请详情" width="620px">
    <el-descriptions v-if="detail" :column="2" border>
      <el-descriptions-item label="评审项目" :span="2">{{ detail.projectName }}</el-descriptions-item>
      <el-descriptions-item label="状态">{{ detail.statusText }}</el-descriptions-item>
      <el-descriptions-item label="提交时间">{{ formatDateTime(detail.createdAt) }}</el-descriptions-item>
      <el-descriptions-item v-if="hasValue(detail.gpa)" label="绩点">{{ detail.gpa }}</el-descriptions-item>
      <el-descriptions-item v-if="hasValue(detail.rankNo)" label="排名">{{ detail.rankNo }}</el-descriptions-item>
      <el-descriptions-item v-if="hasValue(detail.difficultyText)" label="诉求等级">
        {{ detail.difficultyText }}
      </el-descriptions-item>
      <el-descriptions-item v-if="detail.finalLevel >= 1" label="认定等级">
        {{ detail.finalLevelText || '未认定' }}
      </el-descriptions-item>
      <el-descriptions-item label="申请理由" :span="2">{{ detail.reason || '—' }}</el-descriptions-item>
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
            材料 {{ index + 1 }}
          </el-button>
          <el-button link type="success" :loading="zipLoadingId === detail.id" @click="handleZip(detail)">
            打包下载
          </el-button>
        </template>
        <span v-else class="muted">未上传</span>
      </el-descriptions-item>
      <el-descriptions-item v-if="detail.rejectReason" label="驳回原因" :span="2">
        <span class="reject">{{ detail.rejectReason }}</span>
      </el-descriptions-item>
    </el-descriptions>
    <template #footer>
      <el-button @click="detailVisible = false">关闭</el-button>
      <el-button
        v-if="detail && (detail.status === 0 || detail.status === 5)"
        type="primary"
        @click="openEditFromDetail"
      >
        修改申请
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { listProjects } from '@/api/project'
import {
  getApplication,
  myApplications,
  submitApplication,
  updateApplication,
  withdrawApplication
} from '@/api/application'
import { downloadMaterial, downloadMaterialsZip, uploadMaterial } from '@/api/file'
import { filenameFromResponse, materialBlob, materialDownloadName, saveBlob } from '@/utils/file'
import { myPovertyCert } from '@/api/poverty'
import { DIFFICULTY_OPTIONS, POVERTY_LEVEL_OPTIONS, applicationStatusType } from '@/utils/dict'
import { formatDateTime } from '@/utils/format'
import PageHeader from '@/components/PageHeader.vue'
import EmptyState from '@/components/EmptyState.vue'
import SkeletonTable from '@/components/SkeletonTable.vue'

const mine = ref([])
const projects = ref([])
const cert = ref(null)
const loading = ref(false)
const saving = ref(false)
const uploading = ref(false)
const dialogVisible = ref(false)
const formRef = ref(null)
const detailVisible = ref(false)
const detail = ref(null)

function hasValue(value) {
  return value !== null && value !== undefined && value !== ''
}

async function openDetail(row) {
  try {
    detail.value = await getApplication(row.id)
    detailVisible.value = true
  } catch (e) {
    ElMessage.error(e.message)
  }
}

function openEditFromDetail() {
  const current = detail.value
  if (!current) return
  detailVisible.value = false
  openEdit(current)
}

const form = reactive({
  id: null,
  projectId: null,
  reason: '',
  gpa: null,
  rankNo: null,
  difficultyLevel: 0,
  materialPaths: [],
  extraFields: {}
})

const rules = {
  projectId: [{ required: true, message: '请选择评审项目', trigger: 'change' }]
}

const openProjects = computed(() => projects.value.filter((item) => item.applyOpen))

function hasFinalLevel(row) {
  return row.finalLevel >= 1 && !!row.finalLevelText && row.finalLevelText !== '未认定'
}

function hasMeaningfulText(value) {
  return !!value && value !== '未认定'
}

// 所有行对应字段都为空时隐藏该列，避免整列显示「—」
const showGpa = computed(() => mine.value.some((row) => row.gpa !== null && row.gpa !== undefined && row.gpa !== ''))
const showRank = computed(() => mine.value.some((row) => row.rankNo !== null && row.rankNo !== undefined))
const showDifficulty = computed(() => mine.value.some((row) => hasMeaningfulText(row.difficultyText)))
const showFinalLevel = computed(() => mine.value.some((row) => hasFinalLevel(row)))
const applicationColumnCount = computed(
  () =>
    5 +
    (showGpa.value ? 1 : 0) +
    (showRank.value ? 1 : 0) +
    (showDifficulty.value ? 1 : 0) +
    (showFinalLevel.value ? 1 : 0)
)

/** 当前选中的项目（决定等级来源与是否需要材料） */
const selectedProject = computed(
  () => projects.value.find((item) => item.id === form.projectId) || null
)
const isPovertyProject = computed(() => selectedProject.value?.projectType === 1)
const isRequirePoverty = computed(() => selectedProject.value?.requirePoverty === 1)

const levelOptions = computed(() => {
  if (isPovertyProject.value) return POVERTY_LEVEL_OPTIONS
  if (isRequirePoverty.value) return DIFFICULTY_OPTIONS
  return DIFFICULTY_OPTIONS
})

/** 项目配置的字段（未配置时默认「理由必填」） */
function fieldMode(code) {
  const field = (selectedProject.value?.fields || []).find((item) => item.code === code)
  if (field) return field.mode ?? 1
  return code === 'reason' ? 2 : 0
}

/** 自定义字段（仅显示的） */
const customFields = computed(
  () => (selectedProject.value?.fields || []).filter((item) => item.builtin === 0 && item.mode > 0)
)

function extraValueText(field) {
  const raw = form.extraFields[field.code]
  return raw === null || raw === undefined ? '' : String(raw).trim()
}

onMounted(async () => {
  await Promise.all([loadMine(), loadProjects(), loadCert()])
})

async function loadCert() {
  try {
    cert.value = await myPovertyCert()
  } catch (e) {
    cert.value = null
  }
}

// 新建时切换项目：建档项目选诉求等级，励志奖学金带出认定等级，其他可自选
watch(
  () => form.projectId,
  () => {
    if (form.id) return
    form.extraFields = {}
    if (isRequirePoverty.value) {
      form.difficultyLevel = cert.value?.level ?? 0
    } else if (isPovertyProject.value) {
      form.difficultyLevel = null
    } else {
      form.difficultyLevel = 0
    }
  }
)

async function loadMine() {
  loading.value = true
  try {
    mine.value = await myApplications()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

async function loadProjects() {
  try {
    projects.value = await listProjects({ status: 1 })
  } catch (e) {
    ElMessage.error(e.message)
  }
}

function resetForm() {
  form.id = null
  form.projectId = null
  form.reason = ''
  form.gpa = null
  form.rankNo = null
  form.difficultyLevel = 0
  form.materialPaths = []
  form.extraFields = {}
  if (formRef.value) formRef.value.clearValidate()
}

function openCreate() {
  resetForm()
  dialogVisible.value = true
}

async function openEdit(row) {
  resetForm()
  form.id = row.id
  form.projectId = row.projectId
  form.reason = row.reason
  form.gpa = row.gpa === null ? null : Number(row.gpa)
  form.rankNo = row.rankNo
  form.difficultyLevel = row.difficultyLevel ?? 0
  form.materialPaths = [...(row.materialPaths || [])]
  dialogVisible.value = true
  try {
    // 列表不带自定义字段值，进编辑时取一次详情
    const detail = await getApplication(row.id)
    const extras = {}
    const fieldMap = {}
    customFields.value.forEach((field) => {
      fieldMap[field.code] = field
    })
    ;(detail.formValues || []).forEach((item) => {
      if (!['reason', 'gpa', 'rank', 'difficulty'].includes(item.code)) {
        const field = fieldMap[item.code]
        if (field && field.type === 'number' && item.value !== '' && !Number.isNaN(Number(item.value))) {
          extras[item.code] = Number(item.value)
        } else {
          extras[item.code] = item.value
        }
      }
    })
    form.extraFields = extras
  } catch (e) {
    // 详情失败不影响编辑基础字段
  }
}

function fileName(path) {
  const parts = String(path).split('/')
  const name = parts[parts.length - 1]
  return name.length > 22 ? name.slice(0, 12) + '…' + name.slice(-6) : name
}

async function handleUpload(options) {
  if (form.materialPaths.length >= 3) {
    ElMessage.warning('证明材料最多 3 个')
    return
  }
  uploading.value = true
  try {
    const path = await uploadMaterial(options.file)
    form.materialPaths.push(path)
    ElMessage.success('材料已上传')
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    uploading.value = false
  }
}

function removeMaterial(index) {
  form.materialPaths.splice(index, 1)
}

async function handleDownload(row, index) {
  try {
    const response = await downloadMaterial(row.id, index)
    const path = row.materialPaths && row.materialPaths[index]
    saveBlob(
      materialBlob(response.data, path),
      materialDownloadName(`${row.projectName}_${row.realName || '材料'}`, path, index)
    )
  } catch (e) {
    ElMessage.error(e.message)
  }
}

const zipLoadingId = ref(null)

async function handleZip(row) {
  zipLoadingId.value = row.id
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
    zipLoadingId.value = null
  }
}

async function handleSave() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }

  if (fieldMode('reason') === 2 && !form.reason.trim()) {
    ElMessage.warning('请填写申请理由')
    return
  }
  if (fieldMode('gpa') === 2 && form.gpa === null) {
    ElMessage.warning('请填写绩点')
    return
  }
  if (fieldMode('rank') === 2 && form.rankNo === null) {
    ElMessage.warning('请填写班级排名')
    return
  }
  if (fieldMode('difficulty') === 2 && ![1, 2, 3].includes(form.difficultyLevel)) {
    ElMessage.warning(isPovertyProject.value ? '请选择诉求等级 A / B / C' : '请选择困难等级')
    return
  }
  if (fieldMode('material') === 2 && form.materialPaths.length === 0) {
    ElMessage.warning('请上传证明材料')
    return
  }
  for (const field of customFields.value) {
    const value = extraValueText(field)
    if (field.mode === 2 && !value) {
      ElMessage.warning(`请填写「${field.label}」`)
      return
    }
    if (!value) continue
    if (field.type === 'number' && Number.isNaN(Number(value))) {
      ElMessage.warning(`「${field.label}」必须是数字`)
      return
    }
    if (field.type === 'date' && !/^\d{4}-\d{2}-\d{2}$/.test(value)) {
      ElMessage.warning(`「${field.label}」请选择合法日期`)
      return
    }
    if (field.type === 'select' && !(field.options || []).includes(value)) {
      ElMessage.warning(`「${field.label}」请从选项中选择`)
      return
    }
    if (value.length > 200) {
      ElMessage.warning(`「${field.label}」不能超过 200 个字符`)
      return
    }
  }

  const extras = {}
  customFields.value.forEach((field) => {
    const value = extraValueText(field)
    if (value) extras[field.code] = value
  })

  const payload = {
    reason: fieldMode('reason') > 0 ? form.reason.trim() : null,
    gpa: fieldMode('gpa') > 0 ? form.gpa : null,
    rankNo: fieldMode('rank') > 0 ? form.rankNo : null,
    difficultyLevel: form.difficultyLevel,
    materialPaths: fieldMode('material') > 0 ? form.materialPaths : [],
    extraFields: extras
  }

  saving.value = true
  try {
    if (form.id) {
      await updateApplication(form.id, payload)
      ElMessage.success('修改成功')
    } else {
      await submitApplication({ ...payload, projectId: form.projectId })
      ElMessage.success('提交成功')
    }
    dialogVisible.value = false
    await Promise.all([loadMine(), loadProjects()])
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}

async function handleWithdraw(row) {
  try {
    await ElMessageBox.confirm(`确定撤回「${row.projectName}」的申请吗？撤回后该申请不再生效。`, '撤回申请', {
      type: 'warning',
      confirmButtonText: '确认撤回',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  try {
    await withdrawApplication(row.id)
    ElMessage.success('已撤回')
    await loadMine()
  } catch (e) {
    ElMessage.error(e.message)
  }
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
  gap: 12px;
  margin-bottom: 16px;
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
  margin-top: 6px;
}

.cert {
  margin-bottom: 12px;
}

.file-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 8px;
}

.reject {
  color: var(--app-danger);
}

.full {
  width: 100%;
}

.form-value {
  white-space: pre-wrap;
  word-break: break-word;
}
</style>
