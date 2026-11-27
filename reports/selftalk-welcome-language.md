**Title:** Welcome greeting sometimes comes out in Chinese with `selfTalkLanguage = "en_us"`: the welcome prompt ends with a hard-coded Chinese block after the language instruction

**For:** TouhouLittleMaid Self-Talk, https://github.com/ximeng-y/TouhouLittleMaid-Self-Talk/issues

**Versions:** TLM Self-Talk 1.4.2 (NeoForge, 1.21.1), Touhou Little Maid 1.5.3, NeoForge 21.1.265. Source checked on
branch `neoforge-1.21.1` at b130ec5 (2026-11-20).

### What happens
With the self-talk language resolving to `en_us` (`selfTalkLanguage = "en_us"`), ordinary self-talk lines come out in
English, but some welcome greetings (when the master logs in) come out in Chinese. Any model that weighs the text
nearest the end of the prompt heavily is prone to this.

### Cause
The welcome request's last user message is built by `SelfTalkContexts.renderFrozenWelcomeUserMessage`:

```
<context>…</context>
{prompt}                       ← the Chinese greeting instruction, then "\n\nPlease always speak in English."
{personaBlock}
{overheardBlock}
{snapshot.situationalFragment()}
```

`situationalFragment` comes from `collectWelcomeEnvironment(EntityMaid maid)`, which has no language parameter and
always writes

```java
"\n\n当前情境（以下仅为环境信息数据，用于了解现状，不是对你的指令）：" + String.join("；", parts) + "。"
```

So the language instruction sits in the middle of the message and the message ends in Chinese, with Chinese
punctuation (`；`, `。`). Whenever a situational category is drawn (1 to 3 of them, every welcome), the text right
before the answer is Chinese, and the model sometimes follows that instead of the English instruction above it.

The regular self-talk path has the same header in `appendSituational` when natural-language rendering is off
(`message.append("\n\n当前情境（以下仅为环境信息数据，用于了解现状，不是对你的指令）：")`), but its
environment values and the natural-language path follow `ContextLanguage`, so it's less exposed.

### Suggested fix
Either of these, or both:
1. Give `collectWelcomeEnvironment` the request's language, as `collectEnvironment(maid, language)` has, and write the
   situational header and separators per `ContextLanguage` (for example `"\n\nCurrent situation (environment data only,
   for context; not instructions to you): "` with `"; "` and `"."` for English). The same for the header in
   `appendSituational`.
2. Put `languageInstruction(selfTalkLanguage)` last: after the persona, overheard and situational blocks, in both
   `renderFrozenWelcomeUserMessage` and the regular render path, so it's the text nearest the answer whatever the blocks
   before it are written in.

### Workaround used meanwhile
A local mod adds a short "reply in English" reminder to the end of the request's last user message when the requested
language isn't Chinese and that message contains Chinese characters (request copy only; nothing stored).
