import apiClient from './client';

export async function fetchAdminDashboardApi(signal) {
  const { data } = await apiClient.get('/admin/dashboard', { signal });
  return data.data;
}

export async function fetchAdminReportsApi({ status, page }, signal) {
  const { data } = await apiClient.get('/admin/reports', {
    params: { status, page, size: 10 },
    signal,
  });
  return data.data;
}

export async function resolveAdminReportApi(reportId, decision) {
  await apiClient.patch(`/admin/reports/${reportId}`, decision);
}

export async function fetchAdminUsersApi({ q, page }, signal) {
  const { data } = await apiClient.get('/admin/users', { params: { q: q || undefined, page, size: 10 }, signal });
  return data.data;
}

export async function updateAdminUserStatusApi(userId, status) {
  await apiClient.patch(`/admin/users/${userId}/status`, { status });
}

export async function warnAdminUserApi(userId, reason, severity) {
  await apiClient.post(`/admin/users/${userId}/warn`, { reason, severity, hideResource: false });
}

export async function fetchAdminResourcesApi({ q, status, page }, signal) {
  const { data } = await apiClient.get('/admin/resources', {
    params: { q: q || undefined, status: status || undefined, page, size: 10 },
    signal,
  });
  return data.data;
}

export async function updateAdminResourceStatusApi(resourceId, status) {
  await apiClient.patch(`/admin/resources/${resourceId}/status`, { status });
}
