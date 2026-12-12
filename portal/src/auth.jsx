import { createContext, useContext, useEffect, useState, useCallback } from 'react';
import { api, setToken, getToken } from './api';

// Ngữ cảnh đăng nhập: lưu thông tin độc giả hiện tại, cung cấp login/logout/refresh cho toàn ứng dụng.
const AuthCtx = createContext(null);
export const useAuth = () => useContext(AuthCtx);

export function AuthProvider({ children }) {
  const [reader, setReader] = useState(null);
  const [loading, setLoading] = useState(!!getToken());

  const refresh = useCallback(async () => {
    if (!getToken()) { setReader(null); setLoading(false); return; }
    try { setReader(await api.get('/me')); } catch { setToken(null); setReader(null); }
    setLoading(false);
  }, []);

  useEffect(() => { refresh(); }, [refresh]);
  useEffect(() => {                                   // token hết hạn => đăng xuất
    const h = () => { setToken(null); setReader(null); };
    window.addEventListener('auth-expired', h);
    return () => window.removeEventListener('auth-expired', h);
  }, []);

  const login = async (loginName, password) => {
    const r = await api.post('/auth/login', { login: loginName, password });
    setToken(r.token);
    setReader(r.reader);
  };
  const register = async (form) => {                 // đăng ký xong được đăng nhập luôn
    const r = await api.post('/auth/register', form);
    setToken(r.token);
    setReader(r.reader);
    return r.reader;
  };
  const logout = () => { setToken(null); setReader(null); };

  return <AuthCtx.Provider value={{ reader, loading, login, register, logout, refresh }}>{children}</AuthCtx.Provider>;
}
