package local.maidbrain.server;

import com.github.tartaricacid.touhoulittlemaid.ai.manager.response.ResponseChat;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.LLMMessage;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.maidmod.selftalk.AutonomousChatHistory;
import com.maidmod.selftalk.AutonomousChatHistoryHost;
import com.maidmod.selftalk.AutonomousChatRecord;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.Nullable;

/** Reads Maid Self-Talk 1.4.2's archive. Loaded only when Self-Talk is installed ({@link SelfTalkLines}). */
final class SelfTalkBridge {
    private SelfTalkBridge() {}

    @Nullable
    static SelfTalkLines.View view(EntityMaid maid) {
        AutonomousChatHistory archive = AutonomousChatHistoryHost.of(maid);
        if (archive == null) return null;
        return new SelfTalkLines.View() {
            @Override
            public @Nullable Long seqOf(LLMMessage message) {
                return archive.seqOf(message);
            }

            @Override
            public List<SelfTalkLines.Record> records() {
                List<SelfTalkLines.Record> out = new ArrayList<>();
                for (AutonomousChatRecord r : archive.visibleArchive()) {
                    String text = text(r);
                    if (StringUtils.isBlank(text)) continue;
                    out.add(new SelfTalkLines.Record(r.seq(), r.gameTime(), r.source().key(),
                            r.speakerName() == null ? "" : r.speakerName().trim(), text));
                }
                return out;
            }

            @Override
            public long signature() {
                List<AutonomousChatRecord> v = archive.visibleArchive();
                return v.isEmpty() ? 0 : v.size() * 1_000_003L + v.getLast().seq() * 31 + archive.hiddenBelowSeq();
            }
        };
    }

    /** As Self-Talk's AutonomousChatHistoryView.displayText: the chat text, else the chat part of the message. */
    static String text(AutonomousChatRecord r) {
        String raw = r.chatText();
        if (StringUtils.isBlank(raw)) {
            raw = r.message();
            if (StringUtils.isBlank(raw)) return "";
            raw = new ResponseChat(raw).getChatText();
        }
        return raw == null ? "" : raw.trim();
    }
}
