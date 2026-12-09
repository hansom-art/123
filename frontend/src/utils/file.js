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
