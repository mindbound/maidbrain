**Title:** Maids path through copper doors (and other hand-openable doors outside `#minecraft:wooden_doors`) but never open them

**For:** Touhou Little Maid, https://github.com/TartaricAcid/TouhouLittleMaid/issues

**Versions:** Touhou Little Maid 1.5.3 (NeoForge, 1.21.1), NeoForge 21.1.265. Source checked on branch `1.21` at 207647c.

### What happens
A maid whose path leads through a closed copper door walks up to it and stays there: the door never opens. The same with
any modded door that opens by hand but isn't tagged `#minecraft:wooden_doors` (for example Create Deco's metal doors or
FramedBlocks' framed door).

### Cause
The two halves of the door handling use different rules:
- `MaidNodeEvaluator` takes vanilla's path type: a closed `DoorBlock` is `DOOR_WOOD_CLOSED` when `type().canOpenByHand()`,
  so copper doors (whose `BlockSetType.COPPER` opens by hand) are planned through.
- `MaidInteractWithDoor` opens only `state.is(BlockTags.WOODEN_DOORS, s -> s.getBlock() instanceof DoorBlock)`. Copper
  doors aren't in `#minecraft:wooden_doors`, so they're never opened (nor closed).

Vanilla's own `InteractWithDoor` (villagers) checks `BlockTags.MOB_INTERACTABLE_DOORS`, which since 1.21 is
`#minecraft:wooden_doors` plus the eight copper doors.

### Suggested fix
In `MaidInteractWithDoor` (all three places, and the same in `closeDoorsThatIHaveOpenedOrPassedThrough`), use the
tag vanilla uses:

```java
state.is(BlockTags.MOB_INTERACTABLE_DOORS, s -> s.getBlock() instanceof DoorBlock)
```

or, to match the pathfinder exactly, `state.getBlock() instanceof DoorBlock door && door.type().canOpenByHand()`.

### Workaround
Adding a door to `#minecraft:wooden_doors` by data pack makes maids open it, but also lets zombies break it on Hard
(`DoorBlock.isWoodenDoor`), so it isn't a good fix for metal doors.

### Tested
On a dev server with TLM 1.5.3: a maid in a walled room, sent to a spot outside whose only way is a closed copper door
(the walk itself driven by an add-on, through TLM's own pathfinding and door behaviour), stood at the door for 15
seconds; it never opened. With the add-on also opening copper doors on her path (what the fix above would do in TLM's
own behaviour), she went through, and the door was closed behind her.
