package ua.kpi.comsys.collections;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogAnalyzerTest {

    private LogAnalyzer analyzer;

    @BeforeEach
    void setUp() {
        analyzer = new LogAnalyzer();
    }

    private static String line(String ip) {
        return ip + " ident alice [01/May/2025:07:20:10 +0000] \"GET /index.html HTTP/1.1\" 200 9481";
    }

    private static List<String> repeat(String ip, int count) {
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            lines.add(line(ip));
        }
        return lines;
    }

    @Nested
    @DisplayName("getUniqueIps")
    class GetUniqueIps {

        @Test
        @DisplayName("null -> IllegalArgumentException з точним повідомленням")
        void nullLinesThrows() {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> analyzer.getUniqueIps(null));
            assertEquals("logLines cannot be null", ex.getMessage());
        }

        @Test
        @DisplayName("порожній список -> порожня множина")
        void emptyList() {
            assertTrue(analyzer.getUniqueIps(List.of()).isEmpty());
        }

        @Test
        @DisplayName("приклад з умови розпізнається")
        void exampleFromAssignment() {
            String example = "127.0.0.1 ident alice [01/May/2025:07:20:10 +0000] "
                    + "\"GET /index.html HTTP/1.1\" 200 9481";
            assertEquals(Set.of("127.0.0.1"), analyzer.getUniqueIps(List.of(example)));
        }

        @Test
        @DisplayName("дублікати IP повертаються один раз")
        void duplicatesRemoved() {
            List<String> lines = List.of(
                    line("10.0.0.1"), line("10.0.0.2"), line("10.0.0.1"), line("192.168.1.1"));
            assertEquals(Set.of("10.0.0.1", "10.0.0.2", "192.168.1.1"), analyzer.getUniqueIps(lines));
        }

        @Test
        @DisplayName("некоректні рядки та null-елементи ігноруються")
        void invalidLinesIgnored() {
            List<String> lines = Arrays.asList(
                    line("10.0.0.1"), "garbage", "", null, line("256.0.0.1"), line("10.0.0.2"));
            assertEquals(Set.of("10.0.0.1", "10.0.0.2"), analyzer.getUniqueIps(lines));
        }

        @Test
        @DisplayName("розмір відповіді '-' (0 байт) — коректний CLF")
        void dashAsSizeAccepted() {
            String noBody = "10.0.0.5 - - [01/May/2025:07:20:10 +0000] \"HEAD / HTTP/1.1\" 304 -";
            assertEquals(Set.of("10.0.0.5"), analyzer.getUniqueIps(List.of(noBody)));
        }
    }

    @Nested
    @DisplayName("розбір формату CLF")
    class LineFormat {

        @ParameterizedTest
        @ValueSource(strings = {
                "",
                "   ",
                "not a log line",
                "127.0.0.1",
                "127.0.0.1 ident alice",
                "127.0.0.1 ident alice 01/May/2025:07:20:10 +0000 \"GET / HTTP/1.1\" 200 9481",
                "127.0.0.1 ident alice [01/May/2025:07:20:10 +0000] GET / HTTP/1.1 200 9481",
                "127.0.0.1 ident alice [01/May/2025:07:20:10 +0000] \"GET / HTTP/1.1\" OK 9481",
                "127.0.0.1 ident alice [01/May/2025:07:20:10 +0000] \"GET / HTTP/1.1\" 200 abc",
                "127.0.0.1 ident alice [01/May/2025:07:20:10 +0000] \"GET / HTTP/1.1\" 200",
                "256.1.1.1 ident alice [01/May/2025:07:20:10 +0000] \"GET / HTTP/1.1\" 200 9481",
                "1.2.3 ident alice [01/May/2025:07:20:10 +0000] \"GET / HTTP/1.1\" 200 9481",
                "abc.def.ghi.jkl ident alice [01/May/2025:07:20:10 +0000] \"GET / HTTP/1.1\" 200 9481"
        })
        @DisplayName("рядок не у форматі CLF -> ігнорується")
        void invalidLineIgnored(String invalidLine) {
            assertTrue(analyzer.getUniqueIps(List.of(invalidLine)).isEmpty());
        }
    }

    @Nested
    @DisplayName("getTopIps")
    class GetTopIps {

        @Test
        @DisplayName("null -> IllegalArgumentException з точним повідомленням")
        void nullLinesThrows() {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> analyzer.getTopIps(null, 3));
            assertEquals("logLines cannot be null", ex.getMessage());
        }

        @ParameterizedTest
        @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
        @DisplayName("topN <= 0 -> IllegalArgumentException з точним повідомленням")
        void nonPositiveTopNThrows(int topN) {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> analyzer.getTopIps(List.of(line("10.0.0.1")), topN));
            assertEquals("topN must be greater than 0", ex.getMessage());
        }

        @Test
        @DisplayName("порожній список -> порожній результат")
        void emptyList() {
            assertTrue(analyzer.getTopIps(List.of(), 5).isEmpty());
        }

        @Test
        @DisplayName("сортування за спаданням частоти")
        void sortedByFrequencyDescending() {
            List<String> lines = new ArrayList<>();
            lines.addAll(repeat("10.0.0.1", 1));
            lines.addAll(repeat("10.0.0.2", 3));
            lines.addAll(repeat("10.0.0.3", 2));

            assertEquals(List.of("10.0.0.2", "10.0.0.3", "10.0.0.1"), analyzer.getTopIps(lines, 3));
        }

        @Test
        @DisplayName("повертає рівно topN найчастіших")
        void limitedToTopN() {
            List<String> lines = new ArrayList<>();
            lines.addAll(repeat("10.0.0.1", 5));
            lines.addAll(repeat("10.0.0.2", 4));
            lines.addAll(repeat("10.0.0.3", 3));
            lines.addAll(repeat("10.0.0.4", 2));

            assertEquals(List.of("10.0.0.1", "10.0.0.2"), analyzer.getTopIps(lines, 2));
        }

        @Test
        @DisplayName("нічия -> IP за алфавітом (за зростанням)")
        void tieBrokenAlphabetically() {
            List<String> lines = new ArrayList<>();
            lines.addAll(repeat("192.168.0.1", 2));
            lines.addAll(repeat("10.0.0.5", 2));
            lines.addAll(repeat("172.16.0.1", 2));
            lines.addAll(repeat("8.8.8.8", 3));

            assertEquals(List.of("8.8.8.8", "10.0.0.5", "172.16.0.1", "192.168.0.1"),
                    analyzer.getTopIps(lines, 4));
        }

        @Test
        @DisplayName("нічия порівнюється як рядки: \"10...\" іде раніше за \"9...\"")
        void tieIsLexicographicNotNumeric() {
            List<String> lines = List.of(line("9.9.9.9"), line("10.0.0.1"));
            assertEquals(List.of("10.0.0.1", "9.9.9.9"), analyzer.getTopIps(lines, 2));
        }

        @Test
        @DisplayName("унікальних IP менше за topN -> повертаються всі в правильному порядку")
        void fewerIpsThanTopN() {
            List<String> lines = new ArrayList<>();
            lines.addAll(repeat("10.0.0.2", 2));
            lines.addAll(repeat("10.0.0.1", 1));

            assertEquals(List.of("10.0.0.2", "10.0.0.1"), analyzer.getTopIps(lines, 10));
        }

        @Test
        @DisplayName("некоректні рядки не впливають на підрахунок")
        void invalidLinesNotCounted() {
            List<String> lines = new ArrayList<>(Arrays.asList("garbage", null, ""));
            lines.addAll(repeat("10.0.0.1", 1));
            lines.addAll(repeat("10.0.0.2", 2));
            lines.add("10.0.0.1 broken line");
            lines.add("10.0.0.1 broken line");

            assertEquals(List.of("10.0.0.2", "10.0.0.1"), analyzer.getTopIps(lines, 5));
        }
    }
}