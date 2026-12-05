package local.maidbrain.routine;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 0.26.6: what a routine names, as written: its places, its items and item classes, its tasks. For a run's begin line
 * (the belief state of Planner's simulator, section 5 of its build design), read from the routine with its calls filled
 * in. Pure, so the simulator can use it as it uses {@link Interp}.
 */
public final class Mentions {
    private Mentions() {}

    /** In the order first met; each name as written (trimmed). */
    public record Named(Set<String> places, Set<String> items, Set<String> tasks) {}

    public static Named of(Program p) {
        Set<String> places = new LinkedHashSet<>(), items = new LinkedHashSet<>(), tasks = new LinkedHashSet<>();
        for (Program.Step s : p.allSteps()) {
            Spec.StepSpec spec = s.spec();
            for (Map.Entry<String, Program.Value> en : s.params.entrySet()) {
                Spec.Param par = spec == null ? null : spec.param(en.getKey());
                Program.Value v = en.getValue();
                if (par != null && v instanceof Program.Const c && c.value instanceof String t && !t.isBlank()) {
                    if (par.type() == Spec.Type.PLACE) places.add(t.trim());
                    else if (par.type() == Spec.Type.TASK) tasks.add(t.trim());
                    else if (par.type() == Spec.Type.ITEM) items.add(t.trim());
                }
                List<Program.Value> all = new ArrayList<>();
                Program.values(v, all);
                for (Program.Value x : all) {
                    if (x instanceof Program.ItemValue iv && iv.arg == null && !iv.isSpecial() && !iv.item.isBlank()) items.add(iv.item.trim());
                    if (!(x instanceof Program.Sensor sn)) continue;
                    Spec.Fn fn = Spec.SENSORS.get(sn.name);
                    if (fn == null) continue;
                    for (int i = 0; i < sn.args.size(); i++) {
                        Program.Value a = sn.args.get(i);
                        String t = a instanceof Program.Const c && c.value instanceof String s2 ? s2.trim()
                                : a instanceof Program.ItemValue iv && iv.arg == null && !iv.isSpecial() ? iv.item.trim() : "";
                        if (t.isEmpty()) continue;
                        if (fn.arg(i) == Spec.Type.PLACE) places.add(t);
                        else if (fn.arg(i) == Spec.Type.ITEM) items.add(t);
                    }
                }
            }
        }
        return new Named(places, items, tasks);
    }
}
