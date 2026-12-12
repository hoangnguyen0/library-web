import { Routes, Route, Link, NavLink, Navigate, useNavigate, useLocation } from 'react-router-dom';
import { useState } from 'react';
import { useAuth } from './auth';
import Home from './pages/Home';
import Search from './pages/Search';
import DocDetail from './pages/DocDetail';
import Reader from './pages/Reader';
import Shelf from './pages/Shelf';
import Profile from './pages/Profile';
import Login from './pages/Login';
import Register from './pages/Register';
import Notifications from './pages/Notifications';

// Trang cần đăng nhập: chưa đăng nhập thì chuyển sang /login (nhớ trang đang xem để quay lại).
function Private({ children }) {
  const { reader, loading } = useAuth();
  const loc = useLocation();
  if (loading) return <div className="center muted">Đang tải...</div>;
  return reader ? children : <Navigate to="/login" state={{ from: loc.pathname }} replace />;
}

function Header() {
  const { reader, logout } = useAuth();
  const nav = useNavigate();
  const [q, setQ] = useState('');
  const submit = (e) => { e.preventDefault(); nav(`/search?q=${encodeURIComponent(q)}`); };
  return (
    <header className="topbar">
      <Link to="/" className="brand">📚 Thư viện số</Link>
      <form onSubmit={submit} className="quick-search">
        <input value={q} onChange={(e) => setQ(e.target.value)} placeholder="Tìm sách, tác giả, ISBN..." />
      </form>
      <nav>
        <NavLink to="/search">Khám phá</NavLink>
        {reader && <NavLink to="/shelf">Tủ sách</NavLink>}
        {reader ? (
          <>
            <NavLink to="/notifications" className="bell" title="Thông báo">🔔{reader.unreadNotifications > 0 && <b className="dot">{reader.unreadNotifications}</b>}</NavLink>
            <NavLink to="/profile" className="user">👤 {reader.name.split(' ').slice(-1)[0]}</NavLink>
            <button className="link" onClick={() => { logout(); nav('/'); }}>Đăng xuất</button>
          </>
        ) : <><NavLink to="/register">Đăng ký</NavLink><NavLink to="/login" className="btn small">Đăng nhập</NavLink></>}
      </nav>
    </header>
  );
}

export default function App() {
  return (
    <>
      <Header />
      <main className="container">
        <Routes>
          <Route path="/" element={<Home />} />
          <Route path="/search" element={<Search />} />
          <Route path="/docs/:id" element={<DocDetail />} />
          <Route path="/read/:id" element={<Private><Reader /></Private>} />
          <Route path="/shelf" element={<Private><Shelf /></Private>} />
          <Route path="/profile" element={<Private><Profile /></Private>} />
          <Route path="/notifications" element={<Private><Notifications /></Private>} />
          <Route path="/login" element={<Login />} />
          <Route path="/register" element={<Register />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
      <footer className="footer muted small">© Thư viện số · Cổng thông tin độc giả</footer>
    </>
  );
}
