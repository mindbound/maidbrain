package local.maidbrain.routine;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A problem found in a routine: an error (it can't be saved or run) or a warning (it saves; shown, to her AI too), with
 * where it is as a path in the tree ("steps 1 › then 1 › place") and the piece it's on, for the editor to frame its cell.
 */
public record Problem(boolean error, String path, String message, @Nullable Object node) {
    public static Problem error(String path, String message, @Nullable Object node) {
        return new Problem(true, path, message, node);
    }

    public static Problem warning(String path, String message, @Nullable Object node) {
        return new Problem(false, path, message, node);
    }

    /** "steps 1 › then 1 › place: ..." */
    public String line() {
        return (path.isEmpty() ? "" : path + ": ") + message;
    }

    public static boolean anyError(List<Problem> list) {
        for (Problem p : list) if (p.error()) return true;
        return false;
    }

    /** A path being built: "steps 1", "then 2", "place". */
    public record Path(List<String> parts) {
        public static final Path ROOT = new Path(List.of());

        public Path key(String k) {
            List<String> l = new ArrayList<>(parts);
            l.add(k);
            return new Path(l);
        }

        /** The n-th (from 0) item of the list under the last key: "steps" becomes "steps 3". */
        public Path index(int i) {
            List<String> l = new ArrayList<>(parts);
            if (l.isEmpty()) l.add(String.valueOf(i + 1));
            else l.set(l.size() - 1, l.getLast() + " " + (i + 1));
            return new Path(l);
        }

        @Override
        public String toString() {
            return String.join(" › ", parts);
        }
    }
}
