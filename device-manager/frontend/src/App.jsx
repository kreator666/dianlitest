import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { Layout, Menu, Button, message, Space, Typography } from 'antd'
import {
  DesktopOutlined,
  DatabaseOutlined,
  LogoutOutlined,
} from '@ant-design/icons'
import { useNavigate, useLocation } from 'react-router-dom'
import Login from './pages/Login'
import DeviceList from './pages/DeviceList'
import BaseData from './pages/BaseData'

const { Header, Sider, Content } = Layout

// 简易路由守卫：无 token 跳登录页
function RequireAuth({ children }) {
  const token = localStorage.getItem('token')
  if (!token) {
    return <Navigate to="/login" replace />
  }
  return children
}

// 登录后的整体布局
function MainLayout() {
  const navigate = useNavigate()
  const location = useLocation()

  const selectedKey = location.pathname.startsWith('/base') ? '/base' : '/devices'

  const handleLogout = () => {
    localStorage.removeItem('token')
    message.success('已退出登录')
    navigate('/login')
  }

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Header
        style={{
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          background: '#001529',
        }}
      >
        <Typography.Title level={4} style={{ color: '#fff', margin: 0 }}>
          数据中心设备管理系统
        </Typography.Title>
        <Button
          type="text"
          icon={<LogoutOutlined />}
          style={{ color: '#fff' }}
          onClick={handleLogout}
        >
          退出登录
        </Button>
      </Header>
      <Layout>
        <Sider width={200} theme="light">
          <Menu
            mode="inline"
            selectedKeys={[selectedKey]}
            style={{ height: '100%', borderRight: 0 }}
            items={[
              { key: '/devices', icon: <DesktopOutlined />, label: '设备管理' },
              { key: '/base', icon: <DatabaseOutlined />, label: '基础数据' },
            ]}
            onClick={({ key }) => navigate(key)}
          />
        </Sider>
        <Layout style={{ padding: 16 }}>
          <Content
            style={{
              background: '#fff',
              padding: 16,
              borderRadius: 8,
              overflow: 'auto',
            }}
          >
            <Routes>
              <Route path="/devices" element={<DeviceList />} />
              <Route path="/base" element={<BaseData />} />
              <Route path="*" element={<Navigate to="/devices" replace />} />
            </Routes>
          </Content>
        </Layout>
      </Layout>
    </Layout>
  )
}

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route
          path="/*"
          element={
            <RequireAuth>
              <MainLayout />
            </RequireAuth>
          }
        />
      </Routes>
    </BrowserRouter>
  )
}
