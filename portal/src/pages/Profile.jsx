import { useState } from 'react';
import { api, fmtDate } from '../api';
import { useAuth } from '../auth';

// Hồ sơ độc giả: thông tin thẻ, hạn mức mượn còn lại, cập nhật liên hệ, đổi mật khẩu.
export default function Profile() {
  const { reader, refresh } = useAuth();
  const [contact, setContact] = useState({ phone: reader.phone, email: reader.email });
  const [pw, setPw] = useState({ oldPassword: '', newPassword: '' });
  const [msg, setMsg] = useState(null);
  const run = async (fn, ok, after) => { try { await fn(); setMsg({ type: 'ok', text: ok }); after?.(); await refresh(); } catch (e) { setMsg({ type: 'err', text: e.message }); } };
  const q = reader.quota;
  const Bar = ({ label, u, m }) => <div><div className="small">{label}: {u}/{m} (còn {Math.max(0, m - u)})</div><div className="bar"><div style={{ width: `${Math.min(100, (u / m) * 100)}%` }} /></div></div>;
  return (
    <>
      <h1>Hồ sơ của tôi</h1>
      {msg && <div className={'alert ' + msg.type}>{msg.text}</div>}
      <div className="two-col">
        <div className="card">
          <h3>Thẻ thư viện</h3>
          <table className="kv"><tbody>
            <tr><td>Mã thẻ</td><td><b>{reader.cardNo}</b></td></tr><tr><td>Họ tên</td><td>{reader.name}</td></tr><tr><td>Loại độc giả</td><td>{reader.type}</td></tr>
            <tr><td>Ngày cấp</td><td>{fmtDate(reader.issued)}</td></tr><tr><td>Hết hạn</td><td>{fmtDate(reader.expiry)}</td></tr>
            <tr><td>Trạng thái</td><td>{reader.cardError ? <span className="badge err">{reader.cardError}</span> : <span className="badge ok">Hoạt động</span>}</td></tr>
          </tbody></table>
          <h4>Hạn mức mượn còn lại</h4>
          <Bar label="Sách giấy" u={q.print.used} m={q.print.max} />
          <Bar label="Tài liệu số" u={q.digital.used} m={q.digital.max} />
        </div>
        <div>
          <form className="card" onSubmit={(e) => { e.preventDefault(); run(() => api.put('/me', contact), 'Đã cập nhật thông tin liên hệ.'); }}>
            <h3>Thông tin liên hệ</h3>
            <label>Số điện thoại<input value={contact.phone} onChange={(e) => setContact({ ...contact, phone: e.target.value })} required /></label>
            <label>Email<input type="email" value={contact.email} onChange={(e) => setContact({ ...contact, email: e.target.value })} required /></label>
            <button className="btn">Lưu thay đổi</button>
          </form>
          <form className="card" style={{ marginTop: 16 }} onSubmit={(e) => { e.preventDefault(); run(() => api.put('/me/password', pw), 'Đã đổi mật khẩu.', () => setPw({ oldPassword: '', newPassword: '' })); }}>
            <h3>Đổi mật khẩu</h3>
            <label>Mật khẩu hiện tại<input type="password" value={pw.oldPassword} onChange={(e) => setPw({ ...pw, oldPassword: e.target.value })} required /></label>
            <label>Mật khẩu mới (≥ 6 ký tự)<input type="password" minLength={6} value={pw.newPassword} onChange={(e) => setPw({ ...pw, newPassword: e.target.value })} required /></label>
            <button className="btn">Đổi mật khẩu</button>
          </form>
        </div>
      </div>
    </>
  );
}
