package cn.xuetu.knowledge.infrastructure;

import static org.junit.jupiter.api.Assertions.*;

import cn.xuetu.common.exception.ApiException;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class DocumentParserTest {
    private final DocumentParser parser = new DocumentParser();

    @Test
    void parsesMarkdownAndRejectsUnsupportedFormat() {
        var file =
                new MockMultipartFile(
                        "file",
                        "guide.md",
                        "text/markdown",
                        "课程实训知识".getBytes(StandardCharsets.UTF_8));
        assertEquals("课程实训知识", parser.parse(file).body());
        assertThrows(
                ApiException.class,
                () ->
                        parser.parse(
                                new MockMultipartFile(
                                        "file",
                                        "program.exe",
                                        "application/octet-stream",
                                        new byte[] {1})));
    }

    @Test
    void rejectsAnOversizedDocxEntryBeforeOpeningTheDocument() throws Exception {
        var out = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("word/document.xml"));
            byte[] block = new byte[1024 * 1024];
            for (int i = 0; i < 17; i++) {
                zip.write(block);
            }
            zip.closeEntry();
        }
        var error =
                assertThrows(
                        ApiException.class,
                        () ->
                                parser.parse(
                                        new MockMultipartFile(
                                                "file",
                                                "oversized.docx",
                                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                                out.toByteArray())));
        assertTrue(error.getMessage().contains("解压"));
    }

    @Test
    void extractsDocxParagraphsAndPdfText() throws Exception {
        try (var doc = new XWPFDocument();
                var out = new ByteArrayOutputStream()) {
            doc.createParagraph().createRun().setText("职业培训 DOCX 文档");
            doc.write(out);
            var result =
                    parser.parse(
                            new MockMultipartFile(
                                    "file",
                                    "guide.docx",
                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                    out.toByteArray()));
            assertTrue(result.body().contains("职业培训 DOCX 文档"));
        }
        try (var pdf = new PDDocument();
                var out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            pdf.addPage(page);
            try (var content = new PDPageContentStream(pdf, page)) {
                content.beginText();
                content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                content.newLineAtOffset(40, 700);
                content.showText("Training PDF sample");
                content.endText();
            }
            pdf.save(out);
            var result =
                    parser.parse(
                            new MockMultipartFile(
                                    "file", "guide.pdf", "application/pdf", out.toByteArray()));
            assertTrue(result.body().contains("Training PDF sample"));
            assertEquals(1, result.pages());
        }
    }
}
