import apiClient from './client';

export async function fetchFeedApi({ scope = 'all', page = 0, size = 10 } = {}, signal) {
  const { data } = await apiClient.get('/feed', { params: { scope, page, size }, signal });
  return data.data;
}

export async function createNoteRequestApi(payload) {
  const { data } = await apiClient.post('/requests', payload);
  return data.data;
}

export async function listNoteRequestsApi({ status = '', subject = '', page = 0, size = 12 } = {}, signal) {
  const params = { page, size };
  if (status) params.status = status;
  if (subject.trim()) params.subject = subject.trim();
  const { data } = await apiClient.get('/requests', { params, signal });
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

export async function discoverUsersApi({ q = '', page = 0, size = 20 } = {}, signal) {
  const params = { page, size };
  if (q.trim()) params.q = q.trim();
  const { data } = await apiClient.get('/users', { params, signal });
  return data.data;
}

export async function fetchUserProfileApi(userId, signal) {
  const { data } = await apiClient.get(`/users/${userId}`, { signal });
  return data.data;
}

export async function fetchUserResourcesApi(userId, { page = 0, size = 12 } = {}, signal) {
  const { data } = await apiClient.get(`/users/${userId}/resources`, { params: { page, size }, signal });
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

export async function fetchMyConnectionsApi(signal) {
  const { data } = await apiClient.get('/connections', { signal });
  return data.data;
}

export async function fetchPendingConnectionsApi(signal) {
  const { data } = await apiClient.get('/connections/pending', { signal });
  return data.data;
}
