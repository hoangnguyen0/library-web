/*
 * JavaScript giao diện: chế độ sáng/tối, sidebar, tự ẩn thông báo, bảng có lọc nhanh + sắp xếp + phân trang.
 *        "js-table" với ô lọc nhanh, sắp xếp khi bấm tiêu đề cột và phân trang phía trình duyệt.
 */
(function () {
  // ---------- Chế độ sáng / tối (nhớ lựa chọn trong localStorage) ----------
  window.toggleTheme = function () {
    const next = document.documentElement.getAttribute('data-bs-theme') === 'dark' ? 'light' : 'dark';
    document.documentElement.setAttribute('data-bs-theme', next);
    try { localStorage.setItem('theme', next); } catch (e) {}
    const i = document.querySelector('#themeBtn i');
    if (i) i.className = next === 'dark' ? 'bi bi-sun' : 'bi bi-moon-stars';
  };

  document.addEventListener('DOMContentLoaded', function () {
    const i = document.querySelector('#themeBtn i');
    if (i && document.documentElement.getAttribute('data-bs-theme') === 'dark') i.className = 'bi bi-sun';

    // Mở/đóng sidebar trên màn hình nhỏ
    const sb = document.getElementById('sidebar'), btn = document.getElementById('menuBtn');
    if (btn && sb) btn.addEventListener('click', () => sb.classList.toggle('show'));

    // Thông báo thành công tự biến mất sau 4,5 giây
    setTimeout(() => document.querySelectorAll('.alert-auto').forEach(a => {
      if (window.bootstrap) bootstrap.Alert.getOrCreateInstance(a).close();
    }), 4500);

    document.querySelectorAll('table.js-table').forEach(initTable);
  });

  // ---------- Bảng: lọc nhanh + sắp xếp + phân trang ----------
  function initTable(table) {
    const tbody = table.tBodies[0];
    if (!tbody) return;
    // Bỏ qua dòng "không có dữ liệu" (có ô colspan)
    const rows = Array.from(tbody.rows).filter(r => !r.querySelector('td[colspan]'));
    if (rows.length === 0) return;
    const pageSize = parseInt(table.dataset.page || '10', 10);
    let page = 1, query = '', sortCol = -1, asc = true;

    // Bọc bảng để cuộn ngang trên màn hình nhỏ
    const wrap = document.createElement('div');
    wrap.className = 'table-responsive';
    table.parentNode.insertBefore(wrap, table);
    wrap.appendChild(table);

    // Thanh công cụ phía trên bảng
    const bar = document.createElement('div');
    bar.className = 'd-flex justify-content-between align-items-center gap-2 flex-wrap mb-2 no-print';
    bar.innerHTML = '<input type="search" class="form-control form-control-sm" style="max-width:280px" placeholder="🔍 Lọc nhanh trong bảng...">' +
                    '<small class="text-secondary count"></small>';
    wrap.parentNode.insertBefore(bar, wrap);
    const input = bar.querySelector('input'), count = bar.querySelector('.count');

    // Thanh phân trang phía dưới bảng
    const pager = document.createElement('div');
    pager.className = 'd-flex justify-content-end gap-1 mt-2 flex-wrap no-print';
    wrap.parentNode.insertBefore(pager, wrap.nextSibling);

    // Tiêu đề cột có thể sắp xếp (trừ cột thao tác/rỗng)
    const ths = table.tHead ? Array.from(table.tHead.rows[0].cells) : [];
    ths.forEach((th, idx) => {
      const t = th.textContent.trim();
      if (!t || /thao tác/i.test(t)) return;
      th.classList.add('sortable');
      th.title = 'Bấm để sắp xếp';
      th.addEventListener('click', () => {
        asc = (sortCol === idx) ? !asc : true; sortCol = idx;
        ths.forEach(x => x.textContent = x.textContent.replace(/ [▲▼]$/, ''));
        th.textContent = t + (asc ? ' ▲' : ' ▼');
        const val = r => r.cells[idx] ? r.cells[idx].textContent.trim() : '';
        const num = s => parseFloat(s.replace(/[^\d,-]/g, '').replace(',', '.'));
        rows.sort((a, b) => {
          const x = val(a), y = val(b), nx = num(x), ny = num(y);
          const c = (!isNaN(nx) && !isNaN(ny) && /\d/.test(x) && /\d/.test(y)) ? nx - ny : x.localeCompare(y, 'vi');
          return asc ? c : -c;
        });
        rows.forEach(r => tbody.appendChild(r));
        page = 1; render();
      });
    });

    input.addEventListener('input', () => { query = input.value.trim().toLowerCase(); page = 1; render(); });

    function render() {
      const match = rows.filter(r => !query || r.textContent.toLowerCase().includes(query));
      const pages = Math.max(1, Math.ceil(match.length / pageSize));
      if (page > pages) page = pages;
      rows.forEach(r => r.hidden = true);
      match.slice((page - 1) * pageSize, page * pageSize).forEach(r => r.hidden = false);
      count.textContent = match.length + ' / ' + rows.length + ' dòng';
      pager.innerHTML = '';
      if (pages <= 1) return;
      const add = (label, p, active, disabled) => {
        const b = document.createElement('button');
        b.type = 'button'; b.textContent = label;
        b.className = 'btn btn-sm ' + (active ? 'btn-primary' : 'btn-outline-secondary');
        b.disabled = disabled; b.addEventListener('click', () => { page = p; render(); });
        pager.appendChild(b);
      };
      add('‹', page - 1, false, page === 1);
      for (let p = 1; p <= pages; p++) if (p === 1 || p === pages || Math.abs(p - page) <= 1) add(p, p, p === page, false);
      add('›', page + 1, false, page === pages);
    }
    render();
  }
})();
