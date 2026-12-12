import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api } from '../api';
import DocCard from '../components/DocCard';

// Trang chủ: tìm nhanh, tài liệu mới cập nhật, nổi bật, và tài liệu số đọc nhiều nhất theo từng thể loại.
export default function Home() {
  const [data, setData] = useState(null);
  const [err, setErr] = useState('');
  const [q, setQ] = useState('');
  const nav = useNavigate();
  useEffect(() => { api.get('/home').then(setData).catch((e) => setErr(e.message)); }, []);

  if (err) return <div className="alert err">{err}</div>;
  if (!data) return <div className="center muted">Đang tải...</div>;
  return (
    <>
      <section className="hero">
        <h1>Khám phá kho tri thức</h1>
        <p>Sách giấy, e-book và luận văn — đọc trực tuyến, đặt trước, gia hạn ngay trên điện thoại.</p>
        <form onSubmit={(e) => { e.preventDefault(); nav(`/search?q=${encodeURIComponent(q)}`); }}>
          <input value={q} onChange={(e) => setQ(e.target.value)} placeholder="Nhập tên sách, tác giả hoặc ISBN..." />
          <button className="btn">Tìm kiếm</button>
        </form>
        <div className="chips">{data.genres.map((g) => <Link key={g.id} to={`/search?genre=${g.id}`} className="chip">{g.name}</Link>)}</div>
      </section>

      <Section title="🆕 Mới cập nhật" docs={data.newest} />
      <Section title="🔥 Nổi bật" docs={data.featured} />
      {data.popularByGenre.map((g) => <Section key={g.genre} title={`📖 Đọc nhiều: ${g.genre}`} docs={g.items} />)}
    </>
  );
}

function Section({ title, docs }) {
  if (!docs.length) return null;
  return (
    <section>
      <h2 className="sec-title">{title}</h2>
      <div className="grid">{docs.map((d) => <DocCard key={d.id} doc={d} />)}</div>
    </section>
  );
}
