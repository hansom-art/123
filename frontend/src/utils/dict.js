// 字典仅用于下拉选项与标签颜色；状态中文文案以后端返回的 statusText 为准

export const ROLE_TEXT = {
  0: '学生',
  2: '辅导员',
  3: '院系管理员'
}

export const PROJECT_STATUS_OPTIONS = [
  { value: 0, label: '未开始' },
  { value: 1, label: '申请中' },
  { value: 2, label: '审核中' },
  { value: 3, label: '公示中' },
  { value: 4, label: '已结束' }
]

export const APPLICATION_STATUS_OPTIONS = [
  { value: 0, label: '已提交' },
  { value: 2, label: '待审核' },
  { value: 3, label: '公示中' },
  { value: 4, label: '已通过' },
  { value: 5, label: '已驳回' }
]

export const DIFFICULTY_OPTIONS = [
  { value: 1, label: 'A' },
  { value: 2, label: 'B' },
  { value: 3, label: 'C' },
  { value: 0, label: '未认定' }
]

/** 建档申请只能选 A/B/C，不能选「未认定」 */
export const POVERTY_LEVEL_OPTIONS = [
  { value: 1, label: 'A' },
  { value: 2, label: 'B' },
  { value: 3, label: 'C' }
]

/** 操作日志对象类型（与后端 target_type 一致） */
export const TARGET_TYPE_OPTIONS = [
  { value: 'APPLICATION', label: '申请' },
  { value: 'NOTICE', label: '公示批次' },
  { value: 'OBJECTION', label: '申诉' },
  { value: 'USER', label: '用户' },
  { value: 'DEPARTMENT', label: '系' },
  { value: 'CLASS', label: '班级' }
]

/** 对象类型中文；未知类型原样返回 */
export function targetTypeText(value) {
  const hit = TARGET_TYPE_OPTIONS.find((item) => item.value === value)
  return hit ? hit.label : value || '—'
}

/** 项目状态标签颜色 */
export function projectStatusType(status) {
  return { 0: 'info', 1: 'primary', 2: 'warning', 3: 'warning', 4: 'success' }[status] || 'info'
}

/** 申请状态标签颜色 */
export function applicationStatusType(status) {
  return { 0: 'primary', 1: 'warning', 2: 'warning', 3: 'warning', 4: 'success', 5: 'danger' }[status] || 'info'
}
