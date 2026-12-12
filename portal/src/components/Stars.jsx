// Hiển thị điểm đánh giá dạng sao (value: 0-5, có thể null).
export default function Stars({ value, count }) {
  if (!value) return <div className="stars muted small">Chưa có đánh giá</div>;
  const full = Math.round(value);
  return (
    <div className="stars small" title={`${value.toFixed(1)}/5`}>
      {'★'.repeat(full)}<span className="off">{'★'.repeat(5 - full)}</span> <span className="muted">{value.toFixed(1)} ({count})</span>
    </div>
  );
}
