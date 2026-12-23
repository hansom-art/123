<template>
  <el-card shadow="never" class="page-card">
    <PageHeader title="学生账号" description="分页查看学生账号、重置密码，管理员可按班批量停用/启用" />
    <el-alert type="info" :closable="false" show-icon class="tip" :title="scopeTip" />

    <FilterBar class="toolbar">
      <el-radio-group v-model="statusTab" @change="handleStatusTabChange">
        <el-radio-button :label="0">正常学生</el-radio-button>
        <el-radio-button :label="1">已停用</el-radio-button>
      </el-radio-group>
      <el-input
        v-model="keyword"
        placeholder="学号 / 姓名 / 账号"
        clearable
        class="filter-input"
        @keyup.enter="handleSearch"
      />
      <el-select v-model="classFilter" placeholder="全部班级" clearable filterable class="filter" @change="handleSearch">
        <el-option v-for="item in classes" :key="item.id" :label="item.className" :value="item.className" />
      </el-select>
      <el-button @click="handleSearch">查询</el-button>
      <div class="spacer"></div>
      <el-button type="warning" plain @click="openBatchDialog">按班批量重置密码</el-button>
      <el-button v-if="isAdmin && statusTab === 0" type="danger" plain @click="openStatusDialog(1)">
        按班批量停用
      </el-button>
      <el-button v-if="isAdmin && statusTab === 1" type="success" plain @click="openStatusDialog(0)">
        按班批量启用
      </el-button>
    </FilterBar>

    <SkeletonTable v-if="loading && students.length === 0" :rows="5" :columns="5" />
    <el-table v-else-if="students.length" :data="students" v-loading="loading">
      <el-table-column prop="studentNo" label="学号" width="130" />
      <el-table-column prop="realName" label="姓名" width="110" />
      <el-table-column prop="className" label="班级" min-width="140" />
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'info' : 'success'" effect="light">
            {{ row.statusText }}
          </el-tag>
          <el-tag
            v-if="row.locked"
            type="danger"
            effect="plain"
            class="lock-tag"
            :title="row.lockedUntil ? `锁定至 ${formatDateTime(row.lockedUntil)}` : '账号已锁定'"
          >
            已锁定
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="210">
        <template #default="{ row }">
          <el-button link type="primary" @click="openResetDialog(row)">重置密码</el-button>
          <el-button
            v-if="isAdmin && row.locked"
            link
            type="warning"
            @click="handleUnlockStudent(row)"
          >
            解锁
          </el-button>
          <el-button v-if="isAdmin && statusTab === 1" link type="success" @click="handleEnableStudent(row)">
            启用
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    <EmptyState
      v-else
      :title="statusTab === 1 ? '没有已停用的学生' : '没有符合条件的学生'"
      :description="statusTab === 1 ? '当前没有已停用的学生账号' : '可调整关键词或班级筛选后重试'"
      :action-text="statusTab === 0 ? '清空筛选' : ''"
      @action="clearFilter"
    />

    <div class="pager">
      <el-pagination
        v-model:current-page="page"
        :page-size="pageSize"
        :total="total"
        layout="total, prev, pager, next"
        @current-change="loadStudents"
      />
    </div>
  </el-card>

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

  <el-dialog v-model="batchVisible" title="按班级批量重置密码" width="460px">
    <el-alert
      type="warning"
      :closable="false"
      show-icon
      class="tip"
      title="该班全部学生的密码会被重置为默认密码 123456，旧登录立即失效，下次登录需先修改密码。"
    />
    <el-form label-width="80px">
      <el-form-item label="班级" required>
        <el-select v-model="batchClassName" placeholder="请选择班级" filterable class="full">
          <el-option v-for="item in classes" :key="item.id" :label="item.className" :value="item.className" />
        </el-select>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="batchVisible = false">取消</el-button>
      <el-button type="warning" :loading="batchSaving" @click="handleBatchReset">确定批量重置</el-button>
    </template>
  </el-dialog>

  <el-dialog
    v-model="statusVisible"
    :title="statusTarget === 1 ? '按班级批量停用' : '按班级批量启用'"
    width="460px"
  >
    <el-alert
      type="warning"
      :closable="false"
      show-icon
      class="tip"
      :title="statusTarget === 1
        ? '该班全部学生将被停用：不能登录、旧登录立即失效，历史数据保留；可在「已停用」页签查看并重新启用。'
        : '该班已停用学生将恢复为正常，可重新登录（密码不变）。'"
    />
    <el-form label-width="80px">
      <el-form-item label="班级" required>
        <el-select v-model="batchStatusClass" placeholder="请选择班级" filterable class="full">
          <el-option v-for="item in classes" :key="item.id" :label="item.className" :value="item.className" />
        </el-select>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="statusVisible = false">取消</el-button>
      <el-button
        :type="statusTarget === 1 ? 'danger' : 'primary'"
        :loading="statusSaving"
        @click="handleBatchStatus"
      >
        {{ statusTarget === 1 ? '确定停用' : '确定启用' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useUserStore } from '@/store/user'
import { listClasses } from '@/api/org'
import {
  batchUpdateStudentStatus,
  pageStudents,
  resetStudentsByClass,
  resetUserPassword,
  unlockUserAccount,
  updateStudentStatus
} from '@/api/user'
import { formatDateTime } from '@/utils/format'
import PageHeader from '@/components/PageHeader.vue'
import FilterBar from '@/components/FilterBar.vue'
import EmptyState from '@/components/EmptyState.vue'
import SkeletonTable from '@/components/SkeletonTable.vue'

const userStore = useUserStore()
const isAdmin = computed(() => userStore.role === 3)
const scopeTip = computed(() =>
  isAdmin.value
    ? '管理员可查看全院学生并重置密码；默认只显示正常学生，已停用学生放在「已停用」页签单独查看。'
    : '辅导员只能查看和重置本系学生密码；默认只显示正常学生，已停用学生放在「已停用」页签单独查看。'
)

const classes = ref([])
const students = ref([])
const keyword = ref('')
const classFilter = ref(null)
const statusTab = ref(0)
const page = ref(1)
const pageSize = 10
const total = ref(0)
const loading = ref(false)

const resetVisible = ref(false)
const resetSaving = ref(false)
const resetForm = reactive({ id: null, username: '', realName: '', newPassword: '' })

const batchVisible = ref(false)
const batchSaving = ref(false)
const batchClassName = ref(null)

const statusVisible = ref(false)
const statusSaving = ref(false)
const statusTarget = ref(1)
const batchStatusClass = ref(null)

onMounted(async () => {
  await Promise.all([loadClasses(), loadStudents()])
})

async function loadClasses() {
  try {
    const params = isAdmin.value ? {} : { departmentId: userStore.departmentId ?? undefined }
    classes.value = await listClasses(params)
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function loadStudents() {
  loading.value = true
  try {
    const data = await pageStudents({
      keyword: keyword.value || undefined,
      className: classFilter.value || undefined,
      status: statusTab.value,
      page: page.value,
      size: pageSize
    })
    students.value = data.records || []
    total.value = data.total || 0
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  page.value = 1
  loadStudents()
}

function handleStatusTabChange() {
  page.value = 1
  loadStudents()
}

function clearFilter() {
  keyword.value = ''
  classFilter.value = null
  page.value = 1
  loadStudents()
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
      `确定重置学生「${resetForm.realName}」的密码吗？重置后该账号旧登录立即失效，下次登录需先修改密码。`,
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
    await loadStudents()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    resetSaving.value = false
  }
}

function openBatchDialog() {
  batchClassName.value = classFilter.value || null
  batchVisible.value = true
}

async function handleBatchReset() {
  if (!batchClassName.value) {
    ElMessage.warning('请选择班级')
    return
  }
  try {
    await ElMessageBox.confirm(
      `确定把「${batchClassName.value}」全部学生的密码重置为 123456 吗？重置后这些学生需要重新登录并修改密码。`,
      '按班批量重置密码',
      { type: 'warning', confirmButtonText: '确认重置', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  batchSaving.value = true
  try {
    const result = await resetStudentsByClass(batchClassName.value)
    ElMessage.success('已批量重置密码')
    batchVisible.value = false
    await loadStudents()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    batchSaving.value = false
  }
}

function openStatusDialog(target) {
  statusTarget.value = target
  batchStatusClass.value = classFilter.value || null
  statusVisible.value = true
}

async function handleBatchStatus() {
  if (!batchStatusClass.value) {
    ElMessage.warning('请选择班级')
    return
  }
  const actionText = statusTarget.value === 1 ? '停用' : '启用'
  try {
    await ElMessageBox.confirm(
      statusTarget.value === 1
        ? `确定停用「${batchStatusClass.value}」全部学生吗？停用后这些学生不能登录、旧登录立即失效，历史数据保留。`
        : `确定启用「${batchStatusClass.value}」全部已停用学生吗？启用后学生可重新登录（密码不变）。`,
      `按班批量${actionText}`,
      { type: 'warning', confirmButtonText: `确认${actionText}`, cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  statusSaving.value = true
  try {
    const result = await batchUpdateStudentStatus(batchStatusClass.value, statusTarget.value)
    if (result.count === 0) {
      ElMessage.info(`该班已全部为${result.statusText}状态`)
    } else {
      ElMessage.success(`已${actionText} ${result.count} 名学生`)
    }
    statusVisible.value = false
    await loadStudents()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    statusSaving.value = false
  }
}

async function handleEnableStudent(row) {
  try {
    await ElMessageBox.confirm(`确定启用学生「${row.realName}」的账号吗？启用后可重新登录，密码不变。`, '启用学生', {
      type: 'warning', confirmButtonText: '确认启用', cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  try {
    await updateStudentStatus(row.id, 0)
    ElMessage.success('已启用')
    await loadStudents()
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function handleUnlockStudent(row) {
  try {
    await ElMessageBox.confirm(
      `确定解锁「${row.realName}」（${row.studentNo || row.username}）吗？解锁后清零失败次数，可立即重新登录。`,
      '解锁账号',
      { type: 'warning', confirmButtonText: '确认解锁', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  try {
    await unlockUserAccount(row.id)
    ElMessage.success('已解锁')
    await loadStudents()
  } catch (e) {
    ElMessage.error(e.message)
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

.toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}

.filter-input {
  width: 220px;
}

.filter {
  width: 170px;
}

.spacer {
  flex: 1;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}

.hint {
  font-size: 12px;
  color: var(--app-text-3);
}

.full {
  width: 100%;
}

.lock-tag {
  margin-left: 6px;
}
</style>
