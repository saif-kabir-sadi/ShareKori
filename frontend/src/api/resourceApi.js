import apiClient from './client';

export async function uploadResourceApi(formData, onUploadProgress) {
  const { data } = await apiClient.post('/resources', formData, {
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

export async function searchResourcesApi({ q = '', subject = '', page = 0, size = 12 } = {}, signal) {
  const params = { page, size };
  if (q.trim()) params.q = q.trim();
  if (subject.trim()) params.subject = subject.trim();
  const { data } = await apiClient.get('/resources', { params, signal });
  return data.data;
}

export async function unlockResourceApi(resourceId) {
  const { data } = await apiClient.post(`/resources/${resourceId}/unlock`);
  return data.data;
}

export async function fetchResourceApi(resourceId) {
  const { data } = await apiClient.get(`/resources/${resourceId}`);
  return data.data;
}

export async function downloadResourceApi(resourceId, fallbackFileName = 'resource') {
  const response = await apiClient.get(`/resources/${resourceId}/download`, {
    responseType: 'blob',
  });

  let fileName = fallbackFileName;
  const disposition = response.headers['content-disposition'];
  if (disposition) {
    const utfMatch = disposition.match(/filename\*=UTF-8''([^;]+)/i);
    const asciiMatch = disposition.match(/filename="?([^"]+)"?/i);
    if (utfMatch?.[1]) {
      fileName = decodeURIComponent(utfMatch[1]);
    } else if (asciiMatch?.[1]) {
      fileName = asciiMatch[1];
    }
  }

  const blobUrl = window.URL.createObjectURL(new Blob([response.data]));
  const link = document.createElement('a');
  link.href = blobUrl;
  link.setAttribute('download', fileName);
  document.body.appendChild(link);
  link.click();
  link.remove();
  window.URL.revokeObjectURL(blobUrl);
}

export async function deleteResourceApi(resourceId) {
  await apiClient.delete(`/resources/${resourceId}`);
}

export async function fetchPointHistoryApi({ page = 0, size = 20 } = {}, signal) {
  const { data } = await apiClient.get('/points/history', { params: { page, size }, signal });
  return data.data;
}
