import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { api } from '../api';
import DocCard from '../components/DocCard';
import Pager from '../components/Pager';

const SIZE = 12;

// Tìm kiếm nâng cao: từ khóa, tác giả, năm xuất bản, định dạng (sách giấy / e-book PDF), thể loại, tình trạng sẵn sàng.
// Bộ lọc được lưu trên URL nên nút Back và chia sẻ liên kết đều hoạt động.
export default function Search() {
  const [sp, setSp] = useSearchParams();
  const [genres, setGenres] = useState([]);
  const [res, setRes] = useState({ total: 0, items: [] });
  const [loading, setLoading] = useState(true);
  const [form, setForm] = useState({});
  const page = Number(sp.get('page') || 1);

  useEffect(() => { api.get('/genres').then(setGenres).catch(() => {}); }, []);
  useEffect(() => {                       // đồng bộ form với URL và tải dữ liệu mỗi khi URL đổi
    setForm(Object.fromEntries(sp.entries()));
    setLoading(true);
    api.get(`/docs?${sp.toString()}&size=${SIZE}`).then(setRes).catch(() => setRes({ total: 0, items: [] })).finally(() => setLoading(false));
  }, [sp]);

  const set = (k, v) => setForm((f) => ({ ...f, [k]: v }));
  const apply = (e) => {
    e?.preventDefault();
    const p = new URLSearchParams();
    Object.entries(form).forEach(([k, v]) => { if (v && v !== 'false' && k !== 'page') p.set(k, v); });
    setSp(p);
  };
  const goPage = (n) => { const p = new URLSearchParams(sp); p.set('page', n); setSp(p); window.scrollTo(0, 0); };

  return (
    <div className="search-layout">
      <form className="card filters" onSubmit={apply}>
        <h3>Bộ lọc</h3>
        <label>Từ khóa<input value={form.q || ''} onChange={(e) => set('q', e.target.value)} placeholder="Tên, tác giả, ISBN..." /></label>
        <label>Tác giả<input value={form.author || ''} onChange={(e) => set('author', e.target.value)} /></label>
        <label>Năm xuất bản<input type="number" value={form.year || ''} onChange={(e) => set('year', e.target.value)} /></label>
        <label>Thể loại
          <select value={form.genre || ''} onChange={(e) => set('genre', e.target.value)}>
            <option value="">Tất cả</option>{genres.map((g) => <option key={g.id} value={g.id}>{g.name}</option>)}
          </select></label>
        <label>Định dạng
          <select value={form.format || ''} onChange={(e) => set('format', e.target.value)}>
            <option value="">Tất cả</option><option value="print">Sách giấy</option><option value="digital">E-book / PDF</option>
          </select></label>
        <label className="check"><input type="checkbox" checked={form.available === '1'} onChange={(e) => set('available', e.target.checked ? '1' : '')} /> Chỉ tài liệu sẵn sàng (còn trên kệ / có bản số)</label>
        <button className="btn">Áp dụng</button>
        <button type="button" className="btn ghost" onClick={() => setSp({})}>Xóa bộ lọc</button>
      </form>
      <div>
        <div className="muted" style={{ marginBottom: 8 }}>{loading ? 'Đang tìm...' : `${res.total} kết quả`}</div>
        <div className="grid">{res.items.map((d) => <DocCard key={d.id} doc={d} />)}</div>
        {!loading && res.items.length === 0 && <div className="card center muted">Không tìm thấy tài liệu phù hợp.</div>}
        <Pager page={page} total={res.total} size={SIZE} onChange={goPage} />
      </div>
    </div>
  );
}
