package local.maidbrain.report;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import local.maidbrain.MaidBrain;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Report, notice and context texts: translatable, with Maid Brain's English text as the fallback. On a single-player world the server shares
 * the client's language and the key resolves as usual; a dedicated server has no mod language files, and there the
 * fallback keeps a report readable (the words the LLM is given, the text in the saved store).
 */
public final class ReportText {
    private static Map<String, String> english;

    private ReportText() {}

    public static MutableComponent tr(String key, Object... args) {
        return Component.translatableWithFallback(key, english().get(key), args);
    }

    private static synchronized Map<String, String> english() {
        if (english == null) {
            Map<String, String> map = new HashMap<>();
            try (InputStream in = ReportText.class.getResourceAsStream("/assets/maidbrain/lang/en_us.json")) {
                if (in != null) {
                    JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                    for (var e : json.entrySet()) if (e.getKey().startsWith("maidbrain.report.") || e.getKey().startsWith("maidbrain.alert.")
                                || e.getKey().startsWith("maidbrain.context.")) map.put(e.getKey(), e.getValue().getAsString());
                }
            } catch (Exception e) {
                MaidBrain.LOG.warn("Maid Brain: couldn't read its English report texts", e);
            }
            english = map;
        }
        return english;
    }
}
