import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { ConfigProvider, theme } from 'antd';
import zhCN from 'antd/locale/zh_CN';
import MainLayout from '@/components/MainLayout';
import DomainManagement from '@/pages/DomainManagement';
import ReconciliationConfig from '@/pages/ReconciliationConfig';
import SqlManagement from '@/pages/SqlManagement';

const App: React.FC = () => {
  return (
    <ConfigProvider
      locale={zhCN}
      theme={{
        algorithm: theme.defaultAlgorithm,
        token: {
          colorPrimary: '#667eea',
        },
      }}
    >
      <BrowserRouter>
        <Routes>
          <Route path="/" element={<MainLayout />}>
            <Route index element={<Navigate to="/domain" replace />} />
            <Route path="domain" element={<DomainManagement />} />
            <Route path="reconciliation" element={<ReconciliationConfig />} />
            <Route path="sql" element={<SqlManagement />} />
          </Route>
        </Routes>
      </BrowserRouter>
    </ConfigProvider>
  );
};

export default App;
