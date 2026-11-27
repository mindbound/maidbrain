package local.maidbrain.routine;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import java.io.StringReader;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 0.17.3: the editor's JSON view in colour: what each character of the text is (a key, a string, a number, true, false
 * or null, punctuation), and where JSON that doesn't read goes wrong. Common code with no client classes, so the
 * self-test checks it on the server.
 */
public final class JsonTokens {
    private JsonTokens() {}

    public static final byte OTHER = 0, KEY = 1, STRING = 2, NUMBER = 3, LITERAL = 4, PUNCT = 5;

    /** What each character is. A string runs to its closing quote or the end of its line. */
    public static byte[] kinds(String s) {
        byte[] out = new byte[s.length()];
        int i = 0, n = s.length();
        while (i < n) {
            char c = s.charAt(i);
            if (c == '"') {
                int j = i + 1;
                while (j < n && s.charAt(j) != '"' && s.charAt(j) != '\n') j += s.charAt(j) == '\\' && j + 1 < n && s.charAt(j + 1) != '\n' ? 2 : 1;
                int end = j < n && s.charAt(j) == '"' ? j + 1 : j;
                int k = end;
                while (k < n && (s.charAt(k) == ' ' || s.charAt(k) == '\t' || s.charAt(k) == '\r' || s.charAt(k) == '\n')) k++;
                byte kind = k < n && s.charAt(k) == ':' ? KEY : STRING;
                for (int x = i; x < end; x++) out[x] = kind;
                i = end;
            } else if (c == '-' || Character.isDigit(c)) {
                int j = i + 1;
                while (j < n && (Character.isDigit(s.charAt(j)) || ".eE+-".indexOf(s.charAt(j)) >= 0)) j++;
                for (int x = i; x < j; x++) out[x] = NUMBER;
                i = j;
            } else if (Character.isLetter(c)) {
                int j = i + 1;
                while (j < n && Character.isLetter(s.charAt(j))) j++;
                String w = s.substring(i, j);
                byte kind = w.equals("true") || w.equals("false") || w.equals("null") ? LITERAL : OTHER;
                for (int x = i; x < j; x++) out[x] = kind;
                i = j;
            } else {
                if ("{}[]:,".indexOf(c) >= 0) out[i] = PUNCT;
                i++;
            }
        }
        return out;
    }

    private static final Pattern AT = Pattern.compile("line (\\d+) column (\\d+)");
    private static final TypeAdapter<JsonElement> ELEMENT = new Gson().getAdapter(JsonElement.class);

    /**
     * Where JSON that doesn't read goes wrong: {start, end} of the characters to mark (Gson points just after the
     * character it stopped at, sometimes one further), or null when it reads (or the place isn't known, e.g. a fenced
     * text).
     */
    public static int[] error(String text) {
        if (text == null || text.trim().isEmpty() || text.trim().startsWith("```")) return null;
        try {
            JsonReader r = new JsonReader(new StringReader(text));
            r.setLenient(false);
            ELEMENT.read(r);
            r.peek(); // throws on anything after the end
            return null;
        } catch (Exception x) {
            String m = x.getMessage();
            Matcher mt = m == null ? null : AT.matcher(m);
            if (mt == null || !mt.find()) return null;
            int line = Integer.parseInt(mt.group(1)), col = Integer.parseInt(mt.group(2));
            int start = 0;
            for (int l = 1; l < line; l++) {
                int nl = text.indexOf('\n', start);
                if (nl < 0) return null;
                start = nl + 1;
            }
            int eol = text.indexOf('\n', start);
            if (eol < 0) eol = text.length();
            int a = Math.max(start, Math.min(eol, start + col - 2)), b = Math.max(a + 1, Math.min(eol, start + col));
            if (a >= eol) { // at the end of its line (or of the text): the last character before it
                a = Math.max(start, eol - 1);
                b = Math.max(a + 1, eol);
            }
            return new int[]{Math.min(a, text.length()), Math.min(b, text.length())};
        }
    }

    // ---- 0.17.4: where a problem found in JSON that reads is -----------------------------------------------------

    /** Where a key and its value are in the text: {@code keyFrom} is -1 for a list's items and the top. */
    public record Spot(int keyFrom, int keyTo, int valueFrom, int valueTo) {}

    /**
     * Every key and value in JSON that reads, by its path as {@link Problem.Path} writes it ("steps 3 › then 1 ›
     * place"; a list's items as "steps 3"); empty for text that doesn't read or comes in a ``` fence.
     */
    public static java.util.Map<String, Spot> locate(String text) {
        java.util.Map<String, Spot> out = new java.util.HashMap<>();
        if (text == null || text.trim().startsWith("```")) return out;
        try {
            new Walker(text, out).top();
        } catch (RuntimeException e) {
            // not JSON after all: what was found so far
        }
        return out;
    }

    private static final class Walker {
        final String s;
        final java.util.Map<String, Spot> out;
        int i;

        Walker(String s, java.util.Map<String, Spot> out) {
            this.s = s;
            this.out = out;
        }

        void top() {
            space();
            value(Problem.Path.ROOT, -1, -1);
        }

        void space() {
            while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
        }

        /** Reads a value at {@code i}, records it under {@code path} with its key's place (if any). */
        void value(Problem.Path path, int keyFrom, int keyTo) {
            int from = i;
            char c = s.charAt(i);
            if (c == '{') {
                i++;
                space();
                if (s.charAt(i) == '}') i++;
                else while (true) {
                    space();
                    int kf = i;
                    String k = string();
                    int kt = i;
                    space();
                    expect(':');
                    space();
                    value(path.key(k), kf, kt);
                    space();
                    if (s.charAt(i) == ',') {
                        i++;
                        continue;
                    }
                    expect('}');
                    break;
                }
            } else if (c == '[') {
                i++;
                space();
                int n = 0;
                if (s.charAt(i) == ']') i++;
                else while (true) {
                    space();
                    value(path.index(n++), -1, -1);
                    space();
                    if (s.charAt(i) == ',') {
                        i++;
                        continue;
                    }
                    expect(']');
                    break;
                }
            } else if (c == '"') {
                string();
            } else {
                while (i < s.length() && ",]} \t\r\n".indexOf(s.charAt(i)) < 0) i++;
            }
            if (!path.parts().isEmpty()) out.put(path.toString(), new Spot(keyFrom, keyTo, from, i)); // a key twice: the last, as Gson reads it
        }

        String string() {
            expect('"');
            StringBuilder b = new StringBuilder();
            while (s.charAt(i) != '"') {
                char c = s.charAt(i++);
                if (c == '\\') {
                    char e = s.charAt(i++);
                    switch (e) {
                        case 'n' -> b.append('\n');
                        case 't' -> b.append('\t');
                        case 'r' -> b.append('\r');
                        case 'b' -> b.append('\b');
                        case 'f' -> b.append('\f');
                        case 'u' -> {
                            b.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                            i += 4;
                        }
                        default -> b.append(e);
                    }
                } else b.append(c);
            }
            i++;
            return b.toString();
        }

        void expect(char c) {
            if (s.charAt(i) != c) throw new IllegalStateException("expected " + c + " at " + i);
            i++;
        }
    }

    /**
     * Where to mark each error in the text: the key for a part that isn't known or is there twice, the unknown
     * operator's or sensor's name, else the value (its first line). A path not in the text (a part that's missing)
     * marks the nearest one above it that is.
     */
    public static java.util.List<int[]> marks(String text, java.util.List<Problem> problems) {
        java.util.List<int[]> out = new java.util.ArrayList<>();
        java.util.Map<String, Spot> spots = locate(text);
        if (spots.isEmpty()) return out;
        for (Problem q : problems) {
            if (!q.error() || q.path().isEmpty()) continue;
            java.util.List<String> parts = new java.util.ArrayList<>(java.util.List.of(q.path().split(" › ")));
            String msg = q.message();
            boolean onKey = msg.startsWith("unknown part") || msg.contains(" is here twice");
            Spot at = null;
            Matcher m = UNKNOWN_FN.matcher(msg);
            if (m.find()) {
                at = spots.get(q.path() + " › " + m.group(1));
                onKey = at != null;
            }
            while (at == null && !parts.isEmpty()) {
                at = spots.get(String.join(" › ", parts));
                if (at == null) {
                    parts.removeLast();
                    onKey = false;
                }
            }
            if (at == null) continue;
            int a = onKey && at.keyFrom() >= 0 ? at.keyFrom() : at.valueFrom(), b = onKey && at.keyFrom() >= 0 ? at.keyTo() : at.valueTo();
            int eol = text.indexOf('\n', a);
            if (eol >= 0 && eol < b) b = eol; // a block: its first line
            while (b > a + 1 && Character.isWhitespace(text.charAt(b - 1))) b--;
            out.add(new int[]{a, Math.max(a + 1, b)});
        }
        return out;
    }

    private static final Pattern UNKNOWN_FN = Pattern.compile("^unknown operator or sensor \"([^\"]+)\"");
}
