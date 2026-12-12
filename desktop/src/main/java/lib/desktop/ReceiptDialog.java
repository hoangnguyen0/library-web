package lib.desktop;

import javax.swing.*;
import java.awt.*;
import java.awt.print.*;
import java.io.File;

/** Hộp thoại xem phiếu: In (máy in / "Microsoft Print to PDF") và Xuất PDF. */
public class ReceiptDialog extends JDialog {
    private final ReceiptPanel panel;

    public ReceiptDialog(Window owner, ReceiptPanel panel) {
        super(owner, "Phiếu / Biên lai", ModalityType.APPLICATION_MODAL);
        this.panel = panel;
        JScrollPane sp = new JScrollPane(panel); sp.setBorder(null); sp.getVerticalScrollBar().setUnitIncrement(16);
        JButton print = Ui.primary("🖨  In phiếu"), pdf = new JButton("📄  Xuất PDF"), close = new JButton("Đóng");
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10)); bar.add(print); bar.add(pdf); bar.add(close);
        add(sp, BorderLayout.CENTER); add(bar, BorderLayout.SOUTH);
        print.addActionListener(e -> print()); pdf.addActionListener(e -> exportPdf()); close.addActionListener(e -> dispose());
        setSize(panel.getPreferredSize().width + 40, Math.min(panel.getPreferredSize().height + 90, 860));
        setLocationRelativeTo(owner);
    }

    private void print() {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("Phieu thu vien");
        job.setPrintable((Graphics g, PageFormat pf, int page) -> {
            if (page > 0) return Printable.NO_SUCH_PAGE;
            Graphics2D g2 = (Graphics2D) g;
            g2.translate(pf.getImageableX(), pf.getImageableY());
            double s = Math.min(1.0, pf.getImageableWidth() / panel.getWidth());      // thu nhỏ cho vừa khổ giấy
            g2.scale(s, s);
            panel.printAll(g2);
            return Printable.PAGE_EXISTS;
        });
        if (job.printDialog()) {
            try { job.print(); } catch (PrinterException ex) { Ui.error(this, "Lỗi in: " + ex.getMessage()); }
        }
    }

    private void exportPdf() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("phieu-thu-vien.pdf"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = fc.getSelectedFile();
        if (!f.getName().toLowerCase().endsWith(".pdf")) f = new File(f.getPath() + ".pdf");
        try { PdfExporter.export(panel.toImage(2.0), f); Ui.info(this, "Đã xuất PDF:\n" + f.getAbsolutePath()); }
        catch (Exception ex) { Ui.error(this, "Lỗi xuất PDF: " + ex.getMessage()); }
    }
}
