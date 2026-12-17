import apiClient from './client';

export async function fetchFeedApi({ scope = 'all', page = 0, size = 10 } = {}) {
  const { data } = await apiClient.get('/feed', { params: { scope, page, size } });
  return data.data;
}

export async function createNoteRequestApi(payload) {
  const { data } = await apiClient.post('/requests', payload);
  return data.data;
}

export async function listNoteRequestsApi({ status = '', subject = '', page = 0, size = 12 } = {}) {
  const params = { page, size };
  if (status) params.status = status;
  if (subject.trim()) params.subject = subject.trim();
  const { data } = await apiClient.get('/requests', { params });
  return data.data;
}

export async function fulfillNoteRequestApi(requestId, formData, onUploadProgress) {
  const { data } = await apiClient.post(`/requests/${requestId}/fulfill`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
    onUploadProgress: (progressEvent) => {
      if (onUploadProgress && progressEvent.total) {
        const percent = Math.round((progressEvent.loaded * 100) / progressEvent.total);
        onUploadProgress(percent);
      }
    },
  });
  return data.data;
}

export async function closeNoteRequestApi(requestId) {
  const { data } = await apiClient.patch(`/requests/${requestId}/close`);
  return data.data;
}

export async function reportResourceApi(resourceId, reason) {
  const { data } = await apiClient.post(`/resources/${resourceId}/report`, { reason });
  return data.data;
}

export async function discoverUsersApi({ q = '', page = 0, size = 20 } = {}) {
  const params = { page, size };
  if (q.trim()) params.q = q.trim();
  const { data } = await apiClient.get('/users', { params });
  return data.data;
}

export async function fetchUserProfileApi(userId) {
  const { data } = await apiClient.get(`/users/${userId}`);
  return data.data;
}

export async function fetchUserResourcesApi(userId, { page = 0, size = 12 } = {}) {
  const { data } = await apiClient.get(`/users/${userId}/resources`, { params: { page, size } });
  return data.data;
}

export async function sendConnectionRequestApi(userId) {
  const { data } = await apiClient.post(`/connections/request/${userId}`);
  return data.data;
}

export async function acceptConnectionApi(connectionId) {
  const { data } = await apiClient.patch(`/connections/${connectionId}/accept`);
  return data.data;
}

export async function rejectConnectionApi(connectionId) {
  const { data } = await apiClient.patch(`/connections/${connectionId}/reject`);
  return data.data;
}

export async function removeConnectionApi(connectionId) {
  await apiClient.delete(`/connections/${connectionId}`);
}

export async function fetchMyConnectionsApi() {
  const { data } = await apiClient.get('/connections');
  return data.data;
}

export async function fetchPendingConnectionsApi() {
  const { data } = await apiClient.get('/connections/pending');
  return data.data;
}
