**Title:** The `[[TPLP_AUTO_BEGIN]]` block shows in the maid's setting editor (and in exports) when the editor is a subclass of TLM's

**For:** Touhou Little Maid Personality (`touhou_little_maid_personality`), by Hoyi. (The jar names no issue tracker.)

**Versions:** Touhou Little Maid Personality 1.6.0, Touhou Little Maid 1.5.3, Maid Self-Talk 1.4.2 (all NeoForge, 1.21.1), NeoForge 21.1.265; `promptInject = true`.

### What happens
With Maid Self-Talk installed, the maid's Custom Setting editor (AI chat screen → ✎) shows Personality's whole `[[TPLP_AUTO_BEGIN]] … [[TPLP_AUTO_END]]` block above the player's own text, and *Export Setting* writes the block into the exported `.yml`. Without Self-Talk the block is hidden as intended.

### Cause
`AIChatSettingScreenHider.onSettingScreenInit` strips the block only when

```java
"com.github.tartaricacid.touhoulittlemaid.client.gui.entity.maid.ai.SettingEditScreen".equals(screen.getClass().getName())
```

Maid Self-Talk 1.4.2 makes ✎ open its own editor, `com.maidmod.selftalk.client.MaidPersonaEditScreen extends SettingEditScreen` (redirected in its `AIChatScreenMixin`). Its class name differs, so the box is never stripped. TLM's export reads the box's text, so the block goes into the file too.

### Suggested fix
Match TLM's editor and any subclass of it, for example:

```java
if (screen instanceof SettingEditScreen) { ... }
```

(TLM is a required dependency), or walk `getClass().getSuperclass()` comparing names if the class shouldn't be linked. Stripping every `MultiLineEditBox` on such a screen stays harmless for Self-Talk's own structured-persona fields: text without the markers comes back unchanged from `stripAuto`.

### Workaround
None needed for chats: the player types below `[[TPLP_AUTO_END]]`, and Personality keeps that text when it rewrites the block. For an export, delete the block from the file by hand.

### Tested
Read from the jars (Personality 1.6.0's `AIChatSettingScreenHider` and `AIChatPromptManager.stripAuto`, decompiled; Maid Self-Talk 1.4.2's `AIChatScreenMixin` and `MaidPersonaEditScreen`). An export from the game with both mods installed contained exactly the block (the maid's inner state at the time of export) and nothing else.
