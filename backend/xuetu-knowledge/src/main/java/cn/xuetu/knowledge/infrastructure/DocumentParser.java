package cn.xuetu.knowledge.infrastructure;

import cn.xuetu.common.exception.ApiException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.zip.ZipInputStream;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
public class DocumentParser {
    public static final int MAX_TEXT_LENGTH = 60000;
    private static final long MAX_FILE_BYTES = 8L * 1024 * 1024;

    public record ParsedDocument(String fileName, String type, String body, int pages) {}

    public ParsedDocument parse(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() > MAX_FILE_BYTES) {
            throw ApiException.bad("请选择不超过 8 MB 的知识文档");
        }
        String name =
                file.getOriginalFilename() == null
                        ? "document.txt"
                        : file.getOriginalFilename().replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1);
        if (name.length() > 180) {
            throw ApiException.bad("文件名称过长");
        }
        String lower = name.toLowerCase(Locale.ROOT);
        try {
            byte[] bytes = file.getBytes();
            ParsedDocument result;
            if (lower.endsWith(".pdf")) {
                result = pdf(name, bytes);
            } else if (lower.endsWith(".docx")) {
                result = docx(name, bytes);
            } else if (lower.endsWith(".txt")
                    || lower.endsWith(".md")
                    || lower.endsWith(".markdown")) {
                result =
                        new ParsedDocument(
                                name,
                                lower.endsWith(".txt") ? "TXT" : "MARKDOWN",
                                new String(bytes, StandardCharsets.UTF_8).replace("\uFEFF", ""),
                                0);
            } else {
                throw ApiException.bad("仅支持 PDF、DOCX、TXT 和 Markdown 文件");
            }
            String text = result.body().replace("\u0000", "").strip();
            if (text.isBlank()) {
                throw ApiException.bad("未提取到可索引的文字，扫描图片型 PDF 暂不支持");
            }
            if (text.length() > MAX_TEXT_LENGTH) {
                throw ApiException.bad("文档提取后的文字不得超过 60,000 字符");
            }
            return new ParsedDocument(name, result.type(), text, result.pages());
        } catch (IOException | RuntimeException exception) {
            if (exception instanceof ApiException api) {
                throw api;
            }
            throw ApiException.bad("文档解析失败，请确认文件格式和内容");
        }
    }

    private ParsedDocument pdf(String name, byte[] bytes) throws IOException {
        try (PDDocument document = Loader.loadPDF(bytes)) {
            if (document.getNumberOfPages() > 120) {
                throw ApiException.bad("PDF 超过 120 页，请拆分文档");
            }
            PDFTextStripper stripper = new PDFTextStripper();
            BoundedTextWriter text = new BoundedTextWriter();
            stripper.writeText(document, text);
            return new ParsedDocument(name, "PDF", text.toString(), document.getNumberOfPages());
        }
    }

    private void checkZip(byte[] bytes) throws IOException {
        int entries = 0;
        long expanded = 0;
        byte[] buffer = new byte[8192];
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            while (zip.getNextEntry() != null) {
                if (++entries > 512) {
                    throw ApiException.bad("DOCX 包含过多文件，请简化文档");
                }
                long entrySize = 0;
                int length;
                while ((length = zip.read(buffer)) != -1) {
                    entrySize += length;
                    expanded += length;
                    if (entrySize > 16L * 1024 * 1024 || expanded > 32L * 1024 * 1024) {
                        throw ApiException.bad("DOCX 解压后的内容过大，请拆分文档");
                    }
                }
            }
        }
    }

    private static final class BoundedTextWriter extends Writer {
        private final StringBuilder content = new StringBuilder();

        @Override
        public void write(char[] chars, int offset, int length) {
            if (content.length() + length > MAX_TEXT_LENGTH) {
                throw ApiException.bad("文档提取后的文字不得超过 60,000 字符");
            }
            content.append(chars, offset, length);
        }

        @Override
        public void flush() {}

        @Override
        public void close() {}

        @Override
        public String toString() {
            return content.toString();
        }
    }

    private ParsedDocument docx(String name, byte[] bytes) throws IOException {
        checkZip(bytes);
        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(bytes))) {
            StringBuilder text = new StringBuilder();
            document.getParagraphs().forEach(p -> text.append(p.getText()).append('\n'));
            document.getTables()
                    .forEach(
                            t ->
                                    t.getRows()
                                            .forEach(
                                                    row -> {
                                                        row.getTableCells()
                                                                .forEach(
                                                                        cell ->
                                                                                text.append(
                                                                                                cell
                                                                                                        .getText())
                                                                                        .append(
                                                                                                " | "));
                                                        text.append('\n');
                                                    }));
            return new ParsedDocument(name, "DOCX", text.toString(), 0);
        }
    }
}
