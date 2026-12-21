/** 日期与时间格式化：兼容后端 "yyyy-MM-dd HH:mm:ss" / ISO "yyyy-MM-ddTHH:mm:ss" / 纯日期字符串 */

function pad(value) {
  return String(value).padStart(2, '0')
}

function parseParts(value) {
  if (value === null || value === undefined || value === '') return null
  const text = String(value).trim()
  const match = text.match(/^(\d{4})-(\d{2})-(\d{2})(?:[T\s](\d{2}):(\d{2})(?::(\d{2}))?)?/)
  if (!match) return null
  return {
    year: match[1],
    month: match[2],
    day: match[3],
    hour: match[4] || '00',
    minute: match[5] || '00'
  }
}

/** YYYY-MM-DD；无法解析时原样返回 */
export function formatDate(value) {
  const parts = parseParts(value)
  if (!parts) return value === null || value === undefined ? '—' : String(value)
  return `${parts.year}-${parts.month}-${parts.day}`
}

/** YYYY-MM-DD HH:mm；无法解析时原样返回 */
export function formatDateTime(value) {
  const parts = parseParts(value)
  if (!parts) return value === null || value === undefined ? '—' : String(value)
  return `${parts.year}-${parts.month}-${parts.day} ${pad(parts.hour)}:${pad(parts.minute)}`
}

/** YYYY-MM-DD 至 YYYY-MM-DD */
export function formatDateRange(start, end) {
  if (!start && !end) return '—'
  if (!start) return formatDate(end)
  if (!end) return formatDate(start)
  return `${formatDate(start)} 至 ${formatDate(end)}`
}
