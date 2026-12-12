package vn.edu.hutech.thuvien.catalog.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Pattern;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import vn.edu.hutech.thuvien.audit.Audited;
import vn.edu.hutech.thuvien.catalog.entity.Author;
import vn.edu.hutech.thuvien.catalog.entity.Book;
import vn.edu.hutech.thuvien.catalog.entity.BookCopy;
import vn.edu.hutech.thuvien.catalog.entity.CatalogItem;
import vn.edu.hutech.thuvien.catalog.entity.Category;
import vn.edu.hutech.thuvien.catalog.entity.CopyStatus;
import vn.edu.hutech.thuvien.catalog.entity.Publisher;
import vn.edu.hutech.thuvien.catalog.repository.AuthorRepository;
import vn.edu.hutech.thuvien.catalog.repository.BookCopyRepository;
import vn.edu.hutech.thuvien.catalog.repository.BookRepository;
import vn.edu.hutech.thuvien.catalog.repository.CategoryRepository;
import vn.edu.hutech.thuvien.catalog.repository.NamedItemRepository;
import vn.edu.hutech.thuvien.catalog.repository.PublisherRepository;
import vn.edu.hutech.thuvien.common.exception.BusinessException;

/**
 * Import sách từ file Excel (.xlsx, tối đa 5MB) theo file mẫu: ISBN, Tên sách, Tác giả (phân cách ;), Thể loại,
 * NXB, Năm XB, Giá, Mô tả, Số bản. Mọi dòng được kiểm tra trước; nếu có lỗi và không bật skipErrors thì không ghi gì.
 * Tác giả, thể loại, NXB chưa có sẽ được tạo theo tên; bản sao có mã vạch tự sinh BC + 6 số tăng dần.
 */
@Service
public class BookImportService {

    public static final long MAX_BYTES = 5L * 1024 * 1024;
    static final int MAX_COPIES = 50;
    static final String[] HEADERS = {"ISBN", "Tên sách", "Tác giả (phân cách ;)", "Thể loại", "NXB", "Năm XB",
            "Giá", "Mô tả", "Số bản"};

    private static final Pattern ISBN = Pattern.compile("^(?=(?:[^0-9]*[0-9]){10,13}[^0-9]*$)[0-9-]+$");
    private static final int COLUMNS = 9;

    private final BookRepository books;
    private final BookCopyRepository copies;
    private final AuthorRepository authors;
    private final CategoryRepository categories;
    private final PublisherRepository publishers;
    private final Clock clock;

    public BookImportService(BookRepository books, BookCopyRepository copies, AuthorRepository authors,
                             CategoryRepository categories, PublisherRepository publishers, Clock clock) {
        this.books = books;
        this.copies = copies;
        this.authors = authors;
        this.categories = categories;
        this.publishers = publishers;
        this.clock = clock;
    }

    /** File xlsx mẫu: dòng tiêu đề in đậm và một dòng ví dụ. */
    public byte[] template() {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Sách");
            Font bold = workbook.createFont();
            bold.setBold(true);
            CellStyle header = workbook.createCellStyle();
            header.setFont(bold);
            Row head = sheet.createRow(0);
            for (int i = 0; i < HEADERS.length; i++) {
                Cell cell = head.createCell(i);
                cell.setCellValue(HEADERS[i]);
                cell.setCellStyle(header);
            }
            String[] example = {"978-0-13-235088-4", "Clean Code", "Robert C. Martin", "Công nghệ thông tin",
                    "Prentice Hall", "2008", "300000", "Sách về viết mã sạch", "2"};
            Row row = sheet.createRow(1);
            for (int i = 0; i < example.length; i++) {
                row.createCell(i).setCellValue(example[i]);
            }
            for (int i = 0; i < HEADERS.length; i++) {
                sheet.autoSizeColumn(i);
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Không tạo được file Excel mẫu", e);
        }
    }

    @Audited(action = "IMPORT", entityType = "BOOK")
    @Transactional
    public BookImportResult importBooks(MultipartFile file, boolean skipErrors) {
        List<RawRow> rawRows = read(file);

        Set<String> knownIsbn = new HashSet<>();
        for (String isbn : books.findAllIsbns()) {
            knownIsbn.add(digits(isbn));
        }
        Map<String, Integer> seenInFile = new HashMap<>();
        int maxYear = LocalDate.now(clock).getYear() + 1;

        List<ParsedRow> valid = new ArrayList<>();
        List<BookImportResult.RowError> errors = new ArrayList<>();
        for (RawRow raw : rawRows) {
            List<String> problems = new ArrayList<>();
            ParsedRow parsed = parse(raw, problems, knownIsbn, seenInFile, maxYear);
            if (problems.isEmpty()) {
                valid.add(parsed);
                seenInFile.put(digits(parsed.isbn()), raw.number());
            } else {
                errors.add(new BookImportResult.RowError(raw.number(), String.join("; ", problems)));
            }
        }

        if (!errors.isEmpty() && !skipErrors) {
            return new BookImportResult(0, errors.size(), errors);
        }
        save(valid);
        return new BookImportResult(valid.size(), errors.size(), errors);
    }

    // ---- đọc file ----

    private record RawRow(int number, String[] cells) {
    }

    private record ParsedRow(String isbn, String title, List<String> authorNames, String category, String publisher,
                             Integer year, long price, String description, int copies) {
    }

    private static List<RawRow> read(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Chưa chọn file Excel");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BusinessException("File Excel tối đa 5MB");
        }
        String name = file.getOriginalFilename();
        if (name == null || !name.toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            throw new BusinessException("Chỉ chấp nhận file Excel định dạng .xlsx");
        }
        try (InputStream in = file.getInputStream(); Workbook workbook = new XSSFWorkbook(in)) {
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();
            Row header = sheet.getRow(sheet.getFirstRowNum());
            if (header == null || !"isbn".equalsIgnoreCase(text(header.getCell(0), formatter))) {
                throw new BusinessException("Sai mẫu file: cột đầu tiên phải là ISBN, hãy tải file mẫu");
            }
            List<RawRow> rows = new ArrayList<>();
            for (int r = sheet.getFirstRowNum() + 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) {
                    continue;
                }
                String[] cells = new String[COLUMNS];
                boolean blank = true;
                for (int c = 0; c < COLUMNS; c++) {
                    cells[c] = text(row.getCell(c), formatter);
                    blank &= cells[c].isEmpty();
                }
                if (!blank) {
                    rows.add(new RawRow(r + 1, cells));
                }
            }
            return rows;
        } catch (BusinessException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            throw new BusinessException("Không đọc được file Excel, hãy kiểm tra file là .xlsx hợp lệ");
        }
    }

    /** Giá trị ô dưới dạng chuỗi đã cắt khoảng trắng; số nguyên không bị đổi sang dạng khoa học. */
    private static String text(Cell cell, DataFormatter formatter) {
        if (cell == null) {
            return "";
        }
        if (cell.getCellType() == CellType.NUMERIC) {
            double value = cell.getNumericCellValue();
            return (value == Math.rint(value) ? BigDecimal.valueOf((long) value) : BigDecimal.valueOf(value))
                    .toPlainString();
        }
        return formatter.formatCellValue(cell).trim();
    }

    // ---- kiểm tra từng dòng ----

    private ParsedRow parse(RawRow raw, List<String> problems, Set<String> knownIsbn,
                            Map<String, Integer> seenInFile, int maxYear) {
        String[] c = raw.cells();
        String isbn = c[0];
        if (isbn.isEmpty()) {
            problems.add("ISBN không được để trống");
        } else if (!ISBN.matcher(isbn).matches()) {
            problems.add("ISBN gồm 10 đến 13 chữ số, có thể có dấu gạch ngang");
        } else if (isbn.length() > 20) {
            problems.add("ISBN tối đa 20 ký tự");
        } else if (knownIsbn.contains(digits(isbn))) {
            problems.add("ISBN " + isbn + " đã tồn tại trong hệ thống");
        } else if (seenInFile.containsKey(digits(isbn))) {
            problems.add("ISBN " + isbn + " trùng với dòng " + seenInFile.get(digits(isbn)));
        }

        String title = c[1];
        if (title.isEmpty()) {
            problems.add("Tên sách không được để trống");
        } else if (title.length() > 255) {
            problems.add("Tên sách tối đa 255 ký tự");
        }

        List<String> authorNames = splitAuthors(c[2]);
        if (authorNames.isEmpty()) {
            problems.add("Phải có ít nhất một tác giả");
        } else if (authorNames.stream().anyMatch(a -> a.length() > 150)) {
            problems.add("Tên tác giả tối đa 150 ký tự");
        }
        requireName(c[3], "Thể loại", problems);
        requireName(c[4], "Nhà xuất bản", problems);

        Integer year = null;
        if (!c[5].isEmpty()) {
            Long parsed = parseWhole(c[5]);
            if (parsed == null || parsed < 1000 || parsed > maxYear) {
                problems.add("Năm xuất bản phải là số từ 1000 đến " + maxYear);
            } else {
                year = parsed.intValue();
            }
        }

        long price = 0;
        if (!c[6].isEmpty()) {
            Long parsed = parseWhole(c[6]);
            if (parsed == null || parsed < 0) {
                problems.add("Giá phải là số nguyên không âm");
            } else {
                price = parsed;
            }
        }

        int copyCount = 0;
        if (!c[8].isEmpty()) {
            Long parsed = parseWhole(c[8]);
            if (parsed == null || parsed < 0 || parsed > MAX_COPIES) {
                problems.add("Số bản phải là số nguyên từ 0 đến " + MAX_COPIES);
            } else {
                copyCount = parsed.intValue();
            }
        }

        String description = c[7].isEmpty() ? null : c[7];
        return new ParsedRow(isbn, title, authorNames, c[3], c[4], year, price, description, copyCount);
    }

    private static void requireName(String value, String label, List<String> problems) {
        if (value.isEmpty()) {
            problems.add(label + " không được để trống");
        } else if (value.length() > 150) {
            problems.add(label + " tối đa 150 ký tự");
        }
    }

    private static List<String> splitAuthors(String cell) {
        Set<String> names = new LinkedHashSet<>();
        for (String part : cell.split(";")) {
            String name = part.trim();
            if (!name.isEmpty()) {
                names.add(name);
            }
        }
        return new ArrayList<>(names);
    }

    /** Số nguyên từ chuỗi (chấp nhận "2008" hoặc "2008.0"); null nếu không phải số nguyên. */
    private static Long parseWhole(String value) {
        try {
            return new BigDecimal(value).longValueExact();
        } catch (NumberFormatException | ArithmeticException e) {
            return null;
        }
    }

    /** ISBN chuẩn hóa để so sánh trùng: chỉ giữ chữ số. */
    private static String digits(String isbn) {
        return isbn.replace("-", "");
    }

    // ---- ghi CSDL ----

    private void save(List<ParsedRow> rows) {
        Map<String, Author> authorCache = new HashMap<>();
        Map<String, Category> categoryCache = new HashMap<>();
        Map<String, Publisher> publisherCache = new HashMap<>();
        long barcodeNumber = copies.maxAutoBarcodeNumber();

        List<BookCopy> newCopies = new ArrayList<>();
        for (ParsedRow row : rows) {
            Book book = new Book();
            book.setIsbn(row.isbn());
            book.setTitle(row.title());
            book.setCategory(resolve(row.category(), categoryCache, categories, Category::new));
            book.setPublisher(resolve(row.publisher(), publisherCache, publishers, Publisher::new));
            Set<Author> bookAuthors = new LinkedHashSet<>();
            for (String name : row.authorNames()) {
                bookAuthors.add(resolve(name, authorCache, authors, Author::new));
            }
            book.setAuthors(bookAuthors);
            book.setPublishYear(row.year());
            book.setDescription(row.description());
            book.setPrice(row.price());
            books.save(book);

            for (int i = 0; i < row.copies(); i++) {
                BookCopy copy = new BookCopy();
                copy.setBook(book);
                copy.setBarcode(String.format("BC%06d", ++barcodeNumber));
                copy.setStatus(CopyStatus.AVAILABLE);
                newCopies.add(copy);
            }
        }
        copies.saveAll(newCopies);
    }

    /** Tìm theo tên (không phân biệt hoa thường), chưa có thì tạo mới; nhớ trong cache của lần import này. */
    private static <T extends CatalogItem> T resolve(String name, Map<String, T> cache,
                                                     NamedItemRepository<T> repository, Supplier<T> factory) {
        String key = name.toLowerCase(Locale.ROOT);
        T cached = cache.get(key);
        if (cached != null) {
            return cached;
        }
        T item = repository.findByNameIgnoreCase(name).orElseGet(() -> {
            T created = factory.get();
            created.setName(name);
            return repository.save(created);
        });
        cache.put(key, item);
        return item;
    }
}
