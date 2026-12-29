import { useEffect, useState } from 'react'
import { AutoComplete, Form, Input, InputNumber, Modal, Select } from 'antd'
import {
  getRooms,
  getRegions,
  getRacks,
  getDeviceMetas,
  addDevice,
  updateDevice,
} from '../api'

// 占用位置校验：单个数字，须在 1~maxUnit 之间（默认 47U）
const DEFAULT_UNITS_MAX = 47

function validateUnit(value, maxUnit) {
  if (value === undefined || value === null || value === '') {
    return Promise.reject(new Error('请输入占用位置'))
  }
  if (!Number.isInteger(value) || value < 1 || value > maxUnit) {
    return Promise.reject(new Error(`占用位置须为 1~${maxUnit} 的整数`))
  }
  return Promise.resolve()
}

export default function DeviceFormModal({ open, record, onClose, onSuccess }) {
  const [form] = Form.useForm()
  const [rooms, setRooms] = useState([])
  const [regions, setRegions] = useState([])
  const [racks, setRacks] = useState([])
  // 当前选中机架的 U 位数（机架对象上的 totalUnits，缺省 47）
  const [rackUnits, setRackUnits] = useState(DEFAULT_UNITS_MAX)
  const [metas, setMetas] = useState([])
  const [submitting, setSubmitting] = useState(false)

  // 当前表单中选中的类型/品牌（用于级联过滤品牌/型号选项）
  const selectedType = Form.useWatch('deviceType', form)
  const selectedBrand = Form.useWatch('brand', form)

  // 加载机房与设备元数据（设备类型+品牌+型号 档案）
  useEffect(() => {
    if (!open) return
    getRooms().then((res) => setRooms(res.data || [])).catch(() => {})
    getDeviceMetas().then((res) => setMetas(res.data || [])).catch(() => {})
  }, [open])

  // 级联选项：类型列出全部；品牌按已选类型过滤；型号按已选类型+品牌过滤
  const distinct = (list) => [...new Set(list)]
  const toOptions = (list) => list.map((v) => ({ value: v }))
  const matchedMetas = metas.filter((m) =>
    (!selectedType || m.deviceType === selectedType) &&
    (!selectedBrand || m.brand === selectedBrand))
  const typeOptions = toOptions(distinct(metas.map((m) => m.deviceType)))
  const brandOptions = toOptions(distinct(matchedMetas.map((m) => m.brand)))
  const modelOptions = toOptions(distinct(matchedMetas.map((m) => m.model)))
  // 设备名称候选：按当前类型+品牌匹配出的 “品牌 型号” 组合
  const nameOptions = toOptions(distinct(matchedMetas.map((m) => [m.brand, m.model].filter(Boolean).join(' '))))

  // 编辑回显：根据 record 中的 roomId/regionId/rackId 逐级加载并选中
  useEffect(() => {
    if (!open) return
    if (!record) {
      form.resetFields()
      setRegions([])
      setRacks([])
      setRackUnits(DEFAULT_UNITS_MAX)
      return
    }
    form.setFieldsValue({
      roomId: record.roomId,
      regionId: record.regionId,
      rackId: record.rackId,
      applyOrderNo: record.applyOrderNo,
      shelfOrderNo: record.shelfOrderNo,
      dept: record.dept,
      occupyUnits: record.occupyUnits,
      deviceType: record.deviceType,
      deviceName: record.deviceName,
      brand: record.brand,
      model: record.model,
    })
    const loadCascade = async () => {
      setRegions([])
      setRacks([])
      if (record.roomId) {
        try {
          const res = await getRegions(record.roomId)
          setRegions(res.data || [])
        } catch { /* 拦截器已提示 */ }
      }
      if (record.regionId) {
        try {
          const res = await getRacks(record.regionId)
          const list = res.data || []
          setRacks(list)
          // 回显该机架的 U 位数
          const rack = list.find((r) => r.id === record.rackId)
          setRackUnits(rack?.totalUnits || DEFAULT_UNITS_MAX)
        } catch { /* 拦截器已提示 */ }
      }
    }
    loadCascade()
  }, [open, record])

  // 机房变化：重新加载区域，清空区域/机架
  const handleRoomChange = async (roomId) => {
    form.setFieldsValue({ regionId: undefined, rackId: undefined })
    setRegions([])
    setRacks([])
    setRackUnits(DEFAULT_UNITS_MAX)
    if (roomId) {
      try {
        const res = await getRegions(roomId)
        setRegions(res.data || [])
      } catch { /* 拦截器已提示 */ }
    }
  }

  // 区域变化：重新加载机架，清空机架
  const handleRegionChange = async (regionId) => {
    form.setFieldsValue({ rackId: undefined })
    setRacks([])
    setRackUnits(DEFAULT_UNITS_MAX)
    if (regionId) {
      try {
        const res = await getRacks(regionId)
        setRacks(res.data || [])
      } catch { /* 拦截器已提示 */ }
    }
  }

  // 机架变化：按所选机架的实际 U 位数校验占用位置
  const handleRackChange = (rackId) => {
    const rack = racks.find((r) => r.id === rackId)
    setRackUnits(rack?.totalUnits || DEFAULT_UNITS_MAX)
    // 机架变化后重新校验已填写的占用位置
    const occupy = form.getFieldValue('occupyUnits')
    if (occupy) {
      form.validateFields(['occupyUnits']).catch(() => {})
    }
  }

  // 类型变化：清空品牌/型号重新选择
  const handleTypeChange = () => {
    form.setFieldsValue({ brand: undefined, model: undefined })
  }

  // 品牌变化：清空型号重新选择
  const handleBrandChange = () => {
    form.setFieldsValue({ model: undefined })
  }

  // 型号变化：设备名称为空时自动填入 “品牌 型号”
  const handleModelChange = (value) => {
    const { deviceName } = form.getFieldsValue()
    if (!deviceName && value) {
      const { brand } = form.getFieldsValue()
      form.setFieldsValue({ deviceName: [brand, value].filter(Boolean).join(' ') })
    }
  }

  const handleSubmit = async () => {
    const values = await form.validateFields()
    setSubmitting(true)
    try {
      if (record?.id) {
        await updateDevice(record.id, values)
      } else {
        await addDevice(values)
      }
      onSuccess()
      onClose()
    } catch {
      // code=1001 机位冲突等错误已由拦截器弹出
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <Modal
      title={record ? '编辑设备' : '添加设备'}
      open={open}
      onCancel={onClose}
      onOk={handleSubmit}
      confirmLoading={submitting}
      destroyOnClose
      width={640}
    >
      <Form form={form} layout="vertical" style={{ marginTop: 16 }}>
        <Form.Item
          name="roomId"
          label="所属机房"
          rules={[{ required: true, message: '请选择机房' }]}
        >
          <Select
            placeholder="请选择机房"
            allowClear
            showSearch
            optionFilterProp="label"
            options={rooms.map((r) => ({ value: r.id, label: r.roomName }))}
            onChange={handleRoomChange}
          />
        </Form.Item>
        <Form.Item
          name="regionId"
          label="所属区域"
          rules={[{ required: true, message: '请选择区域' }]}
        >
          <Select
            placeholder="请选择区域"
            allowClear
            showSearch
            optionFilterProp="label"
            options={regions.map((r) => ({ value: r.id, label: r.regionName }))}
            onChange={handleRegionChange}
          />
        </Form.Item>
        <Form.Item
          name="rackId"
          label="所属机架"
          rules={[{ required: true, message: '请选择机架' }]}
        >
          <Select
            placeholder="请选择机架"
            allowClear
            showSearch
            optionFilterProp="label"
            options={racks.map((r) => ({ value: r.id, label: r.rackName }))}
            onChange={handleRackChange}
          />
        </Form.Item>
        <Form.Item
          name="occupyUnits"
          label={`占用位置（1~${rackUnits}U，一个设备占一个位置）`}
          rules={[{ validator: (_, value) => validateUnit(value, rackUnits) }]}
        >
          <InputNumber
            min={1}
            max={rackUnits}
            precision={0}
            placeholder="如：7"
            style={{ width: '100%' }}
          />
        </Form.Item>
        <Form.Item name="applyOrderNo" label="资源申请单">
          <Input placeholder="请输入资源申请单号" allowClear />
        </Form.Item>
        <Form.Item name="shelfOrderNo" label="上架单号">
          <Input placeholder="请输入上架单号" allowClear />
        </Form.Item>
        <Form.Item name="dept" label="部门">
          <Input placeholder="请输入部门" allowClear />
        </Form.Item>
        <Form.Item name="deviceType" label="设备类型">
          <AutoComplete options={typeOptions} placeholder="请选择或输入设备类型" allowClear onChange={handleTypeChange} />
        </Form.Item>
        <Form.Item name="deviceName" label="设备名称">
          <AutoComplete options={nameOptions} placeholder="请输入设备名称（选型号后可自动带出）" allowClear />
        </Form.Item>
        <Form.Item name="brand" label="品牌">
          <AutoComplete options={brandOptions} placeholder="请选择或输入品牌" allowClear onChange={handleBrandChange} />
        </Form.Item>
        <Form.Item name="model" label="型号">
          <AutoComplete options={modelOptions} placeholder="请选择或输入型号" allowClear onChange={handleModelChange} />
        </Form.Item>
      </Form>
    </Modal>
  )
}
