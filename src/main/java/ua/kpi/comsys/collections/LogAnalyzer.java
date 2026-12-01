package ua.kpi.comsys.collections;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LogAnalyzer {

    private static final String OCTET = "(?:25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)";
    private static final Pattern CLF_LINE = Pattern.compile(
            "^(?<ip>" + OCTET + "(?:\\." + OCTET + "){3})"
                    + " \\S+"
                    + " \\S+"
                    + " \\[\\d{2}/[A-Za-z]{3}/\\d{4}:\\d{2}:\\d{2}:\\d{2} [+-]\\d{4}\\]"
                    + " \"[^\"]*\""
                    + " \\d{3}"
                    + " (?:\\d+|-)$");

    public Set<String> getUniqueIps(List<String> logLines) {
        requireLines(logLines);

        Set<String> uniqueIps = new HashSet<>();
        for (String line : logLines) {
            String ip = extractIp(line);
            if (ip != null) {
                uniqueIps.add(ip);
            }
        }
        return uniqueIps;
    }

    public List<String> getTopIps(List<String> logLines, int topN) {
        requireLines(logLines);
        if (topN <= 0) {
            throw new IllegalArgumentException("topN must be greater than 0");
        }

        Map<String, Integer> counts = new HashMap<>();
        for (String line : logLines) {
            String ip = extractIp(line);
            if (ip != null) {
                counts.merge(ip, 1, Integer::sum);
            }
        }

        List<String> ips = new ArrayList<>(counts.keySet());
        ips.sort((a, b) -> {
            int byFrequency = Integer.compare(counts.get(b), counts.get(a));
            if (byFrequency != 0) {
                return byFrequency;
            }
            return a.compareTo(b);
        });

        int limit = Math.min(topN, ips.size());
        return new ArrayList<>(ips.subList(0, limit));
    }

    private static void requireLines(List<String> logLines) {
        if (logLines == null) {
            throw new IllegalArgumentException("logLines cannot be null");
        }
    }

    private static String extractIp(String line) {
        if (line == null) {
            return null;
        }
        Matcher matcher = CLF_LINE.matcher(line.strip());
        return matcher.matches() ? matcher.group("ip") : null;
    }
}