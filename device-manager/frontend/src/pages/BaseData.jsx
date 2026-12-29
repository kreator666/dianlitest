import { useEffect, useState } from 'react'
import { Button, Card, Empty, Input, InputNumber, List, Popconfirm, Space, Alert, message } from 'antd'
import { PlusOutlined, DeleteOutlined } from '@ant-design/icons'
import {
  getRooms,
  getRegions,
  getRacks,
  addRoom,
  deleteRoom,
  addRegion,
  deleteRegion,
  addRack,
  deleteRack,
} from '../api'
import MetaManagePanel from '../components/MetaManagePanel'

// 基础数据页：机房 → 区域 → 机架 三级管理
export default function BaseData() {
  const [rooms, setRooms] = useState([])
  const [currentRoom, setCurrentRoom] = useState(null)
  const [regions, setRegions] = useState([])
  const [currentRegion, setCurrentRegion] = useState(null)
  const [racks, setRacks] = useState([])
  const [newRoomName, setNewRoomName] = useState('')
  const [newRegionName, setNewRegionName] = useState('')
  const [newRackName, setNewRackName] = useState('')
  const [newRackUnits, setNewRackUnits] = useState(47)

  const loadRooms = async () => {
    try {
      const res = await getRooms()
      const list = res.data || []
      setRooms(list)
      return list
    } catch {
      return []
    }
  }

  const loadRegions = async (roomId) => {
    try {
      const res = await getRegions(roomId)
      const list = res.data || []
      setRegions(list)
      return list
    } catch {
      setRegions([])
      return []
    }
  }

  const loadRacks = async (regionId) => {
    try {
      const res = await getRacks(regionId)
      setRacks(res.data || [])
    } catch {
      setRacks([])
    }
  }

  useEffect(() => {
    loadRooms()
  }, [])

  // 选中机房：加载其区域，清空区域/机架选中态
  const selectRoom = async (room) => {
    setCurrentRoom(room)
    setCurrentRegion(null)
    setRacks([])
    await loadRegions(room.id)
  }

  // 选中区域：加载其机架
  const selectRegion = async (region) => {
    setCurrentRegion(region)
    await loadRacks(region.id)
  }

  // ---------------- 机房增删 ----------------
  const handleAddRoom = async () => {
    const name = newRoomName.trim()
    if (!name) {
      message.warning('请输入机房名称')
      return
    }
    try {
      await addRoom({ roomName: name })
      message.success('添加成功')
      setNewRoomName('')
      await loadRooms()
    } catch {
      // 拦截器已提示
    }
  }

  const handleDeleteRoom = async (room) => {
    try {
      await deleteRoom(room.id)
      message.success('删除成功')
      if (currentRoom?.id === room.id) {
        setCurrentRoom(null)
        setRegions([])
        setCurrentRegion(null)
        setRacks([])
      }
      await loadRooms()
    } catch {
      // 拦截器已提示（含存在下级被拦截的情况）
    }
  }

  // ---------------- 区域增删 ----------------
  const handleAddRegion = async () => {
    const name = newRegionName.trim()
    if (!name) {
      message.warning('请输入区域名称')
      return
    }
    if (!currentRoom) {
      message.warning('请先选择机房')
      return
    }
    try {
      await addRegion({ roomId: currentRoom.id, regionName: name })
      message.success('添加成功')
      setNewRegionName('')
      await loadRegions(currentRoom.id)
    } catch {
      // 拦截器已提示
    }
  }

  const handleDeleteRegion = async (region) => {
    try {
      await deleteRegion(region.id)
      message.success('删除成功')
      if (currentRegion?.id === region.id) {
        setCurrentRegion(null)
        setRacks([])
      }
      await loadRegions(currentRoom.id)
    } catch {
      // 拦截器已提示
    }
  }

  // ---------------- 机架增删 ----------------
  const handleAddRack = async () => {
    const name = newRackName.trim()
    if (!name) {
      message.warning('请输入机架名称')
      return
    }
    if (!currentRegion) {
      message.warning('请先选择区域')
      return
    }
    try {
      await addRack({ regionId: currentRegion.id, rackName: name, totalUnits: newRackUnits })
      message.success('添加成功')
      setNewRackName('')
      setNewRackUnits(47)
      await loadRacks(currentRegion.id)
    } catch {
      // 拦截器已提示
    }
  }

  const handleDeleteRack = async (rack) => {
    try {
      await deleteRack(rack.id)
      message.success('删除成功')
      await loadRacks(currentRegion.id)
    } catch {
      // 拦截器已提示（含存在设备被拦截的情况）
    }
  }

  // 通用三级面板：顶部输入框 + 添加按钮，列表项带删除
  // disabledHint：未选中上级时展示的明确引导提示；emptyText：列表为空的说明
  // extra：输入框与添加按钮之间插入的附加控件（如机架 U 位数）
  const renderPanel = ({ title, placeholder, value, onChange, onAdd, items, onSelect, selectedId, onDelete, disabled, disabledHint, emptyText, extra, formatName }) => {
    const displayName = (item) => (formatName ? formatName(item) : (item.roomName || item.regionName || item.rackName))
    return (
    <Card title={title} size="small" style={{ flex: 1, minWidth: 260 }}>
      {disabled && disabledHint && (
        <Alert type="info" showIcon message={disabledHint} style={{ marginBottom: 12 }} />
      )}
      <Space.Compact style={{ width: '100%', marginBottom: 12 }}>
        <Input
          placeholder={placeholder}
          value={value}
          onChange={(e) => onChange(e.target.value)}
          onPressEnter={onAdd}
          disabled={disabled}
        />
        {extra}
        <Button type="primary" icon={<PlusOutlined />} onClick={onAdd} disabled={disabled}>
          添加
        </Button>
      </Space.Compact>
      {items.length === 0 ? (
        <Empty description={emptyText || '暂无数据'} image={Empty.PRESENTED_IMAGE_SIMPLE} />
      ) : (
        <List
          size="small"
          dataSource={items}
          renderItem={(item) => (
            <List.Item
              style={{
                cursor: 'pointer',
                padding: '8px 12px',
                borderRadius: 6,
                background: selectedId === item.id ? '#e6f4ff' : undefined,
              }}
              onClick={() => onSelect(item)}
              actions={[
                <Popconfirm
                  key="del"
                  title={`确定删除「${displayName(item)}」吗？`}
                  onConfirm={(e) => {
                    e?.stopPropagation()
                    onDelete(item)
                  }}
                  onCancel={(e) => e?.stopPropagation()}
                  okText="确定"
                  cancelText="取消"
                >
                  <Button
                    type="text"
                    danger
                    size="small"
                    icon={<DeleteOutlined />}
                    onClick={(e) => e.stopPropagation()}
                  />
                </Popconfirm>,
              ]}
            >
              <span>{displayName(item)}</span>
            </List.Item>
          )}
        />
      )}
    </Card>
    )
  }

  return (
    <div>
      <h3>基础数据管理</h3>
      <div style={{ display: 'flex', gap: 16, flexWrap: 'wrap' }}>
        {renderPanel({
          title: '机房',
          placeholder: '请输入机房名称',
          value: newRoomName,
          onChange: setNewRoomName,
          onAdd: handleAddRoom,
          items: rooms,
          onSelect: selectRoom,
          selectedId: currentRoom?.id,
          onDelete: handleDeleteRoom,
          disabled: false,
          emptyText: '暂无机房，请在上方输入名称后点击「添加」',
        })}
        {renderPanel({
          title: currentRoom ? `区域（${currentRoom.roomName}）` : '区域',
          placeholder: currentRoom ? '请输入区域名称' : '请先选择机房',
          value: newRegionName,
          onChange: setNewRegionName,
          onAdd: handleAddRegion,
          items: regions,
          onSelect: selectRegion,
          selectedId: currentRegion?.id,
          onDelete: handleDeleteRegion,
          disabled: !currentRoom,
          disabledHint: '尚未选择机房：请先在左侧「机房」列表中点击选择一个机房，然后才能在这里添加区域',
          emptyText: currentRoom ? '该机房暂无区域，请在上方输入名称后点击「添加」' : '暂无数据',
        })}
        {renderPanel({
          title: currentRegion ? `机架（${currentRegion.regionName}）` : '机架',
          placeholder: currentRegion ? '请输入机架名称' : '请先选择区域',
          value: newRackName,
          onChange: setNewRackName,
          onAdd: handleAddRack,
          items: racks,
          onSelect: () => {},
          selectedId: undefined,
          onDelete: handleDeleteRack,
          disabled: !currentRegion,
          disabledHint: '尚未选择区域：请先在中间「区域」列表中点击选择一个区域，然后才能在这里添加机架',
          emptyText: currentRegion ? '该区域暂无机架，请在上方输入名称后点击「添加」' : '暂无数据',
          formatName: (item) => `${item.rackName}（${item.totalUnits || 47}U）`,
          extra: (
            <InputNumber
              min={1}
              max={60}
              value={newRackUnits}
              onChange={(v) => setNewRackUnits(v || 47)}
              disabled={!currentRegion}
              placeholder="U数"
              style={{ width: 80 }}
            />
          ),
        })}
        <MetaManagePanel />
      </div>
    </div>
  )
}
