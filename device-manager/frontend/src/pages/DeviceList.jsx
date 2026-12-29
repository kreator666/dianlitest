import { useEffect, useState } from 'react'
import {
  AutoComplete,
  Button,
  Form,
  Input,
  Popconfirm,
  Select,
  Space,
  Table,
  message,
} from 'antd'
import {
  PlusOutlined,
  UploadOutlined,
  DownloadOutlined,
  FileExcelOutlined,
  EditOutlined,
  DeleteOutlined,
} from '@ant-design/icons'
import {
  getRooms,
  getRegions,
  getRacks,
  getDeviceMetas,
  getDevices,
  deleteDevice,
  batchDeleteDevices,
  exportDevices,
  downloadImportTemplate,
  saveBlob,
} from '../api'
import DeviceFormModal from '../components/DeviceFormModal'
import ImportModal from '../components/ImportModal'

export default function DeviceList() {
  const [queryForm] = Form.useForm()
  const [rooms, setRooms] = useState([])
  const [regions, setRegions] = useState([])
  const [racks, setRacks] = useState([])
  const [typeOptions, setTypeOptions] = useState([])
  const [loading, setLoading] = useState(false)
  const [exporting, setExporting] = useState(false)
  const [data, setData] = useState([])
  const [total, setTotal] = useState(0)
  const [pageNum, setPageNum] = useState(1)
  const [pageSize, setPageSize] = useState(10)
  // 当前生效的查询条件（翻页时保持）
  const [queryParams, setQueryParams] = useState({})
  // 添加/编辑弹窗
  const [modalOpen, setModalOpen] = useState(false)
  const [editingRecord, setEditingRecord] = useState(null)
  // 导入弹窗
  const [importOpen, setImportOpen] = useState(false)
  // 批量删除
  const [selectedRowKeys, setSelectedRowKeys] = useState([])
  const [batchDeleting, setBatchDeleting] = useState(false)

  // 初始加载：机房列表 + 设备类型（来自设备元数据档案的类型去重）
  useEffect(() => {
    getRooms().then((res) => setRooms(res.data || [])).catch(() => {})
    getDeviceMetas()
      .then((res) => {
        const types = [...new Set((res.data || []).map((m) => m.deviceType))]
        setTypeOptions(types.map((v) => ({ value: v })))
      })
      .catch(() => {})
  }, [])

  // 查询设备列表（服务端分页）
  const fetchDevices = async (page, size, params) => {
    setLoading(true)
    try {
      const res = await getDevices({ pageNum: page, pageSize: size, ...params })
      setData(res.data?.records || [])
      setTotal(res.data?.total || 0)
    } catch {
      // 拦截器已提示
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    fetchDevices(pageNum, pageSize, queryParams)
  }, [pageNum, pageSize, queryParams])

  // 机房变化 → 加载区域，清空区域/机架
  const handleRoomChange = async (roomId) => {
    queryForm.setFieldsValue({ regionId: undefined, rackId: undefined })
    setRegions([])
    setRacks([])
    if (roomId) {
      try {
        const res = await getRegions(roomId)
        setRegions(res.data || [])
      } catch { /* 拦截器已提示 */ }
    }
  }

  // 区域变化 → 加载机架，清空机架
  const handleRegionChange = async (regionId) => {
    queryForm.setFieldsValue({ rackId: undefined })
    setRacks([])
    if (regionId) {
      try {
        const res = await getRacks(regionId)
        setRacks(res.data || [])
      } catch { /* 拦截器已提示 */ }
    }
  }

  // 查询：回到第一页，应用查询条件
  const handleSearch = () => {
    const values = queryForm.getFieldsValue()
    const params = Object.fromEntries(
      Object.entries(values).filter(([, v]) => v !== undefined && v !== null && v !== '')
    )
    setPageNum(1)
    setQueryParams(params)
  }

  // 重置：清空表单与联动数据，回到第一页无条件下查询
  const handleReset = () => {
    queryForm.resetFields()
    setRegions([])
    setRacks([])
    setPageNum(1)
    setQueryParams({})
  }

  // 导出：按当前查询条件下载 xlsx
  const handleExport = async () => {
    setExporting(true)
    try {
      const res = await exportDevices(queryParams)
      saveBlob(res, 'devices.xlsx')
      message.success('导出成功')
    } catch {
      // 拦截器已提示
    } finally {
      setExporting(false)
    }
  }

  // 下载导入模板
  const handleDownloadTemplate = async () => {
    try {
      const res = await downloadImportTemplate()
      saveBlob(res, '设备导入模板.xlsx')
    } catch {
      // 拦截器已提示
    }
  }

  // 删除设备
  const handleDelete = async (id) => {
    try {
      await deleteDevice(id)
      message.success('删除成功')
      // 删除后当前页可能已空，若当前页只有一条且非首页则回退一页
      if (data.length === 1 && pageNum > 1) {
        setPageNum(pageNum - 1)
      } else {
        fetchDevices(pageNum, pageSize, queryParams)
      }
    } catch {
      // 拦截器已提示
    }
  }

  // 批量删除设备
  const handleBatchDelete = async () => {
    setBatchDeleting(true)
    try {
      const res = await batchDeleteDevices(selectedRowKeys)
      message.success(`已删除 ${res.data} 台设备`)
      setSelectedRowKeys([])
      // 当前页若被删空则回退一页
      if (data.length === selectedRowKeys.length && pageNum > 1) {
        setPageNum(pageNum - 1)
      } else {
        fetchDevices(pageNum, pageSize, queryParams)
      }
    } catch {
      // 拦截器已提示
    } finally {
      setBatchDeleting(false)
    }
  }

  const columns = [
    { title: '所属机房', dataIndex: 'roomName', width: 120 },
    { title: '所属区域', dataIndex: 'regionName', width: 120 },
    { title: '机架名称', dataIndex: 'rackName', width: 120 },
    { title: '占用位置', dataIndex: 'occupyUnits', width: 110 },
    { title: '资源申请单', dataIndex: 'applyOrderNo', width: 130 },
    { title: '上架单号', dataIndex: 'shelfOrderNo', width: 130 },
    { title: '部门', dataIndex: 'dept', width: 110 },
    { title: '设备类型', dataIndex: 'deviceType', width: 110 },
    { title: '设备名称', dataIndex: 'deviceName', width: 140 },
    { title: '品牌', dataIndex: 'brand', width: 100 },
    { title: '型号', dataIndex: 'model', width: 110 },
    { title: '创建时间', dataIndex: 'createTime', width: 170 },
    {
      title: '操作',
      key: 'action',
      fixed: 'right',
      width: 130,
      render: (_, record) => (
        <Space size="small">
          <Button
            type="link"
            size="small"
            icon={<EditOutlined />}
            onClick={() => {
              setEditingRecord(record)
              setModalOpen(true)
            }}
          >
            编辑
          </Button>
          <Popconfirm
            title="确定删除该设备吗？"
            onConfirm={() => handleDelete(record.id)}
            okText="确定"
            cancelText="取消"
          >
            <Button type="link" size="small" danger icon={<DeleteOutlined />}>
              删除
            </Button>
          </Popconfirm>
        </Space>
      ),
    },
  ]

  return (
    <div>
      {/* 查询区 */}
      <Form form={queryForm} layout="inline" style={{ rowGap: 12 }}>
        <Form.Item name="roomId" label="机房">
          <Select
            placeholder="请选择机房"
            allowClear
            style={{ width: 160 }}
            options={rooms.map((r) => ({ value: r.id, label: r.roomName }))}
            onChange={handleRoomChange}
          />
        </Form.Item>
        <Form.Item name="regionId" label="区域">
          <Select
            placeholder="请选择区域"
            allowClear
            style={{ width: 160 }}
            options={regions.map((r) => ({ value: r.id, label: r.regionName }))}
            onChange={handleRegionChange}
          />
        </Form.Item>
        <Form.Item name="rackId" label="机架">
          <Select
            placeholder="请选择机架"
            allowClear
            style={{ width: 160 }}
            options={racks.map((r) => ({ value: r.id, label: r.rackName }))}
          />
        </Form.Item>
        <Form.Item name="deviceType" label="设备类型">
          <AutoComplete
            placeholder="请选择或输入"
            style={{ width: 160 }}
            options={typeOptions}
          />
        </Form.Item>
        <Form.Item name="deviceName" label="设备名称">
          <Input placeholder="请输入设备名称" allowClear style={{ width: 160 }} />
        </Form.Item>
        <Form.Item name="shelfOrderNo" label="上架单号">
          <Input placeholder="请输入上架单号" allowClear style={{ width: 160 }} />
        </Form.Item>
        <Form.Item>
          <Space>
            <Button type="primary" onClick={handleSearch}>
              查询
            </Button>
            <Button onClick={handleReset}>重置</Button>
          </Space>
        </Form.Item>
      </Form>

      {/* 工具栏 */}
      <Space style={{ margin: '16px 0' }} wrap>
        <Button
          type="primary"
          icon={<PlusOutlined />}
          onClick={() => {
            setEditingRecord(null)
            setModalOpen(true)
          }}
        >
          添加
        </Button>
        <Button icon={<UploadOutlined />} onClick={() => setImportOpen(true)}>
          导入
        </Button>
        <Button
          icon={<DownloadOutlined />}
          loading={exporting}
          onClick={handleExport}
        >
          导出
        </Button>
        <Button icon={<FileExcelOutlined />} onClick={handleDownloadTemplate}>
          下载模板
        </Button>
        <Popconfirm
          title={`确定删除选中的 ${selectedRowKeys.length} 台设备吗？`}
          description="删除后机位将释放"
          onConfirm={handleBatchDelete}
          okText="确定"
          cancelText="取消"
          disabled={selectedRowKeys.length === 0}
        >
          <Button
            danger
            icon={<DeleteOutlined />}
            disabled={selectedRowKeys.length === 0}
            loading={batchDeleting}
          >
            批量删除{selectedRowKeys.length > 0 ? `（${selectedRowKeys.length}）` : ''}
          </Button>
        </Popconfirm>
      </Space>

      {/* 设备列表 */}
      <Table
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={data}
        scroll={{ x: 1500 }}
        rowSelection={{
          selectedRowKeys,
          onChange: setSelectedRowKeys,
        }}
        pagination={{
          current: pageNum,
          pageSize,
          total,
          showSizeChanger: true,
          showTotal: (t) => `共 ${t} 条`,
          onChange: (page, size) => {
            setPageNum(page)
            setPageSize(size)
          },
        }}
      />

      {/* 添加/编辑弹窗 */}
      <DeviceFormModal
        open={modalOpen}
        record={editingRecord}
        onClose={() => setModalOpen(false)}
        onSuccess={() => fetchDevices(pageNum, pageSize, queryParams)}
      />

      {/* 导入弹窗 */}
      <ImportModal
        open={importOpen}
        onClose={() => setImportOpen(false)}
        onSuccess={() => fetchDevices(pageNum, pageSize, queryParams)}
      />
    </div>
  )
}
