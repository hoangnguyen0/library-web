// Lớp gọi REST API của hệ thống thư viện. Token JWT lưu trong localStorage và gửi qua header Authorization.
// Khi chạy production, cổng nằm ở /<context>/portal/ nên API là ../api; khi `npm run dev` dùng proxy /api.
const BASE = import.meta.env.VITE_API_URL || (import.meta.env.DEV ? '/api' : '../api');

let token = localStorage.getItem('token');
export const getToken = () => token;
export function setToken(t) {
  token = t;
  if (t) localStorage.setItem('token', t); else localStorage.removeItem('token');
}

export class ApiError extends Error {
  constructor(message, status) { super(message); this.status = status; }
}

async function request(method, path, body, raw = false) {
  const res = await fetch(BASE + path, {
    method,
    headers: { ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}), ...(token ? { Authorization: 'Bearer ' + token } : {}) },
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });
  if (!res.ok) {
    let msg = 'Có lỗi xảy ra, vui lòng thử lại.';
    try { msg = (await res.json()).error || msg; } catch { /* không phải JSON */ }
    if (res.status === 401 && token) window.dispatchEvent(new Event('auth-expired'));   // token hết hạn
    throw new ApiError(msg, res.status);
  }
  return raw ? res.blob() : res.json();
}

export const api = {
  get: (p) => request('GET', p),
  post: (p, b = {}) => request('POST', p, b),
  put: (p, b = {}) => request('PUT', p, b),
  del: (p) => request('DELETE', p),
  blob: (p) => request('GET', p, undefined, true),     // tải tệp tài liệu số (PDF/EPUB)
};

// Định dạng hiển thị
export const fmtDate = (s) => (s ? new Date(s).toLocaleDateString('vi-VN') : '');
export const fmtDateTime = (s) => (s ? new Date(s).toLocaleString('vi-VN') : '');
export const fmtMoney = (n) => (Number(n) || 0).toLocaleString('vi-VN') + ' đ';
