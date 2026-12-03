import { api } from './client';

const data = (promise) => promise.then((r) => r.data);

export const authApi = {
  login: (body) => data(api.post('/auth/login', body)),
  register: (body) => data(api.post('/auth/register', body)),
  me: () => data(api.get('/auth/me')),
};

export const dashboardApi = {
  get: () => data(api.get('/dashboard')),
};

export const targetApi = {
  list: () => data(api.get('/targets')),
  get: (id) => data(api.get(`/targets/${id}`)),
  create: (body) => data(api.post('/targets', body)),
  update: (id, body) => data(api.put(`/targets/${id}`, body)),
  remove: (id) => data(api.delete(`/targets/${id}`)),
};

export const specApi = {
  latest: (targetId) => data(api.get(`/targets/${targetId}/spec`)),
  importContent: (targetId, content, sourceName) =>
    data(api.post(`/targets/${targetId}/spec`, { content, sourceName })),
  upload: (targetId, file) => {
    const form = new FormData();
    form.append('file', file);
    return data(api.post(`/targets/${targetId}/spec/upload`, form));
  },
  fetch: (targetId, url) => data(api.post(`/targets/${targetId}/spec/fetch`, { url })),
  endpoints: (targetId) => data(api.get(`/targets/${targetId}/endpoints`)),
  setExcluded: (targetId, endpointId, excluded) =>
    data(api.patch(`/targets/${targetId}/endpoints/${endpointId}`, { excluded })),
};

export const accountApi = {
  list: (targetId) => data(api.get(`/targets/${targetId}/accounts`)),
  create: (targetId, body) => data(api.post(`/targets/${targetId}/accounts`, body)),
  update: (targetId, id, body) => data(api.put(`/targets/${targetId}/accounts/${id}`, body)),
  remove: (targetId, id) => data(api.delete(`/targets/${targetId}/accounts/${id}`)),
  verify: (targetId, id) => data(api.post(`/targets/${targetId}/accounts/${id}/verify`)),
};

export const declarationApi = {
  list: (targetId) => data(api.get(`/targets/${targetId}/ownership/declarations`)),
  create: (targetId, body) => data(api.post(`/targets/${targetId}/ownership/declarations`, body)),
  update: (targetId, id, body) => data(api.put(`/targets/${targetId}/ownership/declarations/${id}`, body)),
  remove: (targetId, id) => data(api.delete(`/targets/${targetId}/ownership/declarations/${id}`)),
};

export const scanApi = {
  list: (targetId) => data(api.get('/scans', { params: targetId ? { targetId } : {} })),
  get: (id) => data(api.get(`/scans/${id}`)),
  create: (body) => data(api.post('/scans', body)),
  cancel: (id) => data(api.post(`/scans/${id}/cancel`)),
  remove: (id) => data(api.delete(`/scans/${id}`)),
  tests: (id, runId, page = 0, size = 50) =>
    data(api.get(`/scans/${id}/runs/${runId}/tests`, { params: { page, size } })),
  comparison: (id) => data(api.get(`/scans/${id}/comparison`)),
};

export const findingApi = {
  list: (filters) => data(api.get('/findings', { params: clean(filters) })),
  get: (id) => data(api.get(`/findings/${id}`)),
  review: (id, body) => data(api.patch(`/findings/${id}`, body)),
};

export const experimentApi = {
  template: () => data(api.get('/experiments/scenario-templates/secureapi-lab')),
  list: () => data(api.get('/experiments')),
  get: (id) => data(api.get(`/experiments/${id}`)),
  create: (body) => data(api.post('/experiments', body)),
  cancel: (id) => data(api.post(`/experiments/${id}/cancel`)),
  remove: (id) => data(api.delete(`/experiments/${id}`)),
};

function clean(params = {}) {
  return Object.fromEntries(Object.entries(params).filter(([, v]) => v !== '' && v != null));
}
