import { useEffect, useState, useCallback } from 'react';
import { Link } from 'react-router-dom';
import { api, fmtDate, fmtDateTime, fmtMoney } from '../api';
import DocCard from '../components/DocCard';

// Tủ sách cá nhân: đang mượn (đếm ngược hạn trả, gia hạn trực tuyến), tài liệu số, đặt trước, lịch sử & phí phạt, yêu thích, lịch sử đọc.
export default function Shelf() {
  const [tab, setTab] = useState('loans');
  const [d, setD] = useState(null);
  const [msg, setMsg] = useState(null);

  const load = useCallback(async () => {
    const [loans, hist, res, fav, read] = await Promise.all([api.get('/me/loans'), api.get('/me/loan-history'), api.get('/me/reservations'), api.get('/me/favorites'), api.get('/me/history')]);
    setD({ loans, hist, res, fav, read });
  }, []);
  useEffect(() => { load().catch((e) => setMsg({ type: 'err', text: e.message })); }, [load]);

  const run = async (fn, ok) => { try { await fn(); setMsg({ type: 'ok', text: ok }); await load(); } catch (e) { setMsg({ type: 'err', text: e.message }); } };
  if (!d) return msg ? <div className="alert err">{msg.text}</div> : <div className="center muted">Đang tải...</div>;

  const printLoans = d.loans.filter((l) => l.kind === 'IN'), digital = d.loans.filter((l) => l.kind === 'SO');
  const totalFines = d.hist.reduce((s, l) => s + Number(l.fine) + Number(l.compensation), 0);
  const tabs = [['loans', `Đang mượn (${printLoans.length})`], ['digital', `Tài liệu số (${digital.length})`], ['res', `Đặt trước (${d.res.length})`],
                ['hist', 'Lịch sử & phí phạt'], ['fav', `Yêu thích (${d.fav.length})`], ['read', 'Lịch sử đọc']];
  return (
    <>
      <h1>Tủ sách của tôi</h1>
      {msg && <div className={'alert ' + msg.type}>{msg.text}</div>}
      <div className="tabs">{tabs.map(([k, l]) => <button key={k} className={tab === k ? 'active' : ''} onClick={() => setTab(k)}>{l}</button>)}</div>

      {tab === 'loans' && <div className="list">
        {printLoans.map((l) => (
          <div className="card row" key={l.id}>
            <div className="grow"><Link to={`/docs/${l.docId}`}><b>{l.title}</b></Link><div className="muted small">Barcode {l.barcode} · Hạn trả {fmtDate(l.due)} · Đã gia hạn {l.renewals} lần</div></div>
            <Countdown days={l.daysLeft} fine={l.estFine} />
            <button className="btn small ghost" disabled={!l.canRenew} title={l.canRenew ? '' : 'Đã gia hạn hoặc quá hạn'} onClick={() => run(() => api.post(`/loans/lines/${l.id}/renew`), 'Gia hạn thành công!')}>Gia hạn</button>
          </div>))}
        {printLoans.length === 0 && <div className="card center muted">Bạn chưa mượn sách giấy nào.</div>}
      </div>}

      {tab === 'digital' && <div className="list">
        {digital.map((l) => (
          <div className="card row" key={l.id}>
            <div className="grow"><Link to={`/docs/${l.docId}`}><b>{l.title}</b></Link><div className="muted small">Quyền truy cập đến {fmtDate(l.due)}</div></div>
            <Countdown days={l.daysLeft} />
            {l.daysLeft >= 0 ? <Link className="btn small" to={`/read/${l.docId}`}>Đọc</Link> : <span className="badge warn">Hết hạn</span>}
          </div>))}
        {digital.length === 0 && <div className="card center muted">Chưa có tài liệu số nào đang trong thời hạn truy cập.</div>}
      </div>}

      {tab === 'res' && <div className="list">
        {d.res.map((r) => (
          <div className="card row" key={r.id}>
            <div className="grow"><Link to={`/docs/${r.docId}`}><b>{r.title}</b></Link>
              <div className="muted small">{r.kind === 'IN' ? 'Đặt trước sách giấy' : 'Xin cấp quyền tài liệu số'} · {fmtDateTime(r.requestedAt)}{r.barcode ? ` · Bản sao ${r.barcode}` : ''}</div></div>
            <span className={'badge ' + ({ 'Chờ duyệt': 'warn', 'Sẵn sàng nhận': 'ok', 'Hoàn tất': 'info' }[r.status] || '')}>{r.status}</span>
            {(r.status === 'Chờ duyệt' || r.status === 'Sẵn sàng nhận') && <button className="btn small ghost" onClick={() => run(() => api.del(`/reservations/${r.id}`), 'Đã hủy yêu cầu.')}>Hủy</button>}
          </div>))}
        {d.res.length === 0 && <div className="card center muted">Bạn chưa có yêu cầu đặt trước nào.</div>}
      </div>}

      {tab === 'hist' && <>
        <div className="alert info">Tổng tiền phạt/bồi thường đã phát sinh: <b>{fmtMoney(totalFines)}</b></div>
        <div className="card"><table className="tbl"><thead><tr><th>Tài liệu</th><th>Loại</th><th>Hạn trả</th><th>Ngày trả</th><th>Phạt</th><th>Bồi thường</th><th>Trạng thái</th></tr></thead><tbody>
          {d.hist.map((l) => <tr key={l.id}><td>{l.title}</td><td>{l.kind === 'IN' ? 'Sách giấy' : 'Bản số'}</td><td>{fmtDate(l.due)}</td><td>{fmtDateTime(l.returnedAt)}</td>
            <td>{fmtMoney(l.fine)}</td><td>{fmtMoney(l.compensation)}</td><td>{l.status}</td></tr>)}</tbody></table>
          {d.hist.length === 0 && <p className="center muted">Chưa có giao dịch.</p>}</div></>}

      {tab === 'fav' && (d.fav.length ? <div className="grid">{d.fav.map((x) => <DocCard key={x.id} doc={x} />)}</div> : <div className="card center muted">Chưa có tài liệu yêu thích.</div>)}

      {tab === 'read' && <div className="list">
        {d.read.map((r) => <div className="card row" key={r.docId}><div className="grow"><Link to={`/docs/${r.docId}`}><b>{r.title}</b></Link><div className="muted small">Đọc gần nhất {fmtDateTime(r.lastRead)} · trang {r.lastPage}</div></div>
          <Link className="btn small ghost" to={`/read/${r.docId}`}>Đọc tiếp</Link></div>)}
        {d.read.length === 0 && <div className="card center muted">Bạn chưa đọc tài liệu số nào.</div>}
      </div>}
    </>
  );
}

// Đếm ngược số ngày đến hạn trả
function Countdown({ days, fine }) {
  if (days < 0) return <span className="badge err">Quá hạn {-days} ngày{fine ? ` · phạt ${fmtMoney(fine)}` : ''}</span>;
  if (days === 0) return <span className="badge warn">Hết hạn hôm nay</span>;
  return <span className={'badge ' + (days <= 3 ? 'warn' : 'ok')}>Còn {days} ngày</span>;
}
