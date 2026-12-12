// Phân trang đơn giản: Trước / số trang / Sau.
export default function Pager({ page, total, size, onChange }) {
  const pages = Math.max(1, Math.ceil(total / size));
  if (pages <= 1) return null;
  const nums = [];
  for (let p = 1; p <= pages; p++) if (p === 1 || p === pages || Math.abs(p - page) <= 1) nums.push(p);
  return (
    <div className="pager">
      <button disabled={page <= 1} onClick={() => onChange(page - 1)}>‹</button>
      {nums.map((p, i) => (
        <span key={p}>
          {i > 0 && nums[i - 1] !== p - 1 && <span className="muted"> … </span>}
          <button className={p === page ? 'active' : ''} onClick={() => onChange(p)}>{p}</button>
        </span>
      ))}
      <button disabled={page >= pages} onClick={() => onChange(page + 1)}>›</button>
    </div>
  );
}
