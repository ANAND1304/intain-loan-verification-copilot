import { Routes, Route, Navigate } from 'react-router-dom'
import Layout from './components/Layout'
import ProtectedRoute from './components/ProtectedRoute'
import { useAuth } from './context/AuthContext'

import LoginPage from './pages/LoginPage'
import OperatorDashboard from './pages/OperatorDashboard'
import UploadCsvPage from './pages/UploadCsvPage'
import ValidationSummaryPage from './pages/ValidationSummaryPage'
import ReviewerDashboard from './pages/ReviewerDashboard'
import ExceptionQueuePage from './pages/ExceptionQueuePage'
import LoanDetailPage from './pages/LoanDetailPage'
import ConsumerDashboard from './pages/ConsumerDashboard'
import VerifiedRecordsPage from './pages/VerifiedRecordsPage'
import AuditTrailPage from './pages/AuditTrailPage'

const ROLE_HOME = {
  DATA_OPERATOR: '/operator',
  REVIEWER: '/reviewer',
  DATA_CONSUMER: '/consumer',
}

function Home() {
  const { user, loading } = useAuth()
  if (loading) return null
  if (!user) return <Navigate to="/login" replace />
  return <Navigate to={ROLE_HOME[user.role] || '/login'} replace />
}

function withLayout(element) {
  return <Layout>{element}</Layout>
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/" element={<Home />} />

      <Route path="/operator" element={<ProtectedRoute roles={['DATA_OPERATOR']}>{withLayout(<OperatorDashboard />)}</ProtectedRoute>} />
      <Route path="/operator/upload" element={<ProtectedRoute roles={['DATA_OPERATOR']}>{withLayout(<UploadCsvPage />)}</ProtectedRoute>} />
      <Route path="/operator/validation-summary" element={<ProtectedRoute roles={['DATA_OPERATOR']}>{withLayout(<ValidationSummaryPage />)}</ProtectedRoute>} />

      <Route path="/reviewer" element={<ProtectedRoute roles={['REVIEWER']}>{withLayout(<ReviewerDashboard />)}</ProtectedRoute>} />
      <Route path="/reviewer/exceptions" element={<ProtectedRoute roles={['REVIEWER']}>{withLayout(<ExceptionQueuePage />)}</ProtectedRoute>} />

      <Route path="/consumer" element={<ProtectedRoute roles={['DATA_CONSUMER']}>{withLayout(<ConsumerDashboard />)}</ProtectedRoute>} />
      <Route path="/consumer/verified-records" element={<ProtectedRoute roles={['DATA_CONSUMER']}>{withLayout(<VerifiedRecordsPage />)}</ProtectedRoute>} />
     <Route
  path="/consumer/audit-trail"
  element={
    <ProtectedRoute roles={['DATA_OPERATOR', 'REVIEWER', 'DATA_CONSUMER']}>
      {withLayout(<AuditTrailPage />)}
    </ProtectedRoute>
  }
/>

      <Route
        path="/loans/:loanId"
        element={
          <ProtectedRoute roles={['DATA_OPERATOR', 'REVIEWER', 'DATA_CONSUMER']}>
            {withLayout(<LoanDetailPage />)}
          </ProtectedRoute>
        }
      />

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
