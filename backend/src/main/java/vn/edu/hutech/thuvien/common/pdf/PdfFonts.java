package vn.edu.hutech.thuvien.common.pdf;

import java.io.IOException;
import java.io.InputStream;

import com.lowagie.text.Font;
import com.lowagie.text.pdf.BaseFont;

import org.springframework.stereotype.Component;

/**
 * Font Unicode (DejaVu Sans, thường và đậm) nạp từ classpath {@code /fonts} và nhúng vào PDF
 * để hiển thị đủ dấu tiếng Việt.
 */
@Component
public class PdfFonts {

    private static final String REGULAR = "/fonts/DejaVuSans.ttf";
    private static final String BOLD = "/fonts/DejaVuSans-Bold.ttf";

    private final BaseFont regular;
    private final BaseFont bold;

    public PdfFonts() {
        this.regular = load(REGULAR);
        this.bold = load(BOLD);
    }

    public Font regular(float size) {
        return new Font(regular, size);
    }

    public Font bold(float size) {
        return new Font(bold, size);
    }

    private static BaseFont load(String path) {
        try (InputStream in = PdfFonts.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Không tìm thấy font " + path);
            }
            byte[] bytes = in.readAllBytes();
            String name = path.substring(path.lastIndexOf('/') + 1);
            return BaseFont.createFont(name, BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, bytes, null);
        } catch (IOException e) {
            throw new IllegalStateException("Không đọc được font " + path, e);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Không nạp được font " + path, e);
        }
    }
}
