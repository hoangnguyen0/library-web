package lib.web.crud;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import lib.core.Db;
import lib.web.BaseServlet;
import java.io.IOException;
import java.util.*;

/**
 * Controller CRUD dùng chung (/admin/{module}): một Servlet phục vụ mọi danh mục theo cấu hình trong Modules.
 * GET: danh sách + tìm kiếm + biểu mẫu thêm/sửa (?edit=id).   POST: action = save | delete | nút riêng của module.
 * Mẫu Post-Redirect-Get: thành công thì chuyển hướng kèm thông báo; lỗi nhập liệu thì hiển thị lại biểu mẫu với dữ liệu đã nhập.
 */
@WebServlet("/admin/*")
public class CrudServlet extends BaseServlet {

    private Module module(HttpServletRequest req) {
        String p = req.getPathInfo();
        return p == null ? null : Modules.get(p.replaceFirst("^/", ""));
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Module m = module(req);
        if (m == null) { resp.sendError(404); return; }
        int edit = intParam(req, "edit", 0);
        if (edit > 0) req.setAttribute("item", CrudDao.find(m, edit));
        show(req, resp, m);
    }

    private void show(HttpServletRequest req, HttpServletResponse resp, Module m) throws ServletException, IOException {
        req.setAttribute("module", m);
        req.setAttribute("rows", CrudDao.list(m, str(req, "q")));
        req.setAttribute("lookups", CrudDao.lookups(m));
        forward(req, resp, "crud.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Module m = module(req);
        if (m == null) { resp.sendError(404); return; }
        String action = str(req, "action"), back = "/admin/" + m.getKey();
        int id = intParam(req, "id", 0);
        try {
            if ("save".equals(action)) { save(req, resp, m); return; }
            String block = m.getGuard().check(action, id, me(req), null);
            if (block != null) flashErr(req, block);
            else if ("delete".equals(action) && m.isCanDelete()) { CrudDao.delete(m, id); flashOk(req, "Đã xóa."); }
            else {
                Action a = m.getActions().stream().filter(x -> x.getId().equals(action)).findFirst().orElse(null);
                if (a != null) { Db.update(a.getSql(), id); flashOk(req, "Đã thực hiện: " + a.getLabel() + "."); }
            }
        } catch (Db.DbException e) { flashErr(req, dbMessage(e)); }
        redirect(req, resp, back);
    }

    private void save(HttpServletRequest req, HttpServletResponse resp, Module m) throws ServletException, IOException {
        int id = intParam(req, "id", 0);
        Map<String, String> raw = new HashMap<>();
        for (Field f : m.getFields()) { String v = req.getParameter(f.getName()); if (v != null) raw.put(f.getName(), v); }
        Map<String, Object> typed = new LinkedHashMap<>();
        String err = CrudDao.parse(m, raw, id, typed);
        if (err == null) err = m.getGuard().check("save", id, me(req), typed);
        if (err != null) {                                    // hiển thị lại biểu mẫu với dữ liệu người dùng vừa nhập
            Map<String, Object> item = new HashMap<>(raw);
            for (Field f : m.getFields()) if ("checkbox".equals(f.getType())) item.put(f.getName(), raw.containsKey(f.getName()));
            item.put(m.getPk(), id);
            req.setAttribute("item", item);
            req.setAttribute("err", err);
            show(req, resp, m);
            return;
        }
        try {
            CrudDao.save(m, id, typed);
            flashOk(req, id == 0 ? "Đã thêm mới." : "Đã cập nhật.");
        } catch (Db.DbException e) { flashErr(req, dbMessage(e)); }
        redirect(req, resp, "/admin/" + m.getKey());
    }
}
