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
      <el-col :xs="24" :md="10">
        <div class="section-head">
          <span class="section-title">系</span>
          <el-button type="primary" size="small" @click="openDeptDialog()">新增系</el-button>
        </div>
        <el-table :data="departments" v-loading="loadingDept" empty-text="还没有系">
          <el-table-column prop="name" label="系名称" min-width="140" show-overflow-tooltip />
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

      <el-col :xs="24" :md="14">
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
        <el-table :data="classes" v-loading="loadingClass" empty-text="该系还没有班级">
          <el-table-column prop="className" label="班级名称" min-width="150" show-overflow-tooltip />
          <el-table-column prop="departmentName" label="所属系" width="130" show-overflow-tooltip />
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

    <el-divider />

    <div class="section-head">
      <span class="section-title">学生管理</span>
      <div class="head-actions">
        <el-input
          v-model="studentKeyword"
          placeholder="学号 / 姓名 / 账号"
          clearable
          size="small"
          class="filter"
          @keyup.enter="handleStudentSearch"
        />
        <el-select
          v-model="studentClassFilter"
          placeholder="全部班级"
          clearable
          filterable
          size="small"
          class="filter"
          @change="handleStudentSearch"
        >
          <el-option v-for="item in allClasses" :key="item.id" :label="item.className" :value="item.className" />
        </el-select>
        <el-select
          v-model="studentStatusFilter"
          placeholder="全部状态"
          clearable
          size="small"
          class="filter"
          @change="handleStudentSearch"
        >
          <el-option label="正常" :value="0" />
          <el-option label="停用" :value="1" />
        </el-select>
        <el-button size="small" :loading="loadingStudent" @click="handleStudentSearch">查询</el-button>
      </div>
    </div>

    <el-table :data="students" v-loading="loadingStudent" empty-text="没有符合条件的学生">
      <el-table-column prop="studentNo" label="学号" width="130" />
      <el-table-column prop="realName" label="姓名" width="110" />
      <el-table-column prop="className" label="班级" min-width="140" show-overflow-tooltip />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'info' : 'success'" effect="light">
            {{ row.statusText }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="300">
        <template #default="{ row }">
          <el-button link type="primary" @click="openTransferDialog(row)">转班</el-button>
          <el-button link type="primary" @click="openResetDialog(row)">重置密码</el-button>
          <el-button
            link
            :type="row.status === 1 ? 'success' : 'warning'"
            @click="handleToggleStudentStatus(row)"
          >
            {{ row.status === 1 ? '启用' : '停用' }}
          </el-button>
          <el-button link type="danger" @click="handleDeleteStudent(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination
        v-model:current-page="studentPage"
        :page-size="studentPageSize"
        :total="studentTotal"
        layout="total, prev, pager, next"
        @current-change="loadStudents"
      />
    </div>

    <el-divider />

    <div class="section-head">
      <span class="section-title">辅导员账号</span>
      <span class="muted">管理员可重置辅导员密码；重置后旧 token 失效，下次登录需先改密</span>
    </div>
    <el-table :data="counselors" v-loading="loadingCounselors" empty-text="暂无辅导员账号">
      <el-table-column prop="realName" label="姓名" width="120" />
      <el-table-column prop="username" label="账号" width="140" />
      <el-table-column prop="departmentName" label="所属系" width="140" show-overflow-tooltip />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'info' : 'success'" effect="light">
            {{ row.statusText }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button link type="primary" @click="openResetDialog(row)">重置密码</el-button>
        </template>
      </el-table-column>
    </el-table>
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
      <span class="muted">先下载模板填写，或直接拖入已有 Excel</span>
      <input
        ref="fileInputRef"
        type="file"
        accept=".xlsx,.xls"
        class="hidden-file"
        @change="handleFileInput"
      />
    </div>

    <div
      class="drop-zone"
      :class="{ dragging }"
      role="button"
      tabindex="0"
      @click="fileInputRef.click()"
      @keydown.enter.prevent="fileInputRef.click()"
      @keydown.space.prevent="fileInputRef.click()"
      @dragenter.prevent="dragging = true"
      @dragover.prevent="dragging = true"
      @dragleave.prevent="handleDragLeave"
      @drop.prevent="handleFileDrop"
    >
      <div class="drop-title">把 Excel 拖到此处，或<span class="drop-link">点击选择文件</span></div>
      <div class="drop-sub">支持 .xlsx / .xls，单个文件不超过 2MB；单次最多 500 行</div>
      <div v-if="selectedFileName" class="drop-file">已选择：{{ selectedFileName }}</div>
      <div v-else class="drop-file muted">未选择文件</div>
    </div>
    <div class="hint">模板列为 学号 / 姓名 / 班级 / 手机号（选填）。</div>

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

  <el-dialog v-model="transferVisible" title="学生转班" width="440px">
    <el-form label-width="80px">
      <el-form-item label="学生">
        <span>{{ transferForm.realName }}（{{ transferForm.username }}）</span>
      </el-form-item>
      <el-form-item label="目标班级" required>
        <el-select v-model="transferForm.className" placeholder="请选择班级" filterable class="full">
          <el-option v-for="item in allClasses" :key="item.id" :label="item.className" :value="item.className" />
        </el-select>
      </el-form-item>
    </el-form>
    <div class="hint">只改当前班级归属，历史申请不会迁移；跨系转班会影响名额与统计口径。</div>
    <template #footer>
      <el-button @click="transferVisible = false">取消</el-button>
      <el-button type="primary" :loading="transferSaving" @click="handleTransferSave">保存</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="resetVisible" title="重置密码" width="460px">
    <el-form label-width="90px">
      <el-form-item label="账号">
        <span>{{ resetForm.realName }}（{{ resetForm.username }}）</span>
      </el-form-item>
      <el-form-item label="新密码">
        <el-input
          v-model="resetForm.newPassword"
          maxlength="20"
          show-password
          placeholder="留空则重置为默认密码 123456"
        />
      </el-form-item>
    </el-form>
    <div class="hint">
      重置后该账号旧 token 立即失效，下次登录需先修改密码；指定新密码时要求 6-20 位且同时包含字母和数字。
    </div>
    <template #footer>
      <el-button @click="resetVisible = false">取消</el-button>
      <el-button type="primary" :loading="resetSaving" @click="handleResetSave">确定重置</el-button>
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
import {
  deleteStudent,
  downloadStudentTemplate,
  importStudents,
  pageStudents,
  resetUserPassword,
  transferStudentClass,
  updateStudentStatus
} from '@/api/user'

const departments = ref([])
const classes = ref([])
const allClasses = ref([])
const deptFilter = ref(null)
const activeDept = ref(null)
const loadingDept = ref(false)
const loadingClass = ref(false)
const saving = ref(false)

const students = ref([])
const studentKeyword = ref('')
const studentClassFilter = ref(null)
const studentStatusFilter = ref(null)
const studentPage = ref(1)
const studentPageSize = 10
const studentTotal = ref(0)
const loadingStudent = ref(false)
const transferVisible = ref(false)
const transferSaving = ref(false)
const transferForm = reactive({ id: null, username: '', realName: '', className: '' })

const counselors = ref([])
const loadingCounselors = ref(false)
const resetVisible = ref(false)
const resetSaving = ref(false)
const resetForm = reactive({ id: null, username: '', realName: '', newPassword: '' })

const deptVisible = ref(false)
const deptForm = reactive({ id: null, name: '' })
const classVisible = ref(false)
const classForm = reactive({ id: null, name: '', departmentId: null })

const importVisible = ref(false)
const importing = ref(false)
const dragging = ref(false)
const fileInputRef = ref(null)
const selectedFile = ref(null)
const selectedFileName = ref('')
const importResult = ref(null)

onMounted(async () => {
  await Promise.all([loadDepartments(), loadClasses(), loadAllClasses()])
  await Promise.all([loadStudents(), loadCounselors()])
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

async function loadAllClasses() {
  try {
    allClasses.value = await listClasses({})
  } catch (e) {
    ElMessage.error(e.message)
  }
}

function selectDept(id) {
  deptFilter.value = id
  loadClasses()
}

async function loadStudents() {
  loadingStudent.value = true
  try {
    const data = await pageStudents({
      keyword: studentKeyword.value || undefined,
      className: studentClassFilter.value || undefined,
      status: studentStatusFilter.value ?? undefined,
      page: studentPage.value,
      size: studentPageSize
    })
    students.value = data.records || []
    studentTotal.value = data.total || 0
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loadingStudent.value = false
  }
}

function handleStudentSearch() {
  studentPage.value = 1
  loadStudents()
}

async function loadCounselors() {
  loadingCounselors.value = true
  try {
    const data = await pageStudents({ role: 2, page: 1, size: 100 })
    counselors.value = data.records || []
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loadingCounselors.value = false
  }
}

function openResetDialog(row) {
  resetForm.id = row.id
  resetForm.username = row.username
  resetForm.realName = row.realName
  resetForm.newPassword = ''
  resetVisible.value = true
}

async function handleResetSave() {
  const pwd = resetForm.newPassword.trim()
  if (pwd && (pwd.length < 6 || pwd.length > 20 || /\s/.test(pwd)
      || !/[A-Za-z]/.test(pwd) || !/[0-9]/.test(pwd))) {
    ElMessage.warning('新密码需 6-20 位且同时包含字母和数字，不能含空格')
    return
  }
  try {
    await ElMessageBox.confirm(
      `确定重置「${resetForm.realName}」的密码吗？重置后该账号旧登录立即失效，下次登录需先修改密码。`,
      '重置密码',
      { type: 'warning', confirmButtonText: '确定重置', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  resetSaving.value = true
  try {
    await resetUserPassword(resetForm.id, pwd)
    ElMessage.success(pwd ? '已重置为指定密码' : '已重置为默认密码')
    resetVisible.value = false
    await Promise.all([loadStudents(), loadCounselors()])
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    resetSaving.value = false
  }
}

function openTransferDialog(row) {
  transferForm.id = row.id
  transferForm.username = row.username
  transferForm.realName = row.realName
  transferForm.className = row.className
  transferVisible.value = true
}

async function handleTransferSave() {
  if (!transferForm.className) {
    ElMessage.warning('请选择目标班级')
    return
  }
  transferSaving.value = true
  try {
    await transferStudentClass(transferForm.id, transferForm.className)
    ElMessage.success('转班成功')
    transferVisible.value = false
    await Promise.all([loadStudents(), loadClasses()])
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    transferSaving.value = false
  }
}

async function handleToggleStudentStatus(row) {
  const target = row.status === 1 ? 0 : 1
  const action = target === 1 ? '停用' : '启用'
  try {
    await ElMessageBox.confirm(
      target === 1
        ? `确定停用学生「${row.realName}」的账号吗？停用后不能登录、旧登录立即失效，历史数据保留。`
        : `确定启用学生「${row.realName}」的账号吗？启用后可重新登录，密码不变。`,
      `${action}学生`,
      { type: 'warning', confirmButtonText: `确认${action}`, cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  try {
    await updateStudentStatus(row.id, target)
    ElMessage.success(`${action}成功`)
    await loadStudents()
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function handleDeleteStudent(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除学生「${row.realName}」吗？删除不可恢复；有申请/申诉/认定记录时会被拒绝，建议优先停用。`,
      '删除学生',
      { type: 'warning', confirmButtonText: '确认删除', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  try {
    await deleteStudent(row.id)
    ElMessage.success('已删除')
    await Promise.all([loadStudents(), loadClasses()])
  } catch (e) {
    ElMessage.error(e.message)
  }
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
    await Promise.all([loadDepartments(), loadClasses(), loadAllClasses()])
    await loadStudents()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}

async function handleDeleteDept(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除系「${row.name}」吗？删除不可恢复，仅空系（无班级、无名额、无辅导员）可删除。`,
      '删除系',
      { type: 'warning', confirmButtonText: '确认删除', cancelButtonText: '取消' }
    )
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
    await ElMessageBox.confirm(
      `确定删除班级「${row.className}」吗？删除不可恢复，仅班内无学生时可删除。`,
      '删除班级',
      { type: 'warning', confirmButtonText: '确认删除', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  try {
    await deleteClass(row.id)
    ElMessage.success('已删除')
    await Promise.all([loadDepartments(), loadClasses(), loadAllClasses()])
    await loadStudents()
  } catch (e) {
    ElMessage.error(e.message)
  }
}

function openImport() {
  resetImport()
  importVisible.value = true
}

function resetImport() {
  dragging.value = false
  selectedFile.value = null
  selectedFileName.value = ''
  importResult.value = null
}

function applyFile(file) {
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

function handleFileInput(event) {
  const file = event.target.files && event.target.files[0]
  event.target.value = ''
  applyFile(file)
}

function handleDragLeave(event) {
  if (event.target === event.currentTarget) {
    dragging.value = false
  }
}

function handleFileDrop(event) {
  dragging.value = false
  const files = event.dataTransfer && event.dataTransfer.files
  if (!files || !files.length) return
  if (files.length > 1) {
    ElMessage.warning('一次只能导入一个文件，已取第一个')
  }
  applyFile(files[0])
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
      ElMessage.success(`已导入 ${result.successCount} 名学生`)
    } else {
      ElMessage.warning('没有新增账号，请看下方明细')
    }
    await Promise.all([loadDepartments(), loadClasses(), loadAllClasses()])
    await loadStudents()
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
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 10px;
}

.section-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--app-text);
}

.head-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}

.filter {
  width: 140px;
}

.muted {
  font-size: 12px;
  color: var(--app-text-3);
  font-weight: normal;
}

.hint {
  font-size: 12px;
  color: var(--app-text-3);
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

.drop-zone {
  margin-top: 12px;
  padding: 22px 16px;
  border: 1px dashed var(--app-text-3);
  border-radius: 8px;
  background: var(--app-bg);
  text-align: center;
  cursor: pointer;
  transition: border-color 0.2s, background 0.2s;
}

.drop-zone:hover,
.drop-zone.dragging {
  border-color: var(--app-primary);
  background: var(--app-primary-weak);
}

.drop-title {
  font-size: 14px;
  color: var(--app-text);
}

.drop-link {
  margin-left: 4px;
  color: var(--app-primary);
}

.drop-sub {
  margin-top: 6px;
  font-size: 12px;
  color: var(--app-text-3);
}

.drop-file {
  margin-top: 10px;
  font-size: 13px;
  color: var(--app-text);
}

.small-title {
  margin: 14px 0 8px;
  font-size: 13px;
  font-weight: 600;
  color: var(--app-text-2);
}

.full {
  width: 100%;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}

@media (max-width: 640px) {
  .head-actions,
  .head-actions .filter {
    width: 100%;
  }
}
</style>
