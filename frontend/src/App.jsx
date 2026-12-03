import { Navigate, Route, Routes, useLocation } from 'react-router-dom';
import { useAuth } from './auth/AuthContext';
import Layout from './components/Layout';
import { Loading } from './components/ui';
import LoginPage from './pages/auth/LoginPage';
import RegisterPage from './pages/auth/RegisterPage';
import DashboardPage from './pages/DashboardPage';
import TargetsPage from './pages/targets/TargetsPage';
import TargetFormPage from './pages/targets/TargetFormPage';
import TargetDetailPage from './pages/targets/TargetDetailPage';
import NewScanPage from './pages/scans/NewScanPage';
import ScansPage from './pages/scans/ScansPage';
import ScanDetailPage from './pages/scans/ScanDetailPage';
import FindingsPage from './pages/findings/FindingsPage';
import FindingDetailPage from './pages/findings/FindingDetailPage';
import ExperimentsPage from './pages/experiments/ExperimentsPage';
import NewExperimentPage from './pages/experiments/NewExperimentPage';
import ExperimentDetailPage from './pages/experiments/ExperimentDetailPage';
import ReportsPage from './pages/ReportsPage';

function RequireAuth({ children }) {
  const { user, ready } = useAuth();
  const location = useLocation();
  if (!ready) return <Loading label="Restoring session…" />;
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  return children;
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />
      <Route
        element={
          <RequireAuth>
            <Layout />
          </RequireAuth>
        }
      >
        <Route index element={<DashboardPage />} />
        <Route path="targets" element={<TargetsPage />} />
        <Route path="targets/new" element={<TargetFormPage />} />
        <Route path="targets/:targetId" element={<TargetDetailPage />} />
        <Route path="targets/:targetId/edit" element={<TargetFormPage />} />
        <Route path="scans" element={<ScansPage />} />
        <Route path="scans/new" element={<NewScanPage />} />
        <Route path="scans/:scanId" element={<ScanDetailPage />} />
        <Route path="findings" element={<FindingsPage />} />
        <Route path="findings/:findingId" element={<FindingDetailPage />} />
        <Route path="experiments" element={<ExperimentsPage />} />
        <Route path="experiments/new" element={<NewExperimentPage />} />
        <Route path="experiments/:experimentId" element={<ExperimentDetailPage />} />
        <Route path="reports" element={<ReportsPage />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
