package io.github.bharathgopalswamy.accessgate.service;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class CsvTest {

    @Test
    void quotesCommasQuotesAndLineBreaks() {
        assertThat(Csv.row(Arrays.asList("a,b", "say \"hi\"", "two\nlines", null, 5)))
                .isEqualTo("\"a,b\",\"say \"\"hi\"\"\",\"two\nlines\",,5\r\n");
    }

    @Test
    void neutralisesSpreadsheetFormulas() {
        assertThat(Csv.cell("=HYPERLINK(\"x\")")).startsWith("\"'=");
        assertThat(Csv.cell("+1")).isEqualTo("'+1");
        assertThat(Csv.cell("-2")).isEqualTo("'-2");
        assertThat(Csv.cell("@SUM(A1)")).isEqualTo("'@SUM(A1)");
        assertThat(Csv.cell("normal")).isEqualTo("normal");
    }
}
