import { useEffect, useRef, useState, useMemo } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Document, Page, pdfjs } from 'react-pdf';
import 'react-pdf/dist/Page/AnnotationLayer.css';
import 'react-pdf/dist/Page/TextLayer.css';
import { api } from '../api';

// Worker của pdf.js (do Vite đóng gói cùng ứng dụng, không cần CDN)
pdfjs.GlobalWorkerOptions.workerSrc = new URL('pdfjs-dist/build/pdf.worker.min.mjs', import.meta.url).toString();

// Trình đọc tài liệu số: kiểm tra quyền truy cập ở máy chủ, tải tệp kèm JWT, hiển thị PDF ngay trên trình duyệt,
// lưu dấu trang (bookmark) và nhớ trang đọc cuối cùng để đọc tiếp lần sau.
export default function Reader() {
  const { id } = useParams();
  const [doc, setDoc] = useState(null);
  const [state, setState] = useState({ status: 'loading', reason: '' });   // loading | denied | ready | error
  const [url, setUrl] = useState(null);
  const [pages, setPages] = useState(0);
  const [page, setPage] = useState(1);
  const [scale, setScale] = useState(1.1);
  const [marks, setMarks] = useState([]);
  const started = useRef(false);

  useEffect(() => {
    let objectUrl;
    (async () => {
      try {
        const d = await api.get(`/docs/${id}`);
        setDoc(d); setMarks(d.bookmarks || []);
        if (!d.access?.allowed) { setState({ status: 'denied', reason: d.access?.reason || 'Bạn chưa có quyền đọc tài liệu này.' }); return; }
        const blob = await api.blob(`/docs/${id}/file`);               // máy chủ kiểm tra lại quyền khi phát tệp
        objectUrl = URL.createObjectURL(blob);
        setUrl(objectUrl);
        const hist = await api.get('/me/history');                     // đọc tiếp từ trang cuối cùng
        const last = hist.find((h) => String(h.docId) === String(id));
        if (last?.lastPage) setPage(last.lastPage);
        if (!started.current) { started.current = true; api.post(`/docs/${id}/open`).catch(() => {}); }   // ghi nhận 1 lượt đọc
        setState({ status: 'ready' });
      } catch (e) { setState({ status: 'error', reason: e.message }); }
    })();
    return () => { if (objectUrl) URL.revokeObjectURL(objectUrl); };
  }, [id]);

  // Lưu tiến độ đọc (debounce 800ms để không gọi API liên tục khi lật trang nhanh)
  useEffect(() => {
    if (state.status !== 'ready') return undefined;
    const t = setTimeout(() => api.post(`/docs/${id}/progress`, { page }).catch(() => {}), 800);
    return () => clearTimeout(t);
  }, [page, id, state.status]);

  const options = useMemo(() => ({}), []);
  const go = (p) => setPage(Math.min(Math.max(1, p), pages || 1));
  const addMark = async () => {
    const note = window.prompt('Ghi chú cho dấu trang (có thể để trống):', '');
    if (note === null) return;
    try { await api.post(`/docs/${id}/bookmarks`, { page, note }); setMarks(await api.get(`/docs/${id}/bookmarks`)); } catch (e) { alert(e.message); }
  };
  const delMark = async (mid) => { await api.del(`/bookmarks/${mid}`); setMarks(marks.filter((m) => m.id !== mid)); };

  if (state.status === 'loading') return <div className="center muted">Đang mở tài liệu...</div>;
  if (state.status !== 'ready')
    return <div className="card center"><h3>Không thể đọc tài liệu</h3><p className="muted">{state.reason}</p><Link className="btn" to={`/docs/${id}`}>← Quay lại trang tài liệu</Link></div>;

  const isPdf = doc.fileType === 'PDF';
  return (
    <div className="reader">
      <div className="reader-bar card">
        <Link to={`/docs/${id}`} className="link">← {doc.title}</Link>
        {isPdf && <div className="controls">
          <button onClick={() => go(page - 1)} disabled={page <= 1}>‹</button>
          <input type="number" value={page} min={1} max={pages || 1} onChange={(e) => go(Number(e.target.value) || 1)} /> / {pages || '…'}
          <button onClick={() => go(page + 1)} disabled={page >= pages}>›</button>
          <button onClick={() => setScale((s) => Math.max(0.5, +(s - 0.15).toFixed(2)))}>−</button>
          <span>{Math.round(scale * 100)}%</span>
          <button onClick={() => setScale((s) => Math.min(3, +(s + 0.15).toFixed(2)))}>+</button>
          <button className="btn small" onClick={addMark}>🔖 Đánh dấu trang</button>
        </div>}
        <a className="btn small ghost" href={url} download={`${doc.title}.${doc.fileType.toLowerCase()}`}>⬇ Tải về</a>
      </div>
      <div className="reader-body">
        <div className="pdf-wrap">
          {isPdf
            ? <Document file={url} options={options} onLoadSuccess={({ numPages }) => setPages(numPages)} loading="Đang tải trang..." error="Không mở được tệp PDF.">
                <Page pageNumber={page} scale={scale} />
              </Document>
            : <div className="card center"><p>Định dạng {doc.fileType} chưa hỗ trợ xem trực tiếp trên trình duyệt.</p><a className="btn" href={url} download>⬇ Tải tệp về để đọc</a></div>}
        </div>
        <aside className="card marks">
          <h3>🔖 Dấu trang</h3>
          {marks.length === 0 && <p className="muted small">Chưa có dấu trang. Bấm «Đánh dấu trang» để lưu trang hiện tại.</p>}
          {marks.map((m) => (
            <div key={m.id} className="mark">
              <button className="link" onClick={() => go(m.page)}>Trang {m.page}</button>
              <span className="muted small">{m.note}</span>
              <button className="x" onClick={() => delMark(m.id)} title="Xóa">✕</button>
            </div>))}
        </aside>
      </div>
    </div>
  );
}
