package lib.desktop;

import com.lowagie.text.Document;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileOutputStream;

/** Xuất phiếu ra PDF (OpenPDF): nhúng ảnh phiếu vào trang A4 nên luôn đúng tiếng Việt, không phụ thuộc font hệ thống. */
public final class PdfExporter {
    public static void export(BufferedImage img, File file) throws Exception {
        Document doc = new Document(PageSize.A4, 28, 28, 28, 28);
        try (FileOutputStream out = new FileOutputStream(file)) {
            com.lowagie.text.pdf.PdfWriter.getInstance(doc, out);
            doc.open();
            Image pdfImg = Image.getInstance(img, null);
            pdfImg.scaleToFit(PageSize.A4.getWidth() - 56, PageSize.A4.getHeight() - 56);
            doc.add(pdfImg);
            doc.close();
        }
    }
}
