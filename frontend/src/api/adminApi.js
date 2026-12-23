import apiClient from './client';

export async function fetchAdminDashboardApi(signal) {
  const { data } = await apiClient.get('/admin/dashboard', { signal });
  return data.data;
}
