import { useState } from 'react';
import { useNavigate, useLocation, Link } from 'react-router-dom';
import { useAuth } from '../auth';

// Đăng nhập bằng Mã thẻ độc giả hoặc Email + mật khẩu (JWT).
export default function Login() {
  const { login } = useAuth();
  const nav = useNavigate();
  const { state } = useLocation();
  const [form, setForm] = useState({ login: '', password: '' });
  const [err, setErr] = useState('');
  const [busy, setBusy] = useState(false);

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true); setErr('');
    try { await login(form.login, form.password); nav(state?.from || '/shelf', { replace: true }); }
    catch (ex) { setErr(ex.message); }
    setBusy(false);
  };
  return (
    <div className="auth-card card">
      <h2>Đăng nhập độc giả</h2>
      <p className="muted">Dùng mã thẻ (VD: DG0001) hoặc email. Tài khoản mẫu: <code>DG0001</code> / <code>123456</code></p>
      {err && <div className="alert err">{err}</div>}
      <form onSubmit={submit}>
        <label>Mã thẻ / Email<input value={form.login} onChange={(e) => setForm({ ...form, login: e.target.value })} required autoFocus /></label>
        <label>Mật khẩu<input type="password" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} required /></label>
        <button className="btn" disabled={busy}>{busy ? 'Đang đăng nhập...' : 'Đăng nhập'}</button>
      </form>
      <p className="muted small">Chưa có tài khoản? <Link to="/register">Đăng ký thẻ độc giả</Link></p>
    </div>
  );
}
