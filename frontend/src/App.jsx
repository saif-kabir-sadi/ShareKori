import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import AppShell from './components/AppShell';
import { AdminRoute, ProtectedRoute } from './components/RouteGuards';
import { AuthProvider } from './context/AuthContext';
import LoginPage from './pages/LoginPage';
import PlaceholderPage from './pages/PlaceholderPage';
import RegisterPage from './pages/RegisterPage';

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />

          <Route element={<ProtectedRoute />}>
            <Route element={<AppShell />}>
              <Route
                path="/"
                element={
                  <PlaceholderPage
                    title="News Feed"
                    description="Social feed of shared resources and note requests (coming in Step 8)."
                  />
                }
              />
              <Route
                path="/explore"
                element={
                  <PlaceholderPage
                    title="Explore Notes"
                    description="Search, unlock, and download community notes (coming in Step 7)."
                  />
                }
              />
              <Route
                path="/share"
                element={
                  <PlaceholderPage
                    title="Share Note"
                    description="Drag-and-drop file uploader to earn +20 points (coming in Step 7)."
                  />
                }
              />
              <Route
                path="/requests"
                element={
                  <PlaceholderPage
                    title="Note Requests"
                    description="Post and fulfill note requests for bounty points (coming in Step 8)."
                  />
                }
              />
              <Route
                path="/connections"
                element={
                  <PlaceholderPage
                    title="Connections"
                    description="Discover peers and manage your connections (coming in Step 8)."
                  />
                }
              />
              <Route
                path="/points"
                element={
                  <PlaceholderPage
                    title="Point History"
                    description="View your complete point ledger (coming in Step 7)."
                  />
                }
              />

              <Route element={<AdminRoute />}>
                <Route
                  path="/admin"
                  element={
                    <PlaceholderPage
                      title="Admin Dashboard"
                      description="Platform stats, reports, user warnings, and moderation (coming in Step 9)."
                    />
                  }
                />
              </Route>
            </Route>
          </Route>

          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
