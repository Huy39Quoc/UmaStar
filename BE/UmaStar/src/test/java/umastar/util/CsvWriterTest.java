package umastar.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvWriterTest {

    @Test
    void writesBomCrlfQuotesPlainBigDecimalsAndSanitizesFormulas() {
        byte[] bytes = new CsvWriter()
                .row("Tên", "Ghi chú", "Số tiền", "Âm")
                .row("CLB \"Ngôi Sao\", HN", "=SUM(A1:A2)", new BigDecimal("1250000.50"), new BigDecimal("-150.00"))
                .blankLine()
                .row("+CMD", "-danger", "@hack", null)
                .toBytes();

        String text = new String(bytes, StandardCharsets.UTF_8);
        assertTrue(text.startsWith("\uFEFF"));
        assertTrue(text.contains("\r\n"));
        assertTrue(text.contains("\"CLB \"\"Ngôi Sao\"\", HN\",'=SUM(A1:A2),1250000.50,-150.00\r\n"));
        assertTrue(text.contains("\r\n\r\n'+CMD,'-danger,'@hack,\r\n"));
        assertEquals("", CsvWriter.format(null));
    }
}

