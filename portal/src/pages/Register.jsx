import { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { useAuth } from '../auth';

// Độc giả tự đăng ký thẻ: hệ thống cấp mã thẻ (DGxxxx), loại "Bạn đọc tự do", hiệu lực 1 năm, rồi đăng nhập luôn.
export default function Register() {
  const { register } = useAuth();
  const nav = useNavigate();
  const [form, setForm] = useState({ name: '', phone: '', email: '', password: '', confirm: '' });
  const [err, setErr] = useState('');
  const [busy, setBusy] = useState(false);
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  const submit = async (e) => {
    e.preventDefault();
    setErr('');
    if (!/^0\d{9,10}$/.test(form.phone.trim())) return setErr('Số điện thoại không hợp lệ (bắt đầu bằng 0, 10-11 chữ số).');
    if (form.password.length < 6) return setErr('Mật khẩu phải có ít nhất 6 ký tự.');
    if (form.password !== form.confirm) return setErr('Mật khẩu nhập lại không khớp.');
    setBusy(true);
    try {
      const { confirm, ...payload } = form;
      await register(payload);
      nav('/profile', { replace: true });
    } catch (ex) { setErr(ex.message); }
    setBusy(false);
  };

  return (
    <div className="auth-card card">
      <h2>Đăng ký thẻ độc giả</h2>
      <p className="muted">Sau khi đăng ký bạn nhận mã thẻ thư viện và được đăng nhập ngay.</p>
      {err && <div className="alert err">{err}</div>}
      <form onSubmit={submit}>
        <label>Họ và tên<input value={form.name} onChange={set('name')} maxLength={100} required autoFocus /></label>
        <label>Số điện thoại<input value={form.phone} onChange={set('phone')} inputMode="tel" placeholder="0901234567" required /></label>
        <label>Email<input type="email" value={form.email} onChange={set('email')} required /></label>
        <label>Mật khẩu (tối thiểu 6 ký tự)<input type="password" value={form.password} onChange={set('password')} minLength={6} required /></label>
        <label>Nhập lại mật khẩu<input type="password" value={form.confirm} onChange={set('confirm')} required /></label>
        <button className="btn" disabled={busy}>{busy ? 'Đang đăng ký...' : 'Đăng ký'}</button>
      </form>
      <p className="muted small">Đã có tài khoản? <Link to="/login">Đăng nhập</Link></p>
    </div>
  );
}
