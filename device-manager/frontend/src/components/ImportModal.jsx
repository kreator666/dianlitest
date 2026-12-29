import { useState } from 'react'
import { Alert, Button, Modal, Space, Table, Upload, message } from 'antd'
import { InboxOutlined, DownloadOutlined } from '@ant-design/icons'
import { importDevices, downloadImportTemplate, saveBlob } from '../api'

// 导入弹窗：Upload.Dragger 手动提交，只接受 .xlsx
export default function ImportModal({ open, onClose, onSuccess }) {
  const [file, setFile] = useState(null)
  const [importing, setImporting] = useState(false)
  const [result, setResult] = useState(null) // { successCount, errors: [{row, message}] }

  const resetState = () => {
    setFile(null)
    setResult(null)
  }

  const handleClose = () => {
    resetState()
    onClose()
  }

  // beforeUpload 拦截：仅校验并暂存文件，不自动上传
  const beforeUpload = (f) => {
    const isXlsx =
      f.type === 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' ||
      f.name.toLowerCase().endsWith('.xlsx')
    if (!isXlsx) {
      message.error('只能上传 .xlsx 文件')
      return Upload.LIST_IGNORE
    }
    setFile(f)
    setResult(null)
    return false
  }

  const handleDownloadTemplate = async () => {
    try {
      const res = await downloadImportTemplate()
      saveBlob(res, '设备导入模板.xlsx')
    } catch {
      // 拦截器已提示
    }
  }

  const handleImport = async () => {
    if (!file) {
      message.warning('请先选择要导入的 .xlsx 文件')
      return
    }
    setImporting(true)
    try {
      const res = await importDevices(file)
      setResult({
        successCount: res.data?.successCount ?? 0,
        errors: res.data?.errors || [],
      })
      // 有成功导入的记录时刷新外部列表
      if ((res.data?.successCount ?? 0) > 0) {
        onSuccess()
      }
    } catch {
      // 拦截器已提示
    } finally {
      setImporting(false)
    }
  }

  return (
    <Modal
      title="导入设备"
      open={open}
      onCancel={handleClose}
      footer={null}
      destroyOnClose
      width={640}
    >
      <Space direction="vertical" style={{ width: '100%' }} size="middle">
        <Upload.Dragger
          accept=".xlsx"
          beforeUpload={beforeUpload}
          onRemove={() => setFile(null)}
          maxCount={1}
          fileList={file ? [file] : []}
        >
          <p className="ant-upload-drag-icon">
            <InboxOutlined />
          </p>
          <p className="ant-upload-text">点击或拖拽 .xlsx 文件到此区域</p>
          <p className="ant-upload-hint">
            仅支持 .xlsx 格式；占用位置填单个数字（一个设备占一个 U 位），一行一台设备
          </p>
        </Upload.Dragger>

        <Space>
          <Button
            type="primary"
            loading={importing}
            disabled={!file}
            onClick={handleImport}
          >
            开始导入
          </Button>
          <Button icon={<DownloadOutlined />} onClick={handleDownloadTemplate}>
            下载模板
          </Button>
        </Space>

        {result && (
          <>
            <Alert
              type={result.errors.length > 0 ? 'warning' : 'success'}
              showIcon
              message={`导入完成：成功 ${result.successCount} 条${result.errors.length > 0 ? `，失败 ${result.errors.length} 条` : ''}`}
            />
            {result.errors.length > 0 && (
              <Table
                rowKey="row"
                size="small"
                pagination={false}
                dataSource={result.errors}
                columns={[
                  { title: '行号', dataIndex: 'row', width: 80 },
                  { title: '失败原因', dataIndex: 'message' },
                ]}
              />
            )}
          </>
        )}
      </Space>
    </Modal>
  )
}
