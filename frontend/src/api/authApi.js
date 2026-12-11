import apiClient from './client';

export async function loginApi(payload) {
  const { data } = await apiClient.post('/auth/login', payload);
  return data.data;
}

export async function registerApi(payload) {
  const { data } = await apiClient.post('/auth/register', payload);
  return data.data;
}

export async function fetchMeApi() {
  const { data } = await apiClient.get('/auth/me');
  return data.data;
}

export async function fetchMyWarningsApi() {
  const { data } = await apiClient.get('/warnings/me');
  return data.data;
}

export async function acknowledgeWarningApi(warningId) {
  const { data } = await apiClient.patch(`/warnings/${warningId}/acknowledge`);
  return data.data;
}
