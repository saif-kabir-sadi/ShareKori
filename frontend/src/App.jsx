import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import AppShell from './components/AppShell';
import { AdminRoute, ProtectedRoute } from './components/RouteGuards';
import { AuthProvider } from './context/AuthContext';
import AdminDashboardPage from './pages/AdminDashboardPage';
import ConnectionsPage from './pages/ConnectionsPage';
import ExploreResourcesPage from './pages/ExploreResourcesPage';
import FeedPage from './pages/FeedPage';
import LoginPage from './pages/LoginPage';
import NoteRequestsPage from './pages/NoteRequestsPage';
import PointHistoryPage from './pages/PointHistoryPage';
import RegisterPage from './pages/RegisterPage';
import ShareResourcePage from './pages/ShareResourcePage';
import UserProfilePage from './pages/UserProfilePage';

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />

          <Route element={<ProtectedRoute />}>
            <Route element={<AppShell />}>
              <Route path="/" element={<FeedPage />} />
              <Route path="/explore" element={<ExploreResourcesPage />} />
              <Route path="/share" element={<ShareResourcePage />} />
              <Route path="/requests" element={<NoteRequestsPage />} />
              <Route path="/connections" element={<ConnectionsPage />} />
              <Route path="/users/:id" element={<UserProfilePage />} />
              <Route path="/points" element={<PointHistoryPage />} />

              <Route element={<AdminRoute />}>
                <Route path="/admin" element={<AdminDashboardPage />} />
              </Route>
            </Route>
          </Route>

          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
