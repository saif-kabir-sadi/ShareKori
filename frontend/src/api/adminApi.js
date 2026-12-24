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
