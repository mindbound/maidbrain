import local.maidbrain.routine.Calls;
import local.maidbrain.routine.Program;
import local.maidbrain.routine.ProgramJson;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Works a run's steps_hash out again from the `expanded` of its `def` line, with the mod's own classes: once as the
 * mod does, once with each filled call's called_routine_hash (0.26.4) left out. Planner's check of 2026-12-04: left
 * out, the hash is the same in 0.26.3, in 0.26.4, and after a called routine was saved with only its notes changed.
 * 0.26.5 leaves the field out itself, so built against it both give the mended hash; that is how a line a 0.26.4
 * game wrote for a routine with calls is given the hash later versions would have written.
 *
 * javac -cp BUILD/classes/java/main:gson.jar:annotations.jar StepsHashAgain.java
 * java  -cp BUILD/classes/java/main:gson.jar:annotations.jar:. StepsHashAgain RUN/outcomes-Skadi.jsonl [...]
 */
public class StepsHashAgain {
    static void leaveOut(List<Program.Step> steps) {
        for (Program.Step s : steps) {
            s.calledRoutineHash = null;
            for (List<Program.Step> b : s.blocks.values()) leaveOut(b);
        }
    }

    public static void main(String[] files) throws Exception {
        for (String file : files) {
            for (String line : Files.readAllLines(Path.of(file))) {
                if (!line.contains("\"kind\":\"def\"") || !line.contains("\"expanded\"")) continue;
                JsonObject o = JsonParser.parseString(line).getAsJsonObject();
                Program p = ProgramJson.read(o.get("expanded").getAsString()).program();
                String with = Calls.hash8(ProgramJson.stepsOnly(p));
                leaveOut(p.steps);
                String without = Calls.hash8(ProgramJson.stepsOnly(p));
                System.out.println(Path.of(file).getParent().getFileName() + ": the line says " + o.get("steps_hash").getAsString()
                        + "; worked out again " + with + "; with the called routines' own hashes left out " + without);
            }
        }
    }
}
