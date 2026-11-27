package local.maidbrain.server;

import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.LLMMessage;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import java.util.List;
import local.maidbrain.MaidBrain;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

/**
 * Lines from Maid Self-Talk's own archive (self-talk, welcome greetings, maid-to-maid chat), when Self-Talk is
 * installed. Self-Talk keeps them out of TLM's history but numbers them in the same running order as TLM's messages
 * ({@code seqOf}), which is how its own history screen merges the two; so does Maid Brain. The classes that touch
 * Self-Talk's types live in {@link SelfTalkBridge}, loaded only when the mod is there.
 */
public final class SelfTalkLines {
    public static final String MOD_ID = "maid_self_talk";
    private static Boolean loaded;

    /** One archive line: its place in the running order, game time, source key, speaker's name, chat text. */
    public record Record(long seq, long gameTime, String source, String speaker, String text) {}

    /** The archive of one maid and the running-order numbers of her TLM messages. */
    public interface View {
        @Nullable Long seqOf(LLMMessage message);
        List<Record> records();
        /** Changes whenever a record is added or hidden. */
        long signature();
    }

    private SelfTalkLines() {}

    public static boolean installed() {
        if (loaded == null) loaded = ModList.get() != null && ModList.get().isLoaded(MOD_ID);
        return loaded;
    }

    @Nullable
    public static View of(EntityMaid maid) {
        if (!installed()) return null;
        try {
            View v = SelfTalkBridge.view(maid);
            return v == null ? null : new Guarded(v);
        } catch (LinkageError e) {
            broken(e);
            return null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** A Self-Talk version without the API this was written against (1.4.2): no self-talk lines from then on. */
    private static void broken(LinkageError e) {
        loaded = false;
        MaidBrain.LOG.warn("Maid Brain: this version of Maid Self-Talk doesn't have the archive API Maid Brain reads (written for 1.4.2); "
                + "its lines won't show in the chat screen", e);
    }

    /** Calls into Self-Talk that fail show as no lines rather than breaking the history push. */
    private record Guarded(View v) implements View {
        @Override
        public @Nullable Long seqOf(LLMMessage message) {
            try {
                return v.seqOf(message);
            } catch (LinkageError e) {
                broken(e);
            } catch (RuntimeException ignored) {
            }
            return null;
        }

        @Override
        public List<Record> records() {
            try {
                return v.records();
            } catch (LinkageError e) {
                broken(e);
            } catch (RuntimeException ignored) {
            }
            return List.of();
        }

        @Override
        public long signature() {
            try {
                return v.signature();
            } catch (LinkageError e) {
                broken(e);
            } catch (RuntimeException ignored) {
            }
            return 0;
        }
    }
}
