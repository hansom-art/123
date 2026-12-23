<template>
  <div class="print-page">
    <div class="print-toolbar no-print">
      <el-button @click="goBack">返回</el-button>
      <el-button type="primary" @click="doPrint">打印 / 另存为 PDF</el-button>
    </div>

    <div v-if="error" class="print-error no-print">
      <el-alert :title="error" type="error" :closable="false" show-icon />
    </div>

    <div v-loading="loading" class="sheet">
      <template v-if="detail">
        <header class="sheet-header">
          <h1 class="sheet-title">{{ sheetTitle }}</h1>
          <div class="sheet-meta">
            <span>申请编号：{{ detail.id }}</span>
            <span>打印日期：{{ printDate }}</span>
          </div>
        </header>

        <section class="section">
          <h2 class="section-title">一、学生与项目信息</h2>
          <table class="info-table">
            <tbody>
              <tr>
                <th>姓名</th>
                <td>{{ detail.realName || '—' }}</td>
                <th>学号</th>
                <td>{{ detail.studentNo || '—' }}</td>
              </tr>
              <tr>
                <th>班级</th>
                <td>{{ detail.className || '—' }}</td>
                <th>项目类型</th>
                <td>{{ detail.projectType === 1 ? '家庭经济困难建档' : '奖助学金' }}</td>
              </tr>
              <tr>
                <th>评审项目</th>
                <td colspan="3">{{ detail.projectName || '—' }}</td>
              </tr>
              <tr>
                <th>提交时间</th>
                <td>{{ formatDateTime(detail.createdAt) }}</td>
                <th>当前状态</th>
                <td>{{ detail.statusText || '—' }}</td>
              </tr>
            </tbody>
          </table>
        </section>

        <section class="section">
          <h2 class="section-title">二、申请理由</h2>
          <div class="text-block">{{ detail.reason || '（未填写）' }}</div>
        </section>

        <section v-if="otherFormValues.length" class="section">
          <h2 class="section-title">三、申请表单项</h2>
          <table class="info-table">
            <tbody>
              <tr v-for="item in otherFormValues" :key="item.code">
                <th>{{ item.label }}</th>
                <td class="pre-wrap">{{ item.value || '—' }}</td>
              </tr>
            </tbody>
          </table>
        </section>

        <section class="section">
          <h2 class="section-title">{{ otherFormValues.length ? '四' : '三' }}、证明材料清单</h2>
          <div v-if="detail.materialPaths && detail.materialPaths.length" class="material-list">
            <div v-for="(path, index) in detail.materialPaths" :key="path" class="material-row">
              <span>材料 {{ index + 1 }}</span>
              <el-button link type="primary" class="no-print" @click="handleDownload(index)">
                下载查看
              </el-button>
            </div>
          </div>
          <div v-else class="text-block muted">未上传证明材料</div>
        </section>

        <section class="section">
          <h2 class="section-title">{{ otherFormValues.length ? '五' : '四' }}、审核意见与认定结果</h2>
          <table class="info-table">
            <tbody>
              <tr>
                <th>审核状态</th>
                <td>{{ detail.statusText || '—' }}</td>
                <th>认定等级</th>
                <td>{{ detail.finalLevel >= 1 ? detail.finalLevelText : '未认定' }}</td>
              </tr>
              <tr v-if="detail.projectType === 0">
                <th>机器预审</th>
                <td>{{ detail.autoReviewStatusText || '未预审' }}</td>
                <th>预审时间</th>
                <td>{{ detail.autoReviewedAt ? formatDateTime(detail.autoReviewedAt) : '—' }}</td>
              </tr>
              <tr v-if="detail.projectType === 0 && detail.autoReviewReason">
                <th>预审提示</th>
                <td colspan="3" class="pre-wrap">{{ detail.autoReviewReason }}</td>
              </tr>
              <tr v-if="detail.rejectReason">
                <th>驳回原因</th>
                <td colspan="3" class="pre-wrap">{{ detail.rejectReason }}</td>
              </tr>
            </tbody>
          </table>
        </section>

        <section class="section sign-area">
          <table class="sign-table">
            <tbody>
              <tr>
                <th>辅导员意见</th>
                <td>
                  <div class="sign-line">签字：</div>
                  <div class="sign-line">日期：　　年　　月　　日</div>
                </td>
                <th>院系意见</th>
                <td>
                  <div class="sign-line">签字（盖章）：</div>
                  <div class="sign-line">日期：　　年　　月　　日</div>
                </td>
              </tr>
            </tbody>
          </table>
        </section>

        <footer class="sheet-footer">
          <span>本表由奖助学金评审流程管理系统生成</span>
          <span>打印时间：{{ printDateTime }}</span>
        </footer>
      </template>
      <div v-else-if="!loading && !error" class="text-block muted">未找到申请记录</div>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getApplication } from '@/api/application'
import { downloadMaterial } from '@/api/file'
import { materialBlob, materialDownloadName, saveBlob } from '@/utils/file'
import { formatDateTime } from '@/utils/format'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const error = ref('')
const detail = ref(null)

const sheetTitle = computed(() => {
  if (!detail.value) return '申请审批表'
  return detail.value.projectType === 1 ? '家庭经济困难学生认定审批表' : '奖助学金评审申请审批表'
})

function pad(value) {
  return String(value).padStart(2, '0')
}

const now = new Date()
const printDate = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`
const printDateTime = `${printDate} ${pad(now.getHours())}:${pad(now.getMinutes())}`

const otherFormValues = computed(() => {
  const list = (detail.value && detail.value.formValues) || []
  return list.filter((item) => item.code !== 'reason' && item.code !== 'material')
})

onMounted(async () => {
  loading.value = true
  try {
    detail.value = await getApplication(route.params.id)
  } catch (e) {
    error.value = e.message || '加载申请详情失败'
  } finally {
    loading.value = false
  }
  if (detail.value) {
    await nextTick()
    window.setTimeout(() => {
      window.print()
    }, 400)
  }
})

function doPrint() {
  window.print()
}

function goBack() {
  if (window.history.length > 1) {
    router.back()
  } else {
    router.replace('/application-query')
  }
}

async function handleDownload(index) {
  try {
    const response = await downloadMaterial(detail.value.id, index)
    const path = detail.value.materialPaths && detail.value.materialPaths[index]
    saveBlob(
      materialBlob(response.data, path),
      materialDownloadName(`${detail.value.projectName}_${detail.value.realName || '材料'}`, path, index)
    )
  } catch (e) {
    ElMessage.error(e.message)
  }
}
</script>

<style scoped>
.print-page {
  min-height: 100vh;
  background: #eef1f6;
  padding: 16px 12px 32px;
  color: #1f2937;
}

.print-toolbar {
  max-width: 210mm;
  margin: 0 auto 12px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
}

.print-error {
  max-width: 210mm;
  margin: 0 auto 12px;
}

.sheet {
  width: 210mm;
  max-width: 100%;
  min-height: 297mm;
  margin: 0 auto;
  padding: 16mm 15mm;
  background: #fff;
  box-shadow: 0 6px 24px rgba(16, 24, 40, 0.12);
  font-family: "SimSun", "Songti SC", "Microsoft YaHei", serif;
  font-size: 12pt;
  line-height: 1.7;
}

.sheet-header {
  text-align: center;
  border-bottom: 2px solid #1f2937;
  padding-bottom: 10px;
  margin-bottom: 14px;
}

.sheet-title {
  margin: 0;
  font-size: 20pt;
  letter-spacing: 2px;
}

.sheet-meta {
  margin-top: 8px;
  display: flex;
  justify-content: space-between;
  font-size: 10.5pt;
}

.section {
  margin-top: 14px;
  break-inside: avoid;
  page-break-inside: avoid;
}

.section-title {
  margin: 0 0 6px;
  font-size: 12.5pt;
  font-weight: 700;
}

.info-table,
.sign-table {
  width: 100%;
  border-collapse: collapse;
  table-layout: fixed;
}

.info-table th,
.info-table td,
.sign-table th,
.sign-table td {
  border: 1px solid #374151;
  padding: 6px 8px;
  vertical-align: top;
  word-break: break-word;
}

.info-table th,
.sign-table th {
  width: 17%;
  text-align: left;
  background: #f3f4f6;
  font-weight: 600;
}

.text-block {
  border: 1px solid #374151;
  padding: 8px 10px;
  min-height: 40px;
  white-space: pre-wrap;
  word-break: break-word;
}

.pre-wrap {
  white-space: pre-wrap;
}

.muted {
  color: #4b5563;
}

.material-list {
  border: 1px solid #374151;
  padding: 4px 10px;
}

.material-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 4px 0;
}

.sign-area {
  margin-top: 24px;
}

.sign-table th {
  width: 16%;
}

.sign-table td {
  height: 70px;
}

.sign-line {
  margin-bottom: 10px;
}

.sheet-footer {
  margin-top: 18px;
  display: flex;
  justify-content: space-between;
  font-size: 9.5pt;
  color: #374151;
}

@media (max-width: 900px) {
  .sheet {
    width: 100%;
    min-height: auto;
    padding: 20px 16px;
    font-size: 11pt;
  }
}

@media print {
  .print-page {
    background: #fff;
    padding: 0;
  }

  .no-print {
    display: none !important;
  }

  .sheet {
    width: auto;
    max-width: none;
    min-height: auto;
    margin: 0;
    padding: 0;
    box-shadow: none;
  }

  .section,
  .info-table tr,
  .sign-table tr {
    break-inside: avoid;
    page-break-inside: avoid;
  }

  @page {
    size: A4;
    margin: 14mm 12mm;
  }
}
</style>
