import request from './axios'

// ---------------- 认证 ----------------
export const login = (data) => request.post('/auth/login', data)

// ---------------- 三级基础数据查询 ----------------
export const getRooms = () => request.get('/rooms')
export const getRegions = (roomId) => request.get('/regions', { params: { roomId } })
export const getRacks = (regionId) => request.get('/racks', { params: { regionId } })

// 三级基础数据维护
export const addRoom = (data) => request.post('/rooms', data)
export const updateRoom = (id, data) => request.put(`/rooms/${id}`, data)
export const deleteRoom = (id) => request.delete(`/rooms/${id}`)

export const addRegion = (data) => request.post('/regions', data)
export const updateRegion = (id, data) => request.put(`/regions/${id}`, data)
export const deleteRegion = (id) => request.delete(`/regions/${id}`)

export const addRack = (data) => request.post('/racks', data)
export const updateRack = (id, data) => request.put(`/racks/${id}`, data)
export const deleteRack = (id) => request.delete(`/racks/${id}`)

// ---------------- 设备元数据（设备类型+品牌+型号 一条档案） ----------------
export const getDeviceMetas = () => request.get('/device-metas')
export const addDeviceMeta = (data) => request.post('/device-metas', data)
export const deleteDeviceMeta = (id) => request.delete(`/device-metas/${id}`)

// ---------------- 设备 ----------------
export const getDevices = (params) => request.get('/devices', { params })
export const addDevice = (data) => request.post('/devices', data)
export const updateDevice = (id, data) => request.put(`/devices/${id}`, data)
export const deleteDevice = (id) => request.delete(`/devices/${id}`)
export const batchDeleteDevices = (ids) => request.post('/devices/batch-delete', ids)

// 导出 xlsx（文件流）
export const exportDevices = (params) =>
  request.get('/devices/export', { params, responseType: 'blob' })

// 下载导入模板（文件流）
export const downloadImportTemplate = () =>
  request.get('/devices/import-template', { responseType: 'blob' })

// 导入设备（multipart）
export const importDevices = (file) => {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/devices/import', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}

// 通用文件下载：从 Content-Disposition 解析文件名，失败用 fallback
export const saveBlob = (response, fallbackName) => {
  let filename = fallbackName
  const disposition = response.headers['content-disposition']
  if (disposition) {
    // 优先匹配 filename*=UTF-8''xxx，其次 filename="xxx"
    const starMatch = disposition.match(/filename\*=UTF-8''([^;]+)/i)
    const normalMatch = disposition.match(/filename="?([^";]+)"?/i)
    const raw = starMatch ? decodeURIComponent(starMatch[1]) : normalMatch?.[1]
    if (raw) filename = raw
  }
  const url = URL.createObjectURL(response.data)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(url)
}
