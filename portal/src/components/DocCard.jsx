import { Link } from 'react-router-dom';
import Stars from './Stars';

// Ảnh bìa: dùng URL nếu có, nếu không vẽ bìa gradient theo thể loại với chữ cái đầu của tên sách.
export function Cover({ doc, big }) {
  const hue = ((doc.genreId || 1) * 47) % 360;
  if (doc.cover) return <img className={'cover ' + (big ? 'big' : '')} src={doc.cover} alt={doc.title} />;
  return (
    <div className={'cover ' + (big ? 'big' : '')} style={{ background: `linear-gradient(135deg, hsl(${hue} 65% 45%), hsl(${(hue + 50) % 360} 65% 30%))` }}>
      <span>{doc.title.split(' ').slice(0, 2).map((w) => w[0]).join('').toUpperCase()}</span>
    </div>
  );
}

// Thẻ tài liệu dùng ở trang chủ, tìm kiếm, yêu thích...
export default function DocCard({ doc }) {
  const hasPrint = doc.format !== 'Tài liệu số';
  return (
    <Link to={`/docs/${doc.id}`} className="doc-card">
      <Cover doc={doc} />
      <div className="doc-info">
        <div className="doc-title" title={doc.title}>{doc.title}</div>
        <div className="muted small">{doc.author}{doc.year ? ` · ${doc.year}` : ''}</div>
        <Stars value={doc.rating} count={doc.ratingCount} />
        <div className="badges">
          {hasPrint && (doc.available > 0 ? <span className="badge ok">Sách giấy: còn {doc.available}</span> : <span className="badge warn">Sách giấy: hết</span>)}
          {doc.hasFile ? <span className="badge info">Bản số {doc.fileType}</span> : null}
        </div>
      </div>
    </Link>
  );
}
