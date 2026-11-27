**Title:** Export Setting writes no `model_id`, so an exported setting file applies to no maid

**For:** Touhou Little Maid, https://github.com/TartaricAcid/TouhouLittleMaid/issues

**Versions:** Touhou Little Maid 1.5.3 (NeoForge, 1.21.1), NeoForge 21.1.265. Source checked on branch `1.21` at 207647c.

### What happens
In the AI chat screen, ✎ → *Export Setting* saves a `.yml` whose `meta` has `author`, `language` and `version`, but no `model_id`:

```yaml
meta:
  author: <player>
  language: en_us
  version: 0
setting: "..."
```

`SettingReader` registers a setting file only under the ids in its `model_id` list, so this file, put into `config/touhou_little_maid/settings/`, applies to no maid. The maid's model id is lost, although `SettingEditScreen.getMetaData()` puts it into the `MetaData` it saves.

### Cause
`MetaData` has the getter `getModelId()` and the setter `setModel_id(List<String>)` (the comment says the setter's name is chosen for SnakeYAML). SnakeYAML pairs getters and setters by property name, so it sees two half properties: `modelId` (readable only) and `model_id` (writable only). When dumping, it writes only properties that are both readable and writable, so neither is written. Reading works, because `setModel_id` matches the `model_id` key.

### Suggested fix
Add the matching getter to `MetaData`:

```java
public List<String> getModel_id() {
    return modelId;
}
```

With it, `model_id` is a read-write property: `CharacterSetting.save` writes it and the file reads back with the same ids. (A `TypeDescription` with `substituteProperty("model_id", List.class, "getModelId", "setModel_id")` on both the dumper and the loader would also do.)

### Workaround
Add `model_id` to the exported file by hand:

```yaml
meta:
  model_id:
    - touhou_little_maid:hakurei_reimu
```

### Tested
With TLM 1.5.3's own classes (its shaded SnakeYAML): `new CharacterSetting(new MetaData(0, "author", List.of("touhou_little_maid:hakurei_reimu"), "en_us"), text).save(file)` writes no `model_id`, and `new CharacterSetting(file).getModelId()` returns an empty list; the same file with `model_id` added by hand returns the id. A copy of `MetaData` with the getter above, dumped with `CharacterSetting.save`'s `DumperOptions`, writes `model_id` and reads it back. A real export from the game (a maid with a model from a model pack) had no `model_id` either.
