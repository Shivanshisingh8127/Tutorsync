import axios from 'axios';

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  headers: {
    'Content-Type': 'application/json',
  },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('tutorsync_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    const message =
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      'Request failed';
    return Promise.reject(new Error(message));
  }
);

export const authApi = {
  register: (data) => api.post('/auth/register', data),
  login: (data) => api.post('/auth/login', data),
  logout: () => api.post('/auth/logout'),
  syncSupabase: (data) => api.post('/auth/supabase/sync', data),
};

export const userApi = {
  getMe: () => api.get('/users/me'),
  updateMe: (data) => api.put('/users/me', data),
  searchTutors: (params) => api.get('/tutors', { params }),
  getTutor: (id) => api.get(`/tutors/${id}`),
  getTutorReviews: (id) => api.get(`/tutors/${id}/reviews`),
  addReview: (id, data) => api.post(`/tutors/${id}/reviews`, data),
  updateMySubjects: (subjectIds) => api.put('/tutors/me/subjects', { subjectIds }),
  getSubjects: () => api.get('/subjects'),
};

export const bookingApi = {
  create: (data) => api.post('/bookings', data),
  myBookings: () => api.get('/bookings/my'),
  getById: (id) => api.get(`/bookings/${id}`),
  reschedule: (id, data) => api.put(`/bookings/${id}/reschedule`, data),
  cancel: (id, reason) => api.put(`/bookings/${id}/cancel`, { reason }),
  addAvailability: (data) => api.post('/availability', data),
  getTutorAvailability: (tutorId) => api.get(`/availability/tutor/${tutorId}`),
  deleteAvailability: (id) => api.delete(`/availability/${id}`),
  myNotifications: () => api.get('/notifications/my'),
  markNotificationRead: (id) => api.put(`/notifications/${id}/read`),
};

export const sessionApi = {
  createOrGet: (bookingId) => api.post('/sessions', { bookingId }),
  mySessions: () => api.get('/sessions/my'),
  getById: (id) => api.get(`/sessions/${id}`),
  start: (id) => api.post(`/sessions/${id}/start`),
  end: (id) => api.post(`/sessions/${id}/end`),
  uploadRecording: (id, file) => {
    const form = new FormData();
    form.append('file', file);
    return api.post(`/sessions/${id}/recordings`, form, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
  },
  listRecordings: (id) => api.get(`/sessions/${id}/recordings`),
};

export const assignmentApi = {
  create: (data) => api.post('/assignments', data),
  list: () => api.get('/assignments'),
  submit: (id, data) => api.post(`/assignments/${id}/submit`, data),
  getSubmissions: (id) => api.get(`/assignments/${id}/submissions`),
  evaluate: (submissionId, data) => api.put(`/submissions/${submissionId}/evaluate`, data),
};

export const paymentApi = {
  pay: (data) => api.post('/payments', data),
  history: () => api.get('/payments/history'),
  earnings: () => api.get('/payments/earnings'),
};

export const adminApi = {
  dashboard: () => api.get('/admin/dashboard'),
  users: (search) => api.get('/admin/users', { params: { search } }),
  updateUserStatus: (id, status) => api.put(`/admin/users/${id}/status`, { status }),
  tutors: () => api.get('/admin/tutors'),
  approveTutor: (id, approved = true) => api.put(`/admin/tutors/${id}/approve`, null, { params: { approved } }),
  transactions: () => api.get('/admin/transactions'),
  refund: (id) => api.post(`/payments/${id}/refund`),
};

export default api;
