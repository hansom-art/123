const MIME_BY_EXT = {
  pdf: 'application/pdf',
  doc: 'application/msword',
  docx: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
  jpg: 'image/jpeg',
  jpeg: 'image/jpeg',
  png: 'image/png'
}

/** 从后端返回的相对路径（如 202611/3_xxx.docx）里取扩展名 */
export function fileExt(path) {
  if (!path) return ''
  const name = String(path)
  const dot = name.lastIndexOf('.')
  if (dot < 0 || dot === name.length - 1) return ''
  return name.slice(dot + 1).toLowerCase()
}

/** 材料下载 Blob：必须带正确 MIME，否则浏览器会按 text/plain 处理成 .txt */
export function materialBlob(data, path) {
  const ext = fileExt(path)
  return new Blob([data], { type: MIME_BY_EXT[ext] || 'application/octet-stream' })
}

/** 材料下载文件名：保留原扩展名，避免 docx 被浏览器存成 txt */
export function materialDownloadName(base, path, index) {
  const ext = fileExt(path)
  return `${base}_${index + 1}${ext ? '.' + ext : ''}`
}

/** 从下载响应头 Content-Disposition 提取文件名，解析失败时使用 fallback */
export function filenameFromResponse(response, fallback) {
  const header = response && response.headers ? response.headers['content-disposition'] : ''
  if (!header) return fallback
  const star = header.match(/filename\*=(?:UTF-8|utf-8)''([^;]+)/i)
  if (star && star[1]) {
    try {
      return decodeURIComponent(star[1].replace(/\+/g, ' '))
    } catch (e) {
      // 解码失败时回退
    }
  }
  const plain = header.match(/filename="?([^";]+)"?/i)
  if (plain && plain[1]) {
    try {
      return decodeURIComponent(plain[1])
    } catch (e) {
      return plain[1]
    }
  }
  return fallback
}

/** 触发浏览器保存 Blob */
export function saveBlob(blob, filename) {
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  link.click()
  URL.revokeObjectURL(url)
}
