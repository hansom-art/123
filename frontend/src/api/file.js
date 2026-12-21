import request from './request'

/** 上传证明材料，返回相对路径（提交/修改建档申请时带上） */
export function uploadMaterial(file) {
  const form = new FormData()
  form.append('file', file)
  return request.post('/api/files', form, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

/** 下载第 index 个材料（从 0 开始）；返回完整响应，data 为 Blob */
export function downloadMaterial(applicationId, index) {
  return request.get(`/api/applications/${applicationId}/materials/${index}`, {
    responseType: 'blob'
  })
}

/** 打包下载该申请全部材料 ZIP；返回完整响应，data 为 Blob */
export function downloadMaterialsZip(applicationId) {
  return request.get(`/api/applications/${applicationId}/materials/zip`, {
    responseType: 'blob'
  })
}
