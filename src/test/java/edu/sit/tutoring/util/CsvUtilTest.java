package edu.sit.tutoring.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * The quoting rules are the contract between the writer and the reader, so both directions
 * are pinned here: what a line looks like, and what comes back out of it.
 */
class CsvUtilTest {

    @Test
    void plainFieldsAreWrittenWithoutQuotes() {
        assertEquals("Amina Yusuf,amina,CS102",
                CsvUtil.formatLine(Arrays.asList("Amina Yusuf", "amina", "CS102")));
    }

    @Test
    void fieldsContainingCommasAreQuoted() {
        assertEquals("\"Library, Level 3\",6",
                CsvUtil.formatLine(Arrays.asList("Library, Level 3", "6")));
    }

    @Test
    void quotesAreDoubledInsideQuotedFields() {
        assertEquals("\"He said \"\"hello\"\"\",x",
                CsvUtil.formatLine(Arrays.asList("He said \"hello\"", "x")));
    }

    @Test
    void lineBreaksBecomeSpacesSoOneRecordStaysOneLine() {
        String line = CsvUtil.formatLine(Arrays.asList("first\nsecond\r\nthird", "x"));

        assertEquals("first second third,x", line);
        assertFalse(line.contains("\n"));
    }

    @Test
    void nullFieldIsWrittenAsEmpty() {
        assertEquals("a,,c", CsvUtil.formatLine(Arrays.asList("a", null, "c")));
    }

    @Test
    void parsingUndoesQuoting() {
        List<String> fields = Arrays.asList("Yusuf, Amina", "He said \"hi\"", "MATH101");

        assertEquals(fields, CsvUtil.parseLine(CsvUtil.formatLine(fields)));
    }

    @Test
    void emptyFieldsSurviveTheRoundTrip() {
        List<String> fields = Arrays.asList("", "b", "");

        assertEquals(fields, CsvUtil.parseLine(CsvUtil.formatLine(fields)));
    }

    @Test
    void trailingEmptyFieldIsKept() {
        assertEquals(Arrays.asList("a", "b", ""), CsvUtil.parseLine("a,b,"));
    }

    @Test
    void blankLineIsOneEmptyField() {
        assertEquals(Arrays.asList(""), CsvUtil.parseLine(""));
    }

    @Test
    void strayQuoteInsideAFieldIsReadAsTextNotAsAnError() {
        assertEquals(Arrays.asList("5\" screen"), CsvUtil.parseLine("5\" screen"));
    }
}
