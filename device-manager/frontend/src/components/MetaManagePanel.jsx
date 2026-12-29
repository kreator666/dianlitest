import { useEffect, useState } from 'react'
import { Button, Card, Empty, Input, Popconfirm, Space, Table, message } from 'antd'
import { PlusOutlined, DeleteOutlined } from '@ant-design/icons'
import { getDeviceMetas, addDeviceMeta, deleteDeviceMeta } from '../api'

/**
 * 设备元数据管理面板：设备类型 + 品牌 + 型号 作为一条档案维护
 * （保存设备时新出现的组合会自动沉淀为档案，此处可手动增删）
 */
export default function MetaManagePanel() {
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(false)
  const [newType, setNewType] = useState('')
  const [newBrand, setNewBrand] = useState('')
  const [newModel, setNewModel] = useState('')

  const load = async () => {
    setLoading(true)
    try {
      const res = await getDeviceMetas()
      setItems(res.data || [])
    } catch {
      setItems([])
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    load()
  }, [])

  const handleAdd = async () => {
    const type = newType.trim()
    const brand = newBrand.trim()
    const model = newModel.trim()
    if (!type || !brand || !model) {
      message.warning('设备类型、品牌、型号三项都必须填写')
      return
    }
    try {
      await addDeviceMeta({ deviceType: type, brand, model })
      message.success('添加成功')
      setNewType('')
      setNewBrand('')
      setNewModel('')
      await load()
    } catch {
      // 拦截器已提示（含重复组合被拦截）
    }
  }

  const handleDelete = async (record) => {
    try {
      await deleteDeviceMeta(record.id)
      message.success('删除成功')
      await load()
    } catch {
      // 拦截器已提示
    }
  }

  const columns = [
    { title: '设备类型', dataIndex: 'deviceType', width: '28%' },
    { title: '品牌', dataIndex: 'brand', width: '28%' },
    { title: '型号', dataIndex: 'model', width: '30%' },
    {
      title: '操作',
      width: 80,
      render: (_, record) => (
        <Popconfirm
          title={`确定删除「${record.deviceType} / ${record.brand} / ${record.model}」吗？`}
          description="已录入设备上的文本不受影响"
          onConfirm={() => handleDelete(record)}
          okText="确定"
          cancelText="取消"
        >
          <Button type="text" danger size="small" icon={<DeleteOutlined />} />
        </Popconfirm>
      ),
    },
  ]

  return (
    <Card title="设备类型管理（类型 / 品牌 / 型号）" size="small" style={{ flex: 1, minWidth: 320 }}>
      <Space.Compact style={{ width: '100%', marginBottom: 12 }}>
        <Input placeholder="设备类型" value={newType} onChange={(e) => setNewType(e.target.value)} onPressEnter={handleAdd} />
        <Input placeholder="品牌" value={newBrand} onChange={(e) => setNewBrand(e.target.value)} onPressEnter={handleAdd} />
        <Input placeholder="型号" value={newModel} onChange={(e) => setNewModel(e.target.value)} onPressEnter={handleAdd} />
        <Button type="primary" icon={<PlusOutlined />} onClick={handleAdd}>
          添加
        </Button>
      </Space.Compact>
      <Table
        size="small"
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={items}
        pagination={{ pageSize: 8, showSizeChanger: false }}
        locale={{ emptyText: <Empty description="暂无档案，请在上方输入 类型/品牌/型号 后添加" image={Empty.PRESENTED_IMAGE_SIMPLE} /> }}
      />
    </Card>
  )
}
