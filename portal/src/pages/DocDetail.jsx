import { useEffect, useState, useCallback } from 'react';
import { Link, useParams, useNavigate } from 'react-router-dom';
import { api, fmtDate } from '../api';
import { useAuth } from '../auth';
import { Cover } from '../components/DocCard';
import Stars from '../components/Stars';

// Chi tiết tài liệu: mô tả, mục lục, số bản sao còn trên kệ, đánh giá/bình luận và các hành động (đọc, mượn bản số, đặt trước, yêu thích).
export default function DocDetail() {
  const { id } = useParams();
  const { reader, refresh } = useAuth();
  const nav = useNavigate();
  const [doc, setDoc] = useState(null);
  const [tab, setTab] = useState('desc');
  const [msg, setMsg] = useState(null);       // {type: 'ok'|'err', text}
  const [review, setReview] = useState({ rating: 5, comment: '' });

  const load = useCallback(() => api.get(`/docs/${id}`).then(setDoc).catch((e) => setMsg({ type: 'err', text: e.message })), [id]);
  useEffect(() => { setDoc(null); load(); }, [load]);

  const needLogin = () => { if (!reader) { nav('/login', { state: { from: `/docs/${id}` } }); return true; } return false; };
  const act = async (fn, okText) => {
    if (needLogin()) return;
    try { await fn(); setMsg({ type: 'ok', text: okText }); await load(); refresh(); }
    catch (e) { setMsg({ type: 'err', text: e.message }); }
  };

  if (!doc) return msg ? <div className="alert err">{msg.text}</div> : <div className="center muted">Đang tải...</div>;
  const hasPrint = doc.format !== 'Tài liệu số', hasDigital = !!doc.hasFile, acc = doc.access;
  return (
    <div className="detail">
      <div><Cover doc={doc} big /></div>
      <div>
        <h1>{doc.title}</h1>
        <div className="muted">{doc.author} · {doc.publisher} {doc.year ? `· ${doc.year}` : ''}</div>
        <Stars value={doc.rating} count={doc.ratingCount} />
        <div className="badges">
          <span className="badge">{doc.genre}</span><span className="badge">{doc.type}</span>
          {hasPrint && (doc.available > 0 ? <span className="badge ok">Còn {doc.available}/{doc.totalCopies} bản trên kệ</span> : <span className="badge warn">Hết bản trên kệ ({doc.totalCopies} bản đang mượn)</span>)}
          {hasDigital && <span className="badge info">Bản số {doc.fileType} · {Math.round(doc.fileSize / 1024 * 10) / 10 || '?'} MB</span>}
          {doc.premium ? <span className="badge warn">Cao cấp (có phí)</span> : null}
        </div>
        {msg && <div className={'alert ' + msg.type}>{msg.text}</div>}

        <div className="actions">
          {hasDigital && (acc?.allowed
            ? <Link className="btn" to={`/read/${doc.id}`}>📖 Đọc trực tuyến{acc.expires ? ` (đến ${fmtDate(acc.expires)})` : ''}</Link>
            : acc?.canBorrow
              ? <button className="btn" onClick={() => act(() => api.post(`/docs/${id}/borrow-digital`), 'Đã cấp quyền đọc! Bấm "Đọc trực tuyến" để mở.')}>🔓 Mượn bản số</button>
              : <>
                  {!reader && <button className="btn" onClick={needLogin}>Đăng nhập để đọc</button>}
                  {reader && acc && <button className="btn ghost" onClick={() => act(() => api.post('/reservations', { docId: doc.id, kind: 'SO' }), 'Đã gửi yêu cầu cấp quyền, vui lòng chờ duyệt.')}>Gửi yêu cầu cấp quyền</button>}
                </>)}
          {hasDigital && reader && acc && !acc.allowed && <span className="muted small">{acc.reason}</span>}
          {hasPrint && <button className="btn ghost" onClick={() => act(() => api.post('/reservations', { docId: doc.id, kind: 'IN' }),
              doc.available > 0 ? 'Đã đặt trước: sách được giữ cho bạn tại quầy.' : 'Đã đặt trước: bạn sẽ được thông báo khi sách sẵn sàng.')}>📌 Đặt trước sách giấy</button>}
          <button className="btn ghost" onClick={() => act(() => (doc.favorite ? api.del(`/docs/${id}/favorite`) : api.put(`/docs/${id}/favorite`)), doc.favorite ? 'Đã bỏ yêu thích.' : 'Đã thêm vào yêu thích.')}>
            {doc.favorite ? '💔 Bỏ yêu thích' : '❤️ Yêu thích'}</button>
        </div>

        <div className="tabs">
          {[['desc', 'Mô tả'], ['toc', 'Mục lục'], ['rev', `Đánh giá (${doc.reviews.length})`]].map(([k, l]) =>
            <button key={k} className={tab === k ? 'active' : ''} onClick={() => setTab(k)}>{l}</button>)}
        </div>
        <div className="card">
          {tab === 'desc' && <>
            <p>{doc.description || 'Chưa có mô tả.'}</p>
            <table className="kv"><tbody>
              <tr><td>ISBN</td><td>{doc.isbn || '—'}</td></tr><tr><td>Ngôn ngữ</td><td>{doc.language || '—'}</td></tr>
              <tr><td>Bản quyền</td><td>{doc.copyright}</td></tr>
              <tr><td>Truy cập số</td><td>{{ MIEN_PHI: 'Miễn phí', DANG_NHAP: 'Yêu cầu đăng nhập', GIOI_HAN: `Giới hạn ${doc.concurrentLimit} người đọc đồng thời` }[doc.accessMode]}</td></tr>
            </tbody></table></>}
          {tab === 'toc' && (doc.toc ? <pre className="toc">{doc.toc}</pre> : <p className="muted">Chưa có mục lục.</p>)}
          {tab === 'rev' && <>
            {reader && (
              <form className="review-form" onSubmit={(e) => { e.preventDefault(); act(() => api.post(`/docs/${id}/reviews`, review), 'Cảm ơn bạn đã đánh giá!'); }}>
                <select value={review.rating} onChange={(e) => setReview({ ...review, rating: Number(e.target.value) })}>{[5, 4, 3, 2, 1].map((n) => <option key={n} value={n}>{'★'.repeat(n)} ({n})</option>)}</select>
                <input placeholder="Chia sẻ cảm nhận của bạn..." value={review.comment} maxLength={500} onChange={(e) => setReview({ ...review, comment: e.target.value })} />
                <button className="btn small">Gửi</button>
              </form>)}
            {doc.reviews.map((r) => <div key={r.id} className="review"><b>{r.reader}</b> <span className="stars small">{'★'.repeat(r.rating)}</span> <span className="muted small">{fmtDate(r.createdAt)}</span><div>{r.comment}</div></div>)}
            {doc.reviews.length === 0 && <p className="muted">Chưa có đánh giá nào.</p>}
          </>}
        </div>
      </div>
    </div>
  );
}
