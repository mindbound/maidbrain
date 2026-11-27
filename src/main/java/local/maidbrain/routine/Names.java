package local.maidbrain.routine;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Close names, for "did you mean". */
public final class Names {
    private Names() {}

    /** " (did you mean go_to?)", or "" when nothing is close. */
    public static String suggest(String name, Collection<String> known) {
        List<String> close = close(name, known, 3);
        return close.isEmpty() ? "" : " (did you mean " + String.join(" or ", close) + "?)";
    }

    /** Up to {@code max} known names close to this one: containing it, contained in it, or a small edit away. */
    public static List<String> close(String name, Collection<String> known, int max) {
        String n = norm(name);
        List<String> out = new ArrayList<>();
        if (n.isEmpty()) return out;
        List<String> sorted = new ArrayList<>(known);
        sorted.sort(Comparator.comparingInt(k -> distance(n, norm(k))));
        for (String k : sorted) {
            String kn = norm(k);
            int d = distance(n, kn);
            if (kn.contains(n) || n.contains(kn) || d <= Math.max(1, Math.min(n.length(), kn.length()) / 3)) out.add(k);
            if (out.size() >= max) break;
        }
        return out;
    }

    static String norm(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT).replaceAll("[\\s_-]+", " ").trim();
    }

    /** Edit distance, a swap of two neighbours counting as one edit (0.17.4: "palce" is one from "place"). */
    public static int distance(String a, String b) {
        int n = a.length(), m = b.length();
        int[][] d = new int[n + 1][m + 1];
        for (int i = 0; i <= n; i++) d[i][0] = i;
        for (int j = 0; j <= m; j++) d[0][j] = j;
        for (int i = 1; i <= n; i++) {
            for (int j = 1; j <= m; j++) {
                int c = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                d[i][j] = Math.min(Math.min(d[i - 1][j] + 1, d[i][j - 1] + 1), d[i - 1][j - 1] + c);
                if (i > 1 && j > 1 && a.charAt(i - 1) == b.charAt(j - 2) && a.charAt(i - 2) == b.charAt(j - 1))
                    d[i][j] = Math.min(d[i][j], d[i - 2][j - 2] + 1);
            }
        }
        return d[n][m];
    }
}
