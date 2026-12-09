<template>
  <el-card shadow="never" class="page-card">
    <el-alert
      type="info"
      :closable="false"
      show-icon
      class="tip"
      title="组织架构：系 → 班 两层（专业只体现在班级名里）。学生账号的系由所在班级推出；辅导员账号绑定到系，能看到本系所有班。"
    />

    <el-row :gutter="16">
      <el-col :span="10">
        <div class="section-head">
          <span class="section-title">系</span>
          <el-button type="primary" size="small" @click="openDeptDialog()">新增系</el-button>
        </div>
        <el-table :data="departments" border stripe v-loading="loadingDept" empty-text="还没有系">
          <el-table-column prop="name" label="系名称" min-width="140" />
          <el-table-column prop="classCount" label="班级数" width="90" />
          <el-table-column label="操作" width="210">
            <template #default="{ row }">
              <el-button link type="primary" @click="openDeptDialog(row)">改名</el-button>
              <el-button link type="primary" @click="selectDept(row.id)">查看班级</el-button>
              <el-tooltip :disabled="row.canDelete" :content="row.deleteBlockReason || ''">
                <span>
                  <el-button link type="danger" :disabled="!row.canDelete" @click="handleDeleteDept(row)">
                    删除
                  </el-button>
                </span>
              </el-tooltip>
            </template>
          </el-table-column>
        </el-table>
      </el-col>

      <el-col :span="14">
        <div class="section-head">
          <span class="section-title">
            班级<span v-if="activeDept" class="muted"> · {{ activeDept.name }}</span>
          </span>
          <div class="head-actions">
            <el-select v-model="deptFilter" placeholder="全部系" clearable size="small" class="filter" @change="loadClasses">
              <el-option v-for="item in departments" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
            <el-button size="small" @click="openImport">导入学生名单</el-button>
            <el-button type="primary" size="small" @click="openClassDialog()">新增班级</el-button>
          </div>
        </div>
        <el-table :data="classes" border stripe v-loading="loadingClass" empty-text="该系还没有班级">
          <el-table-column prop="className" label="班级名称" min-width="150" />
          <el-table-column prop="departmentName" label="所属系" width="130" />
          <el-table-column prop="studentCount" label="学生数" width="90" />
          <el-table-column label="操作" width="150">
            <template #default="{ row }">
              <el-button link type="primary" @click="openClassDialog(row)">编辑</el-button>
              <el-tooltip :disabled="row.studentCount === 0" :content="`班内还有 ${row.studentCount} 名学生`">
                <span>
                  <el-button link type="danger" :disabled="row.studentCount > 0" @click="handleDeleteClass(row)">
                    删除
                  </el-button>
                </span>
              </el-tooltip>
            </template>
          </el-table-column>
        </el-table>
      </el-col>
    </el-row>
  </el-card>

  <el-dialog v-model="deptVisible" :title="deptForm.id ? '系改名' : '新增系'" width="420px">
    <el-form label-width="80px">
      <el-form-item label="系名称" required>
        <el-input v-model="deptForm.name" maxlength="50" show-word-limit placeholder="如 计算机系" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="deptVisible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="handleSaveDept">保存</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="classVisible" :title="classForm.id ? '编辑班级' : '新增班级'" width="460px">
    <el-form label-width="90px">
      <el-form-item label="班级名称" required>
        <el-input v-model="classForm.name" maxlength="50" show-word-limit placeholder="如 计算机24-3" />
      </el-form-item>
      <el-form-item label="所属系" required>
        <el-select v-model="classForm.departmentId" placeholder="请选择系" class="full">
          <el-option v-for="item in departments" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
      </el-form-item>
    </el-form>
    <div class="hint">改名不会自动改学生账号上的班级，学生仍按账号里的班级归属。</div>
    <template #footer>
      <el-button @click="classVisible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="handleSaveClass">保存</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="importVisible" title="导入学生名单" width="680px" @closed="resetImport">
    <el-alert
      type="info"
      :closable="false"
      show-icon
      class="tip"
      title="只导学生：账号 = 学号，密码统一 123456；班级必须先在组织架构登记；已存在的账号会跳过，不覆盖现有资料。"
    />

    <div class="import-actions">
      <el-button @click="handleDownloadTemplate">下载模板</el-button>
      <el-button @click="fileInputRef.click()">选择 Excel</el-button>
      <input
        ref="fileInputRef"
        type="file"
        accept=".xlsx,.xls"
        class="hidden-file"
        @change="handleFileInput"
      />
      <span class="muted">{{ selectedFileName || '未选择文件' }}</span>
    </div>
    <div class="hint">单次最多 500 行、文件不超过 2MB；模板列为 学号 / 姓名 / 班级 / 手机号（选填）。</div>

    <template v-if="importResult">
      <el-divider />
      <el-descriptions :column="4" border size="small">
        <el-descriptions-item label="总行数">{{ importResult.total }}</el-descriptions-item>
        <el-descriptions-item label="成功">{{ importResult.successCount }}</el-descriptions-item>
        <el-descriptions-item label="跳过">{{ importResult.skippedCount }}</el-descriptions-item>
        <el-descriptions-item label="失败">{{ importResult.failedCount }}</el-descriptions-item>
      </el-descriptions>

      <template v-if="importResult.skipped.length">
        <div class="small-title">跳过的行（账号已存在）</div>
        <el-table :data="importResult.skipped" border size="small" max-height="180">
          <el-table-column prop="rowNum" label="行号" width="70" />
          <el-table-column prop="studentNo" label="学号" width="130" />
          <el-table-column prop="realName" label="姓名" width="100" />
          <el-table-column prop="reason" label="原因" min-width="180" />
        </el-table>
      </template>

      <template v-if="importResult.failed.length">
        <div class="small-title">失败的行</div>
        <el-table :data="importResult.failed" border size="small" max-height="180">
          <el-table-column prop="rowNum" label="行号" width="70" />
          <el-table-column prop="studentNo" label="学号" width="130" />
          <el-table-column prop="realName" label="姓名" width="100" />
          <el-table-column prop="reason" label="原因" min-width="180" />
        </el-table>
      </template>
    </template>

    <template #footer>
      <el-button @click="importVisible = false">关闭</el-button>
      <el-button type="primary" :loading="importing" :disabled="!selectedFile" @click="handleImport">
        开始导入
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import {
  createClass,
  createDepartment,
  deleteClass,
  deleteDepartment,
  listClasses,
  listDepartments,
  renameDepartment,
  updateClass
} from '@/api/org'
import { downloadStudentTemplate, importStudents } from '@/api/user'

const departments = ref([])
const classes = ref([])
const deptFilter = ref(null)
const activeDept = ref(null)
const loadingDept = ref(false)
const loadingClass = ref(false)
const saving = ref(false)

const deptVisible = ref(false)
const deptForm = reactive({ id: null, name: '' })
const classVisible = ref(false)
const classForm = reactive({ id: null, name: '', departmentId: null })

const importVisible = ref(false)
const importing = ref(false)
const fileInputRef = ref(null)
const selectedFile = ref(null)
const selectedFileName = ref('')
const importResult = ref(null)

onMounted(async () => {
  await Promise.all([loadDepartments(), loadClasses()])
})

async function loadDepartments() {
  loadingDept.value = true
  try {
    departments.value = await listDepartments()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loadingDept.value = false
  }
}

async function loadClasses() {
  loadingClass.value = true
  try {
    classes.value = await listClasses({ departmentId: deptFilter.value ?? undefined })
    activeDept.value = departments.value.find((item) => item.id === deptFilter.value) || null
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loadingClass.value = false
  }
}

function selectDept(id) {
  deptFilter.value = id
  loadClasses()
}

function openDeptDialog(row) {
  deptForm.id = row ? row.id : null
  deptForm.name = row ? row.name : ''
  deptVisible.value = true
}

async function handleSaveDept() {
  if (!deptForm.name.trim()) {
    ElMessage.warning('请填写系名称')
    return
  }
  saving.value = true
  try {
    if (deptForm.id) {
      await renameDepartment(deptForm.id, { name: deptForm.name.trim() })
      ElMessage.success('已改名')
    } else {
      await createDepartment({ name: deptForm.name.trim() })
      ElMessage.success('已新增系')
    }
    deptVisible.value = false
    await Promise.all([loadDepartments(), loadClasses()])
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}

function openClassDialog(row) {
  classForm.id = row ? row.id : null
  classForm.name = row ? row.className : ''
  classForm.departmentId = row ? row.departmentId : deptFilter.value
  classVisible.value = true
}

async function handleSaveClass() {
  if (!classForm.name.trim()) {
    ElMessage.warning('请填写班级名称')
    return
  }
  if (!classForm.departmentId) {
    ElMessage.warning('请选择所属系')
    return
  }
  saving.value = true
  try {
    const payload = { name: classForm.name.trim(), departmentId: classForm.departmentId }
    if (classForm.id) {
      await updateClass(classForm.id, payload)
      ElMessage.success('已保存')
    } else {
      await createClass(payload)
      ElMessage.success('已新增班级')
    }
    classVisible.value = false
    await Promise.all([loadDepartments(), loadClasses()])
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}

async function handleDeleteDept(row) {
  try {
    await ElMessageBox.confirm(`确定删除系「${row.name}」吗？`, '删除系', { type: 'warning' })
  } catch (e) {
    return
  }
  try {
    await deleteDepartment(row.id)
    ElMessage.success('已删除')
    if (activeDept.value && activeDept.value.id === row.id) {
      activeDept.value = null
    }
    if (deptFilter.value === row.id) {
      deptFilter.value = null
    }
    await Promise.all([loadDepartments(), loadClasses()])
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function handleDeleteClass(row) {
  try {
    await ElMessageBox.confirm(`确定删除班级「${row.className}」吗？`, '删除班级', { type: 'warning' })
  } catch (e) {
    return
  }
  try {
    await deleteClass(row.id)
    ElMessage.success('已删除')
    await Promise.all([loadDepartments(), loadClasses()])
  } catch (e) {
    ElMessage.error(e.message)
  }
}

function openImport() {
  resetImport()
  importVisible.value = true
}

function resetImport() {
  selectedFile.value = null
  selectedFileName.value = ''
  importResult.value = null
}

function handleFileInput(event) {
  const file = event.target.files && event.target.files[0]
  event.target.value = ''
  if (!file) return
  const name = file.name.toLowerCase()
  if (!name.endsWith('.xlsx') && !name.endsWith('.xls')) {
    ElMessage.warning('只支持 .xlsx / .xls 格式')
    return
  }
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.warning('Excel 文件不能超过 2MB')
    return
  }
  selectedFile.value = file
  selectedFileName.value = file.name
  importResult.value = null
}

async function handleDownloadTemplate() {
  try {
    const response = await downloadStudentTemplate()
    const blob = new Blob([response.data], {
      type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
    })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = '学生名单导入模板.xlsx'
    link.click()
    URL.revokeObjectURL(url)
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function handleImport() {
  if (!selectedFile.value) {
    ElMessage.warning('请先选择 Excel 文件')
    return
  }
  importing.value = true
  try {
    const result = await importStudents(selectedFile.value)
    importResult.value = result
    if (result.successCount > 0) {
      ElMessage.success(`成功导入 ${result.successCount} 个学生`)
    } else {
      ElMessage.warning('没有新增账号，请看下方明细')
    }
    await Promise.all([loadDepartments(), loadClasses()])
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    importing.value = false
  }
}
</script>

<style scoped>
.page-card {
  border-radius: 10px;
}

.tip {
  margin-bottom: 16px;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.section-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.head-actions {
  display: flex;
  gap: 8px;
  align-items: center;
}

.filter {
  width: 140px;
}

.muted {
  font-size: 12px;
  color: #909399;
  font-weight: normal;
}

.hint {
  font-size: 12px;
  color: #909399;
}

.import-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 16px;
}

.hidden-file {
  display: none;
}

.small-title {
  margin: 14px 0 8px;
  font-size: 13px;
  font-weight: 600;
  color: #606266;
}

.full {
  width: 100%;
}
</style>
