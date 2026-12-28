<template>
  <el-card shadow="never" class="page-card">
    <PageHeader title="评审项目" description="管理员维护项目与申请表单；未开始状态可编辑，申请中冻结字段" />
    <FilterBar class="toolbar">
      <el-select v-model="filterStatus" placeholder="全部状态" clearable class="filter" @change="load">
        <el-option v-for="item in PROJECT_STATUS_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-button @click="load">刷新</el-button>
      <div class="spacer" />
      <el-button type="primary" @click="openCreate">新建项目</el-button>
    </FilterBar>

    <SkeletonTable v-if="loading && projects.length === 0" :rows="5" :columns="8" />
    <el-table v-else-if="projects.length" :data="projects" v-loading="loading">
      <el-table-column prop="name" label="项目名称" min-width="220" show-overflow-tooltip />
      <el-table-column prop="category" label="项目类别" width="140" show-overflow-tooltip />
      <el-table-column label="金额档位" min-width="170" show-overflow-tooltip>
        <template #default="{ row }">
          <span v-if="row.amountLabel">{{ row.amountLabel }}（{{ formatAmount(row.amount) }} 元）</span>
          <span v-else>{{ formatAmount(row.amount) }} 元</span>
        </template>
      </el-table-column>
      <el-table-column prop="totalQuota" label="总名额" width="80" />
      <el-table-column label="流程类型" width="170">
        <template #default="{ row }">
          <el-tag v-if="row.projectType === 1" type="warning" effect="plain">建档认定</el-tag>
          <el-tag v-else type="info" effect="plain">奖学金评审</el-tag>
          <el-tag v-if="row.requirePoverty === 1" type="danger" effect="plain" class="ml">需已建档</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="申请起止" min-width="200">
        <template #default="{ row }">
          <div class="time num">{{ formatDate(row.applyStart) }}</div>
          <div class="time num">至 {{ formatDate(row.applyEnd) }}</div>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="projectStatusType(row.status)" effect="light">{{ row.statusText }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="230" fixed="right">
        <template #default="{ row }">
          <el-button v-if="row.status === 0" link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button v-if="row.status === 0" link type="success" @click="changeStatus(row, 1)">开始申请</el-button>
          <el-button v-if="row.status === 1" link type="warning" @click="changeStatus(row, 4)">结束申请</el-button>
          <el-button link type="primary" @click="openCopy(row)">复制</el-button>
          <span v-if="row.status > 1" class="muted">后续阶段流转</span>
        </template>
      </el-table-column>
    </el-table>
    <EmptyState
      v-else
      title="还没有评审项目"
      description="创建奖学金或建档项目后，可配置申请表单、名额与公示流程"
      action-text="新建项目"
      @action="openCreate"
    />
  </el-card>

  <el-dialog v-model="copyVisible" title="复制项目" width="520px">
    <el-form label-width="100px">
      <el-form-item label="源项目">
        <span>{{ copySource.name }}</span>
      </el-form-item>
      <el-form-item label="新项目名称" required>
        <el-input v-model="copyForm.name" maxlength="100" show-word-limit />
      </el-form-item>
      <el-form-item label="申请开始" required>
        <el-date-picker
          v-model="copyForm.applyStart"
          type="datetime"
          value-format="YYYY-MM-DD HH:mm:ss"
          class="full"
        />
      </el-form-item>
      <el-form-item label="申请截止" required>
        <el-date-picker
          v-model="copyForm.applyEnd"
          type="datetime"
          value-format="YYYY-MM-DD HH:mm:ss"
          class="full"
        />
      </el-form-item>
    </el-form>
    <div class="copy-hint">
      类别、金额档位、总名额、流程类型与建档要求、各班人数与名额会一并复制；新项目状态为「未开始」，已用名额清零。
    </div>
    <template #footer>
      <el-button @click="copyVisible = false">取消</el-button>
      <el-button type="primary" :loading="copying" @click="handleCopy">复制</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="dialogVisible" :title="form.id ? '编辑项目' : '新建项目'" width="560px" @closed="resetForm">
    <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
      <el-form-item label="项目名称" prop="name">
        <el-input v-model="form.name" maxlength="100" show-word-limit placeholder="如 2026 年国家励志奖学金" />
      </el-form-item>
      <el-form-item label="项目类别" prop="category">
        <div class="select-line">
          <el-select v-model="form.category" filterable placeholder="请选择项目类别" class="flex-1">
            <el-option
              v-for="item in categorySelectOptions"
              :key="item.label"
              :label="item.label"
              :value="item.label"
            />
          </el-select>
          <el-button @click="openOptionDialog(1)">管理选项</el-button>
        </div>
      </el-form-item>
      <el-form-item label="金额档位" prop="amountLabel">
        <div class="select-line">
          <el-select
            v-model="form.amountLabel"
            filterable
            placeholder="请选择金额档位"
            class="flex-1"
            @change="handleAmountLabelChange"
          >
            <el-option
              v-for="item in amountSelectOptions"
              :key="item.label"
              :label="`${item.label}（${formatAmount(item.amount)} 元）`"
              :value="item.label"
            />
          </el-select>
          <el-button @click="openOptionDialog(2)">管理选项</el-button>
        </div>
        <div class="hint-inline amount-hint">金额：{{ formatAmount(form.amount) }} 元/人（由所选档位带出）</div>
      </el-form-item>
      <el-form-item label="全院总名额" prop="totalQuota">
        <el-input-number v-model="form.totalQuota" :min="1" :step="1" />
      </el-form-item>
      <el-form-item label="申请开始" prop="applyStart">
        <el-date-picker
          v-model="form.applyStart"
          type="datetime"
          value-format="YYYY-MM-DD HH:mm:ss"
          placeholder="选择开始时间"
          class="full"
        />
      </el-form-item>
      <el-form-item label="申请截止" prop="applyEnd">
        <el-date-picker
          v-model="form.applyEnd"
          type="datetime"
          value-format="YYYY-MM-DD HH:mm:ss"
          placeholder="选择截止时间"
          class="full"
        />
      </el-form-item>
      <el-form-item label="流程类型">
        <el-radio-group v-model="form.projectType">
          <el-radio :value="0">奖学金评审（辅导员审核、占用名额）</el-radio>
          <el-radio :value="1">建档认定（老师审核并录入认定等级、不占名额）</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="建档要求">
        <el-switch
          v-model="form.requirePoverty"
          :active-value="1"
          :inactive-value="0"
          :disabled="form.projectType === 1"
          active-text="要求已通过建档（国家励志奖学金）"
        />
      </el-form-item>
      <el-form-item label="公示设置">
        <div class="publicity-config">
          <div class="publicity-row">
            <span class="sub-label">需要公示</span>
            <el-switch
              v-model="form.needPublicity"
              :active-value="1"
              :inactive-value="0"
              :disabled="originalStatus !== 0"
              active-text="需要"
              inactive-text="不需要"
            />
          </div>
          <div class="publicity-row">
            <span class="sub-label">公示天数</span>
            <el-input-number
              v-model="form.publicityDays"
              :min="1"
              :max="15"
              :step="1"
              :disabled="originalStatus !== 0 || form.needPublicity === 0"
              controls-position="right"
            />
            <span class="hint-inline">工作日（1–15），默认 5</span>
          </div>
          <div class="hint">
            不需要公示：审核通过后直接生效、不能发起公示；建档项目通过即写入认定结果。仅未开始状态可修改。
          </div>
        </div>
      </el-form-item>
      <el-form-item label="申请表单">
        <div class="field-config">
          <div v-for="(field, index) in form.fields" :key="field.code || index" class="field-item">
            <div class="field-row">
              <el-input
                v-if="!field.builtin"
                v-model="field.label"
                placeholder="字段名称"
                maxlength="30"
                class="field-label"
              />
              <span v-else class="field-label builtin">{{ field.label }}</span>
              <el-select
                v-if="!field.builtin"
                v-model="field.type"
                class="field-type"
                @change="handleFieldTypeChange(field)"
              >
                <el-option label="单行文本" value="text" />
                <el-option label="多行文本" value="textarea" />
                <el-option label="数字" value="number" />
                <el-option label="日期" value="date" />
                <el-option label="下拉选择" value="select" />
              </el-select>
              <el-select v-model="field.mode" class="field-mode" :disabled="isFieldLocked(field)">
                <el-option label="隐藏" :value="0" />
                <el-option label="选填" :value="1" />
                <el-option label="必填" :value="2" />
              </el-select>
              <el-button
                link
                type="primary"
                :disabled="index === 0"
                :aria-label="`上移${field.label || '字段'}`"
                @click="moveField(index, -1)"
              >
                上移
              </el-button>
              <el-button
                link
                type="primary"
                :disabled="index === form.fields.length - 1"
                :aria-label="`下移${field.label || '字段'}`"
                @click="moveField(index, 1)"
              >
                下移
              </el-button>
              <el-button v-if="!field.builtin" link type="danger" @click="removeField(index)">删除</el-button>
            </div>
            <div v-if="!field.builtin && field.type === 'select'" class="options-editor">
              <div class="options-head">下拉选项（1–20 项，每项不超过 30 字）</div>
              <div v-for="(opt, optIndex) in field.options || []" :key="optIndex" class="option-row">
                <el-input
                  v-model="field.options[optIndex]"
                  maxlength="30"
                  placeholder="选项内容"
                  class="option-input"
                />
                <el-button link type="danger" @click="removeOption(field, optIndex)">删除</el-button>
              </div>
              <el-button
                link
                type="primary"
                :disabled="(field.options || []).length >= 20"
                @click="addOption(field)"
              >
                + 添加选项
              </el-button>
            </div>
          </div>
          <el-button link type="primary" @click="addCustomField">+ 添加自定义字段</el-button>
          <div class="hint">
            建档项目：诉求等级与证明材料强制必填；要求已建档的项目：困难等级由系统带出（不可配置）。
          </div>
        </div>
      </el-form-item>
      <el-form-item v-if="form.id" label="项目状态">
        <el-radio-group v-model="form.status" :disabled="originalStatus !== 0">
          <el-radio :value="0">未开始</el-radio>
          <el-radio :value="1">申请中</el-radio>
        </el-radio-group>
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="optionDialogVisible" title="管理项目选项" width="580px">
    <el-tabs v-model="optionTab">
      <el-tab-pane label="项目类别" name="category">
        <div class="option-manage-list">
          <div v-for="item in optionManage.category" :key="item.id" class="option-manage-row">
            <el-input v-model="item.label" maxlength="50" placeholder="类别名称" class="flex-1" />
            <el-button link type="primary" :loading="optionSavingId === item.id" @click="saveOptionItem(item)">
              保存
            </el-button>
            <el-button link type="danger" @click="removeOptionItem(item)">删除</el-button>
          </div>
          <div v-if="!optionManage.category.length" class="option-empty">暂无项目类别选项</div>
          <div class="option-manage-row option-add-row">
            <el-input
              v-model="newCategoryLabel"
              maxlength="50"
              placeholder="新增类别名称，如 校级二等奖学金"
              class="flex-1"
              @keyup.enter="addOptionItem(1)"
            />
            <el-button type="primary" :loading="optionAdding" @click="addOptionItem(1)">添加</el-button>
          </div>
        </div>
      </el-tab-pane>
      <el-tab-pane label="金额档位" name="amount">
        <div class="option-manage-list">
          <div v-for="item in optionManage.amount" :key="item.id" class="option-manage-row">
            <el-input v-model="item.label" maxlength="50" placeholder="档位名称，如 国家助学金一等" class="flex-1" />
            <el-input-number
              v-model="item.amount"
              :min="0"
              :precision="2"
              :step="100"
              controls-position="right"
              class="option-amount"
            />
            <el-button link type="primary" :loading="optionSavingId === item.id" @click="saveOptionItem(item)">
              保存
            </el-button>
            <el-button link type="danger" @click="removeOptionItem(item)">删除</el-button>
          </div>
          <div v-if="!optionManage.amount.length" class="option-empty">暂无金额档位选项</div>
          <div class="option-manage-row option-add-row">
            <el-input
              v-model="newAmountLabel"
              maxlength="50"
              placeholder="新增档位名称"
              class="flex-1"
              @keyup.enter="addOptionItem(2)"
            />
            <el-input-number
              v-model="newAmountValue"
              :min="0"
              :precision="2"
              :step="100"
              controls-position="right"
              class="option-amount"
            />
            <el-button type="primary" :loading="optionAdding" @click="addOptionItem(2)">添加</el-button>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>
    <div class="hint option-dialog-hint">
      选项只作为项目表单的下拉候选项；修改或删除选项不会改动已保存项目的类别与金额档位快照。
    </div>
    <template #footer>
      <el-button type="primary" @click="optionDialogVisible = false">完成</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import {
  copyProject,
  createProject,
  createProjectOption,
  deleteProjectOption,
  listProjectOptions,
  listProjects,
  updateProject,
  updateProjectOption
} from '@/api/project'
import { PROJECT_STATUS_OPTIONS, projectStatusType } from '@/utils/dict'
import { formatDate } from '@/utils/format'
import PageHeader from '@/components/PageHeader.vue'
import FilterBar from '@/components/FilterBar.vue'
import EmptyState from '@/components/EmptyState.vue'
import SkeletonTable from '@/components/SkeletonTable.vue'

const projects = ref([])
const loading = ref(false)
const filterStatus = ref(null)

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const originalStatus = ref(0)

const copyVisible = ref(false)
const copying = ref(false)
const copySource = ref({})
const copyForm = reactive({ name: '', applyStart: '', applyEnd: '' })

const form = reactive({
  id: null,
  name: '',
  category: '',
  amount: 0,
  amountLabel: '',
  totalQuota: 1,
  applyStart: '',
  applyEnd: '',
  status: 0,
  projectType: 0,
  requirePoverty: 0,
  publicityDays: 5,
  needPublicity: 1,
  fields: []
})

const categoryOptions = ref([])
const amountOptions = ref([])

const categorySelectOptions = computed(() => {
  const list = categoryOptions.value.map((item) => ({ label: item.label }))
  if (form.category && !list.some((item) => item.label === form.category)) {
    list.push({ label: form.category })
  }
  return list
})

const amountSelectOptions = computed(() => {
  const list = amountOptions.value.map((item) => ({ label: item.label, amount: Number(item.amount) }))
  if (form.amountLabel && !list.some((item) => item.label === form.amountLabel)) {
    list.push({ label: form.amountLabel, amount: Number(form.amount) })
  }
  return list
})

const optionDialogVisible = ref(false)
const optionTab = ref('category')
const optionManage = reactive({ category: [], amount: [] })
const optionAdding = ref(false)
const optionSavingId = ref(null)
const newCategoryLabel = ref('')
const newAmountLabel = ref('')
const newAmountValue = ref(0)

function formatAmount(value) {
  const num = Number(value || 0)
  return num % 1 === 0 ? String(num) : num.toFixed(2)
}

async function fetchOptions() {
  try {
    const [categoryList, amountList] = await Promise.all([listProjectOptions(1), listProjectOptions(2)])
    categoryOptions.value = Array.isArray(categoryList) ? categoryList : []
    amountOptions.value = Array.isArray(amountList) ? amountList : []
    optionManage.category = categoryOptions.value.map((item) => ({ id: item.id, label: item.label }))
    optionManage.amount = amountOptions.value.map((item) => ({
      id: item.id,
      label: item.label,
      amount: Number(item.amount)
    }))
  } catch (e) {
    ElMessage.error(e.message)
  }
}

function openOptionDialog(type) {
  optionTab.value = type === 2 ? 'amount' : 'category'
  optionDialogVisible.value = true
  fetchOptions()
}

async function addOptionItem(type) {
  const label = (type === 1 ? newCategoryLabel.value : newAmountLabel.value).trim()
  if (!label) {
    ElMessage.warning('请填写选项名称')
    return
  }
  const payload = { optionType: type, label }
  if (type === 2) {
    payload.amount = newAmountValue.value
  }
  optionAdding.value = true
  try {
    await createProjectOption(payload)
    ElMessage.success('已添加')
    if (type === 1) {
      newCategoryLabel.value = ''
    } else {
      newAmountLabel.value = ''
      newAmountValue.value = 0
    }
    await fetchOptions()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    optionAdding.value = false
  }
}

async function saveOptionItem(item) {
  const type = optionTab.value === 'amount' ? 2 : 1
  const label = (item.label || '').trim()
  if (!label) {
    ElMessage.warning('请填写选项名称')
    return
  }
  optionSavingId.value = item.id
  try {
    const payload = { label }
    if (type === 2) {
      payload.amount = item.amount
    }
    await updateProjectOption(item.id, payload)
    ElMessage.success('已保存')
    await fetchOptions()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    optionSavingId.value = null
  }
}

async function removeOptionItem(item) {
  const name = (item.label || '').trim()
  try {
    await ElMessageBox.confirm(
      `确定删除选项「${name}」吗？已使用该选项的项目保存的是快照，不受影响。`,
      '删除选项',
      { type: 'warning', confirmButtonText: '确认删除', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  try {
    await deleteProjectOption(item.id)
    ElMessage.success('已删除')
    await fetchOptions()
  } catch (e) {
    ElMessage.error(e.message)
  }
}

function handleAmountLabelChange(label) {
  const found = amountOptions.value.find((item) => item.label === label)
  if (found) {
    form.amount = Number(found.amount)
  }
}

const BUILTIN_FIELDS = [
  { code: 'reason', label: '申请理由', type: 'text', mode: 2, builtin: 1, options: [] },
  { code: 'gpa', label: '绩点', type: 'number', mode: 0, builtin: 1, options: [] },
  { code: 'rank', label: '班级排名', type: 'number', mode: 0, builtin: 1, options: [] },
  { code: 'difficulty', label: '困难等级', type: 'text', mode: 0, builtin: 1, options: [] },
  { code: 'material', label: '证明材料', type: 'file', mode: 0, builtin: 1, options: [] }
]

function defaultFields() {
  return BUILTIN_FIELDS.map((field) => ({ ...field }))
}

function isFieldLocked(field) {
  if (field.code === 'difficulty') {
    return form.projectType === 1 || form.requirePoverty === 1
  }
  if (field.code === 'material') {
    return form.projectType === 1
  }
  return false
}

function addCustomField() {
  form.fields.push({ code: null, label: '', type: 'text', mode: 1, builtin: 0, options: [] })
}

function removeField(index) {
  form.fields.splice(index, 1)
}

function moveField(index, delta) {
  const target = index + delta
  if (target < 0 || target >= form.fields.length) return
  const [item] = form.fields.splice(index, 1)
  form.fields.splice(target, 0, item)
}

function handleFieldTypeChange(field) {
  if (field.type === 'select' && !Array.isArray(field.options)) {
    field.options = []
  }
}

function addOption(field) {
  if (!Array.isArray(field.options)) field.options = []
  if (field.options.length >= 20) return
  field.options.push('')
}

function removeOption(field, index) {
  if (Array.isArray(field.options)) field.options.splice(index, 1)
}

// 建档项目自己不需要先建档；同时把等级/材料的必填规则同步到字段配置
watch(
  () => form.projectType,
  (value) => {
    if (value === 1) form.requirePoverty = 0
    syncFieldModes()
  }
)

watch(() => form.requirePoverty, syncFieldModes)

function syncFieldModes() {
  form.fields.forEach((field) => {
    if (field.code === 'difficulty') {
      if (form.requirePoverty === 1) {
        field.mode = 0
      } else if (form.projectType === 1) {
        field.mode = 2
      }
    }
    if (field.code === 'material' && form.projectType === 1) {
      field.mode = 2
    }
  })
}

const rules = {
  name: [{ required: true, message: '请输入项目名称', trigger: 'blur' }],
  category: [{ required: true, message: '请选择项目类别', trigger: 'change' }],
  amountLabel: [{ required: true, message: '请选择金额档位', trigger: 'change' }],
  totalQuota: [{ required: true, message: '请输入总名额', trigger: 'blur' }],
  applyStart: [{ required: true, message: '请选择申请开始时间', trigger: 'change' }],
  applyEnd: [{ required: true, message: '请选择申请截止时间', trigger: 'change' }]
}

onMounted(() => {
  load()
  fetchOptions()
})

async function load() {
  loading.value = true
  try {
    projects.value = await listProjects({ status: filterStatus.value ?? undefined })
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

function resetForm() {
  form.id = null
  form.name = ''
  form.category = ''
  form.amount = 0
  form.amountLabel = ''
  form.totalQuota = 1
  form.applyStart = ''
  form.applyEnd = ''
  form.status = 0
  form.projectType = 0
  form.requirePoverty = 0
  form.publicityDays = 5
  form.needPublicity = 1
  form.fields = defaultFields()
  originalStatus.value = 0
  if (formRef.value) formRef.value.clearValidate()
}

function openCreate() {
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  resetForm()
  form.id = row.id
  form.name = row.name
  form.category = row.category
  form.amount = Number(row.amount)
  form.amountLabel = row.amountLabel || ''
  form.totalQuota = row.totalQuota
  form.applyStart = row.applyStart
  form.applyEnd = row.applyEnd
  form.status = row.status
  form.projectType = row.projectType ?? 0
  form.requirePoverty = row.requirePoverty ?? 0
  form.publicityDays = row.publicityDays ?? 5
  form.needPublicity = row.needPublicity ?? 1
  form.fields = row.fields && row.fields.length
    ? row.fields.map((field) => ({ ...field, options: Array.isArray(field.options) ? [...field.options] : [] }))
    : defaultFields()
  originalStatus.value = row.status
  dialogVisible.value = true
}

async function handleSave() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }

  for (const field of form.fields) {
    if (field.builtin) continue
    const label = (field.label || '').trim()
    if (!label) {
      ElMessage.warning('请填写自定义字段名称')
      return
    }
    if (label.length > 30) {
      ElMessage.warning('字段名称不能超过 30 个字符')
      return
    }
    if (field.type === 'select') {
      const options = (field.options || []).map((opt) => (opt || '').trim())
      if (options.length < 1) {
        ElMessage.warning(`下拉字段「${label}」至少需要 1 个选项`)
        return
      }
      if (options.length > 20) {
        ElMessage.warning(`下拉字段「${label}」最多 20 个选项`)
        return
      }
      if (options.some((opt) => !opt)) {
        ElMessage.warning(`下拉字段「${label}」的选项不能为空`)
        return
      }
      if (options.some((opt) => opt.length > 30)) {
        ElMessage.warning(`下拉字段「${label}」的选项不能超过 30 个字符`)
        return
      }
      if (new Set(options).size !== options.length) {
        ElMessage.warning(`下拉字段「${label}」的选项重复`)
        return
      }
    }
  }

  const payload = {
    name: form.name.trim(),
    category: form.category.trim(),
    amount: form.amount,
    amountLabel: form.amountLabel || null,
    totalQuota: form.totalQuota,
    applyStart: form.applyStart,
    applyEnd: form.applyEnd,
    status: form.status,
    projectType: form.projectType,
    requirePoverty: form.requirePoverty,
    publicityDays: form.publicityDays,
    needPublicity: form.needPublicity,
    fields: form.fields.map((field) => ({
      code: field.code || undefined,
      label: (field.label || '').trim(),
      type: field.type,
      mode: field.mode,
      options: field.type === 'select' ? (field.options || []).map((opt) => (opt || '').trim()) : undefined
    }))
  }

  saving.value = true
  try {
    if (form.id) {
      await updateProject(form.id, payload)
      ElMessage.success('修改成功')
    } else {
      await createProject(payload)
      ElMessage.success('已创建项目')
    }
    dialogVisible.value = false
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}

function openCopy(row) {
  copySource.value = row
  copyForm.name = `${row.name}（复制）`
  copyForm.applyStart = row.applyStart
  copyForm.applyEnd = row.applyEnd
  copyVisible.value = true
}

async function handleCopy() {
  if (!copyForm.name.trim()) {
    ElMessage.warning('请填写项目名称')
    return
  }
  if (!copyForm.applyStart || !copyForm.applyEnd) {
    ElMessage.warning('请选择申请起止时间')
    return
  }
  if (copyForm.applyStart >= copyForm.applyEnd) {
    ElMessage.warning('申请开始时间必须早于截止时间')
    return
  }
  copying.value = true
  try {
    await copyProject(copySource.value.id, {
      name: copyForm.name.trim(),
      applyStart: copyForm.applyStart,
      applyEnd: copyForm.applyEnd
    })
    ElMessage.success('已复制项目')
    copyVisible.value = false
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    copying.value = false
  }
}

async function changeStatus(row, status) {
  const actionText = status === 1 ? '开始申请' : '结束申请'
  try {
    await ElMessageBox.confirm(
      `确定要${actionText}「${row.name}」吗？${status === 1 ? '开始后字段冻结，学生可在申请期内提交申请。' : '结束后学生不能再提交或修改申请。'}`,
      actionText,
      { type: 'warning', confirmButtonText: `确认${actionText}`, cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }

  const payload = {
    name: row.name,
    category: row.category,
    amount: Number(row.amount),
    amountLabel: row.amountLabel || null,
    totalQuota: row.totalQuota,
    applyStart: row.applyStart,
    applyEnd: row.applyEnd,
    status,
    projectType: row.projectType ?? 0,
    requirePoverty: row.requirePoverty ?? 0,
    // 开始申请会走一次 update，必须把现有表单配置原样带回，否则会被重置为默认
    fields: (row.fields || []).map((field) => ({
      code: field.code,
      label: field.label,
      type: field.type,
      mode: field.mode
    }))
  }

  try {
    await updateProject(row.id, payload)
    ElMessage.success(`${actionText}成功`)
    await load()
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

.filter {
  width: 150px;
}

.spacer {
  flex: 1;
}

.time {
  font-size: 13px;
  color: var(--app-text-2);
  line-height: 1.6;
}

.muted {
  font-size: 13px;
  color: var(--app-text-3);
}

.ml {
  margin-left: 6px;
}

.copy-hint {
  font-size: 12px;
  color: var(--app-text-3);
  line-height: 1.6;
}

.field-config {
  width: 100%;
}

.field-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.field-label {
  width: 150px;
}

.field-label.builtin {
  font-size: 13px;
  color: var(--app-text-2);
  background: var(--app-bg);
  border: 1px solid var(--app-border);
  border-radius: 4px;
  padding: 6px 11px;
}

.field-type {
  width: 100px;
}

.field-mode {
  width: 100px;
}

.field-item {
  padding: 10px;
  margin-bottom: 10px;
  border: 1px solid var(--app-border-light);
  border-radius: var(--app-radius-s);
  background: var(--app-surface);
}

.field-item .field-row {
  flex-wrap: wrap;
  margin-bottom: 0;
}

.options-editor {
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed var(--app-border);
}

.options-head {
  margin-bottom: 6px;
  font-size: 12px;
  color: var(--app-text-3);
}

.option-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.option-input {
  max-width: 280px;
}

.publicity-config {
  width: 100%;
}

.publicity-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
}

.sub-label {
  min-width: 70px;
  font-size: 13px;
  color: var(--app-text-2);
}

.hint-inline {
  font-size: 12px;
  color: var(--app-text-3);
}

.full {
  width: 100%;
}

.select-line {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
}

.flex-1 {
  flex: 1;
  min-width: 0;
}

.amount-hint {
  margin-top: 4px;
  line-height: 1.5;
}

.option-manage-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  max-height: 320px;
  overflow-y: auto;
  padding-right: 4px;
}

.option-manage-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.option-amount {
  width: 130px;
  flex-shrink: 0;
}

.option-add-row {
  margin-top: 4px;
  padding-top: 12px;
  border-top: 1px dashed var(--app-border);
}

.option-empty {
  padding: 8px 0;
  font-size: 12px;
  color: var(--app-text-3);
}

.option-dialog-hint {
  margin-top: 12px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--app-text-3);
}
</style>
