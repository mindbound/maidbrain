package local.maidbrain.sim;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import local.maidbrain.routine.Calls;

import java.io.BufferedWriter;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Runs a job: a routine, the routines it calls, the numbers (stand-ins, or the record of an outcome log), and cases
 * (what she believes as a run begins, and optionally the world as it is; without one each try draws its own).
 * Writes every try's imagined lines to one file, each marked with its case and try.
 *
 * java -cp MOD_CLASSES:gson.jar:annotations.jar:out local.maidbrain.sim.Main JOB.json OUT.jsonl
 *
 * JOB: {"routine": path, "also": folder, "tries": 1, "numbers": {...}, "record": path,
 *       "cases": [{"name", "seed", "before": t, "beliefs": {...}, "world": {...}}]}
 * With "record", the numbers are learned from that outcome log; a case's "before" keeps to the lines written before
 * that game time, so that a run is never said from its own lines. "records": logs read whole before it (what she
 * had logged before this world).
 */
public final class Main {
    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("usage: Main JOB.json OUT.jsonl");
            System.exit(2);
        }
        JsonObject job = JsonParser.parseString(Files.readString(Path.of(args[0]))).getAsJsonObject();
        String routine = Files.readString(Path.of(job.get("routine").getAsString()));
        Map<String, Calls.Found> also = new LinkedHashMap<>();
        if (job.has("also") && !job.get("also").getAsString().isEmpty()) {
            try (DirectoryStream<Path> files = Files.newDirectoryStream(Path.of(job.get("also").getAsString()), "*.json")) {
                for (Path f : files) {
                    String text = Files.readString(f);
                    String name = JsonParser.parseString(text).getAsJsonObject().get("routine").getAsString();
                    also.put(Beliefs.key(name), new Calls.Found(name, text));
                }
            }
        }
        Calls.Routines routines = name -> also.get(Beliefs.key(name));
        StandIn numbers = new StandIn();
        if (job.has("numbers")) {
            JsonObject n = job.getAsJsonObject("numbers");
            numbers.ticksABlock = Beliefs.num(n, "ticks_a_block", numbers.ticksABlock).doubleValue();
            numbers.ticksABox = Beliefs.num(n, "ticks_a_box", numbers.ticksABox).intValue();
            numbers.lookAround = Beliefs.num(n, "look_around", numbers.lookAround).intValue();
            numbers.between = Beliefs.num(n, "between", numbers.between).intValue();
            numbers.workFirst = Beliefs.num(n, "work_first", numbers.workFirst).intValue();
            numbers.workNext = Beliefs.num(n, "work_next", numbers.workNext).intValue();
            if (n.has("gain")) for (Map.Entry<String, JsonElement> e : n.getAsJsonObject("gain").entrySet()) numbers.gain.put(e.getKey(), e.getValue().getAsDouble());
        }
        int tries = Beliefs.num(job, "tries", 1).intValue(), runs = 0, lines = 0;
        try (BufferedWriter out = Files.newBufferedWriter(Path.of(args[1]))) {
            for (JsonElement x : job.getAsJsonArray("cases")) {
                JsonObject c = x.getAsJsonObject();
                Beliefs believed = Beliefs.fromJson(c.getAsJsonObject("beliefs"));
                long seed = Beliefs.num(c, "seed", 1).longValue();
                Numbers n = numbers;
                if (job.has("record")) {
                    Record record = new Record();
                    if (job.has("records")) for (com.google.gson.JsonElement log : job.getAsJsonArray("records")) record.read(Path.of(log.getAsString()), Long.MAX_VALUE);
                    record.read(Path.of(job.get("record").getAsString()), Beliefs.num(c, "before", Long.MAX_VALUE).longValue());
                    record.none.gain.putAll(numbers.gain);
                    n = record;
                }
                for (int k = 0; k < tries; k++) {
                    Beliefs b = believed.copy();
                    java.util.Random draws = new java.util.Random(SimRun.mix((seed + k) * 31 + 7));
                    World w = c.has("world") ? World.fromJson(c.getAsJsonObject("world")) : job.has("record") ? World.drawn(b, n, draws) : World.asBelieved(b);
                    SimRun run = new SimRun(routine, routines, b, w, n, seed + k);
                    run.run();
                    for (JsonObject line : run.lines) {
                        if (c.has("name")) line.addProperty("case", c.get("name").getAsString());
                        if (tries > 1) line.addProperty("try", k);
                        out.write(line.toString());
                        out.newLine();
                        lines++;
                    }
                    runs++;
                }
            }
        }
        System.out.println(runs + " tries, " + lines + " lines -> " + args[1]);
    }
}
