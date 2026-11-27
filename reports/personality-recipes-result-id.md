**Title:** Three recipes fail to load on 1.21.1: `"result"` uses `"item"` instead of `"id"` (Ice Blade, Potato Carnival, Red Balloon can't be crafted)

**For:** Touhou Little Maid Personality (`touhou_little_maid_personality`), by Hoyi. (The jar names no issue tracker.)

**Versions:** Touhou Little Maid Personality 1.6.0 (NeoForge, 1.21.1), Touhou Little Maid 1.5.3, NeoForge 21.1.265.

### What happens
Every start logs three recipe errors, and the three items have no recipe in game (JEI shows none, the crafting grid gives nothing):

```
[main/ERROR] [minecraft/RecipeManager]: Parsing error loading recipe touhou_little_maid_personality:potato_carnival
com.google.gson.JsonParseException: No key id in MapLike[{"item":"touhou_little_maid_personality:potato_carnival"}]
[main/ERROR] [minecraft/RecipeManager]: Parsing error loading recipe touhou_little_maid_personality:ice_blade
com.google.gson.JsonParseException: No key id in MapLike[{"item":"touhou_little_maid_personality:ice_blade"}]
```

and the same for `touhou_little_maid_personality:red_balloon`.

### Cause
`data/touhou_little_maid_personality/recipe/ice_blade.json`, `potato_carnival.json` and `red_balloon.json` write their result the 1.20 way:

```json
"result": { "item": "touhou_little_maid_personality:ice_blade" }
```

Since 1.20.5 a crafting result is an item stack, read with the key `id` (and an optional `count`). The mod's other 36 recipes already use `id` and load fine.

### Suggested fix
In the three files:

```json
"result": { "id": "touhou_little_maid_personality:ice_blade", "count": 1 }
```

(likewise for `potato_carnival` and `red_balloon`). Nothing else in them needs to change.

### Workaround
A data pack with the three corrected files under `data/touhou_little_maid_personality/recipe/`, loaded above the mod (in our pack: `kubejs/data/`).

### Tested
On a NeoForge 21.1.265 dedicated server with Personality 1.6.0 and TLM 1.5.3: with the corrected copies in a data pack loaded after the mod, the three errors are gone and the server loads three more recipes (1,587 instead of 1,584).
