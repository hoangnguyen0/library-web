import { useEffect, useState } from 'react';
import { api, fmtDateTime } from '../api';
import { useAuth } from '../auth';

// Thông báo (VD: sách đặt trước đã sẵn sàng nhận). Mở trang này sẽ đánh dấu tất cả đã đọc.
export default function Notifications() {
  const { refresh } = useAuth();
  const [list, setList] = useState(null);
  useEffect(() => {
    api.get('/me/notifications').then(setList).then(() => api.post('/me/notifications/read')).then(refresh).catch(() => {});
  }, [refresh]);
  if (!list) return <div className="center muted">Đang tải...</div>;
  return (
    <>
      <h1>Thông báo</h1>
      <div className="list">
        {list.map((n) => <div key={n.id} className={'card row ' + (n.read ? '' : 'unread')}><div className="grow">{n.text}</div><span className="muted small">{fmtDateTime(n.createdAt)}</span></div>)}
        {list.length === 0 && <div className="card center muted">Chưa có thông báo nào.</div>}
      </div>
    </>
  );
}
