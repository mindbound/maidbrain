package local.maidbrain.routine;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 0.17.3: two versions of a routine compared as plain-language steps ({@link Render#lines}), for the History screen:
 * the lines in order, each kept, taken out or put in (a longest common subsequence), and a one-line summary. Only the
 * steps count; a change of layout alone (pieces moved, the same steps) is said in one line. Common code: the server
 * words the summaries, the client the comparison with the version in use.
 */
public final class Diff {
    private Diff() {}

    public enum Kind { SAME, OUT, IN }

    public record Line(Kind kind, String text) {}

    /** The steps of a routine's JSON as lines; null when it can't be read. */
    public static List<String> steps(String json) {
        Program p = json == null ? null : ProgramJson.read(json).program();
        return p == null ? null : Render.lines(p);
    }

    /** {@code a} to {@code b}: every line of both, in order, kept, taken out (only in a) or put in (only in b). */
    public static List<Line> lines(List<String> a, List<String> b) {
        int n = a.size(), m = b.size();
        int[][] l = new int[n + 1][m + 1];
        for (int i = n - 1; i >= 0; i--) {
            for (int j = m - 1; j >= 0; j--) {
                l[i][j] = a.get(i).equals(b.get(j)) ? l[i + 1][j + 1] + 1 : Math.max(l[i + 1][j], l[i][j + 1]);
            }
        }
        List<Line> out = new ArrayList<>();
        int i = 0, j = 0;
        while (i < n && j < m) {
            if (a.get(i).equals(b.get(j))) {
                out.add(new Line(Kind.SAME, a.get(i)));
                i++;
                j++;
            } else if (l[i + 1][j] >= l[i][j + 1]) {
                out.add(new Line(Kind.OUT, a.get(i++)));
            } else {
                out.add(new Line(Kind.IN, b.get(j++)));
            }
        }
        while (i < n) out.add(new Line(Kind.OUT, a.get(i++)));
        while (j < m) out.add(new Line(Kind.IN, b.get(j++)));
        return out;
    }

    /** Whether the steps are the same (layout and name aside). */
    public static boolean sameSteps(String jsonA, String jsonB) {
        return Objects.equals(steps(jsonA), steps(jsonB));
    }

    /**
     * What changed from {@code before} to {@code after}, in one line: "first version" (no before), "work as Farm for 2 h
     * → work as Farm for 1 h" (one step changed), "1 step changed, 2 added, 1 taken out", "only the layout", "no change".
     */
    public static String summary(String before, String after) {
        if (before == null) return "first version";
        List<String> a = steps(before), b = steps(after);
        if (a == null || b == null) return a == b ? "no change" : "can't be read";
        if (a.equals(b)) return sameStepsSummary(before, after);
        List<Line> d = lines(a, b);
        int changed = 0, in = 0, out = 0;
        String from = null, to = null;
        for (int k = 0; k < d.size(); k++) {
            Line x = d.get(k);
            if (x.kind() == Kind.OUT && k + 1 < d.size() && d.get(k + 1).kind() == Kind.IN) {
                changed++;
                from = x.text().trim();
                to = d.get(k + 1).text().trim();
                k++;
            } else if (x.kind() == Kind.OUT) out++;
            else if (x.kind() == Kind.IN) in++;
        }
        if (changed == 1 && in == 0 && out == 0) return clip(from, 40) + " → " + clip(to, 40);
        List<String> parts = new ArrayList<>();
        if (changed > 0) parts.add(changed + (changed == 1 ? " step changed" : " steps changed"));
        if (in > 0) parts.add(in + (in == 1 ? " step added" : " steps added"));
        if (out > 0) parts.add(out + (out == 1 ? " step taken out" : " steps taken out"));
        return String.join(", ", parts);
    }

    /** The steps read the same: what else differs (the name, where the pieces lie, a setting the lines don't show). */
    static String sameStepsSummary(String before, String after) {
        Program pa = ProgramJson.read(before).program(), pb = ProgramJson.read(after).program();
        if (pa == null || pb == null) return "no change";
        boolean renamed = !Objects.equals(pa.name, pb.name);
        pa.name = pb.name;
        if (ProgramJson.write(pa).equals(ProgramJson.write(pb))) return renamed ? "only its name" : "no change";
        // 0.26.0: the notes (never run) said apart from the layout and the settings
        boolean notes = !Objects.equals(pa.notes == null ? null : ProgramJson.notesJson(pa.notes).toString(), pb.notes == null ? null : ProgramJson.notesJson(pb.notes).toString());
        pa.notes = null;
        pb.notes = null;
        boolean laid = !ProgramJson.write(pa).equals(ProgramJson.write(pb));
        pa.clearLayout();
        pb.clearLayout();
        if (!ProgramJson.write(pa).equals(ProgramJson.write(pb))) return "a setting changed";
        List<String> parts = new ArrayList<>();
        if (renamed) parts.add("its name");
        if (notes) parts.add("its notes");
        if (laid) parts.add("the layout");
        if (parts.isEmpty()) return "no change";
        return parts.size() == 1 ? "only " + parts.getFirst() : String.join(", ", parts.subList(0, parts.size() - 1)) + " and " + parts.getLast();
    }

    static String clip(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
