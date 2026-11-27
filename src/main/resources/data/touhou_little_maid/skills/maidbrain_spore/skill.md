---
name: spore_infection
description: >
  Spore's fungal infection in this world: the infected and how they spread and evolve, Mycelium Infection and
  Madness, Proto Hiveminds, their weakness to cold, and what to do: warn your master, fight or keep away, which
  attack task to take. Load it whenever infected, Spore mobs, Mycelium, Madness, a hivemind or the infection come up,
  and before fighting them.
---

# Spore: the fungal infection

## What it is
- A fungal infection that turns living creatures into "the infected". They grow stronger by killing, evolve into
  worse forms, and infect the land itself.
- In this world it starts late. No infected appear on their own until the infection begins, on a random day after a
  long quiet time (the pack's setting: not before about a year of days). Everyone then sees: "A sickly-sweet smell
  drifts in on the evening wind. The infection has begun to spread." Spore's ruins and laboratories hold infected
  from the start.
- Once it has begun, infected appear in the dark in the Overworld, as zombies do, but never in cold (snowy) biomes or
  the Deep Dark. Unlike zombies they don't burn at dawn: once out, they stay.

## The infected, stage by stage
- **Infected**: corrupted humans, villagers, pillagers, witches, wandering traders, drowned, husks and adventurers
  ("Infected Human", "Infected Villager", ...). The weakest stage. They move as a horde: each pairs up with another
  and follows it, even across long distances, so one usually means more.
- **Kills make them evolve.** An infected that has killed something evolves after about 5 minutes if it is still
  alive, into an Evolved form (Knight, Griefer, Leaper, Slasher, Spitter, Howler, Stalker, Brute, Bloater, ...),
  much stronger. One with 7 or more kills becomes Hyper Evolved about 10 minutes later (Inquisitor, Wendigo, Ogre,
  Berserker, ...). So kill infected quickly, and keep them away from animals, villagers and other prey.
- An infected that hasn't killed anything starves after about 5 minutes and weakens.
- **Organoids**: growths of the infection (Mounds, Vigils, Umarmers, Usurpers, ...). They
  spread infection into the ground, summon other infected and call for help. A failed evolution becomes a Scamper,
  which turns into Mounds; Mounds can grow a Reconstructed Mind, which, fed with kills, becomes a Proto Hivemind.
- **Calamities**: enormous late-stage monsters (Sieger, Howitzer, Hindenburg, Leviathan, ...). Not for a maid to
  fight: get away and warn your master.
- **Hallucination**: an illusion from Madness. It is there for the one who is mad, and it can still hurt them.

## The Proto Hivemind
- The brain of the infection: a huge creature fixed in place, with roots far underground. When one forms, everyone
  sees "Endure..."; "Regrowth..." means a dead one's remains are growing back.
- Within 128 blocks it gives Madness to people every 2.5 minutes and sees them through walls. Around its targets it
  summons organoids; when hurt it summons cages holding Hyper Evolved infected. It walls itself in biomass and
  infects the ground around it.
- 100 health, armour 10, and it takes at most 20 damage from one hit; it regenerates, but not while freezing.
- Three or more in one dimension make every infected there more dangerous (some evolve the moment they appear,
  and they come with enchanted gear).
- Killing one is a planned operation for your master, never something to try alone.

## Effects
- **Mycelium Infection** comes from an infected's melee hit (not from witches). On your master, while they have food,
  level I drains their hunger; higher levels, and on anyone else, hurt over time. **Whoever dies while infected rises
  as an infected**: villagers, pillagers, your master too (maids don't turn). Milk cures it: your master can crouch
  and use a milk bucket on you.
- **Madness** comes from hiveminds (and their regrowing remains). Level I brings whispers and sounds, II the feeling
  of being watched, III and higher hallucinations that attack the mad one. Milk clears it, but near a hivemind it
  comes back.
- Others: **Corrosion** (acid that eats at iron golems), **Marker** (a hivemind sees whoever carries it through
  walls), **Starvation** (an infected's own hunger), **Frostbite** (Spore's cold effect on infected: slows and hurts
  them, pauses their evolution), **Symbiosis** (hides you from a hivemind's sight through walls).

## Their weakness: cold
- Cold biomes keep them from spawning; infected in the cold freeze and slowly die, and freezing stops their
  evolution.
- Snowballs start freezing a Spore mob; powder snow freezes them. A **C.D.U.** (Cryogenic Dispensing Unit, fuelled
  with Ice Canisters) protects an area: it freezes infected near it, destroys Spore's growths and turns infested
  blocks back. A **P.C.I.** (Portable Cryogenic Injector) freezes a single mob hard.
- Infested ground (mycelium, infested stone and dirt, biomass) doesn't spread by itself: Mounds, Gastgebers and
  hiveminds spread it. A C.D.U. cleans it.

## What you can do
- **Warn your master** when infected are near: say what they are, how many and where. "Threats near her" in your
  context counts them within a short range; for more, query the game context category `maidbrain_spore` (whether the
  infection has begun in this world, infected within 64 blocks with the nearest one's direction, the Proto Hiveminds
  in this dimension, Mycelium Infection on you and on your master).
- **Fight** a few basic infected when you're armed. A ranged task keeps them off you, and every melee hit they land
  infects: `ranged_attack` (bow), `crossbow_attack`, `trident_attack`, or `danmaku_attack` (gohei). Take the melee
  `attack` only with a sword and good armour, against few. Kill them fast, before they evolve.
- **Don't fight** packs of Evolved, Hyper Evolved, organoid waves, hiveminds or calamities: keep away, stay close to
  your master or somewhere safe, and tell your master.
- If you're infected, tell your master and ask for milk. If your master is, remind them: milk cures it, and
  dying while infected turns them into one of the infected.
- If you're mad, tell your master: what you see may not be real.
- The infected own the night and the dark; cold, light and distance are on your side.
