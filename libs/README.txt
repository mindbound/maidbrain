Compile-only copy of Touhou Little Maid (never bundled into maidbrain.jar). Copy it from the instance's mods folder
before building:

(0.21.0, 2026-11-25, built on the PC in a scratch copy, claude-tmp\claude\maidbrain-build, with the pack's jars of that
day: Personality 1.6.7, Ecliptic Seasons 0.15.6 and packfixes 1.35.0 in place of the versions named below; it compiles
and the full self-test passes with them.)

  touhoulittlemaid-1.5.3-neoforge+mc1.21.1.jar

The dev runs need the same jar in run-selftest/mods/ and run-client/mods/ (TLM needs nothing else).

  tlm-self-talk-1.4.2-neoforge-1.21.1.jar  (Maid Self-Talk; compile-only for the optional self-talk lines in the
  conversation, read through its AutonomousChatHistoryHost. Also in run-selftest/mods/ and run-client/mods/, so the
  tests run with the real mod.)

  touhou_little_maid_personality-neoforge1.21.1-1.6.6.jar  (Touhou Little Maid Personality; compile-only for the
  Personality context and the promptInject notice, and for WeatherSelfTest's Calm check. Also in run-selftest/mods/.
  Replaces 1.6.0, 0.17.1; 1.6.5 replaced by 1.6.6 on 2026-11-24.)

  create_atmospherics-2.1.0.jar  (Create: Atmospherics; 0.17.1: compile-only for her sense of the
  weather, senses/Weather.Atmospherics, loaded only with the mod installed. Also in run-selftest/mods/. Replaced
  create_atmospherics-2.0.0-oceans-e638ce3.jar on 2026-11-24: the classes and members Maid Brain uses are unchanged.)

  EclipticSeasons-1.21.1-neoforge-0.15.5.1.jar, legendarysurvivaloverhaul-1.21.1-2.4.7.2.jar  (compile-only for the
  pack context: the season and weather, and survival. Also in run-selftest/mods/, with spore_1.21.1_2.2.0j_neo.jar,
  which needs no compile copy: Maid Brain reads Spore by registry ids only.)

  packfixes-1.33.0-neoforge-1.21.1.jar  (optional in run-selftest/mods/: the Spore context reads its infection gate by
  reflection, no compile copy; the self-test checks both cases, with and without it. 1.33.0's personality_calm_seek is
  checked with Maid Brain's errands in WeatherSelfTest.)

  create-1.21.1-6.0.10.jar, with flywheel-neoforge-1.21.1-1.0.6.jar and ponder-neoforge-1.0.82+mc1.21.1.jar (taken out of
  Create's META-INF/jarjar/), sable-neoforge-1.21.1-2.0.6.jar and sable-companion-common-1.21.1-1.6.0.jar (out of
  Sable's META-INF/jarjar/): compile-only, for the Hand Crank (Create's crank, Sable's ships). create-1.21.1-6.0.10.jar
  also in run-selftest/mods/ for the crank checks.

  create-lights-and-controls-1.21.1-2.2.1.jar, create_stats-1.16.0.jar  (0.15.0: compile-only for the keycard doors
  and the powered doors (doors/KeycardsImpl, PoweredDoorsImpl, loaded only with those mods installed). Also in
  run-selftest/mods/ for the door checks; both need only Create there.)

  sable-neoforge-1.21.1-2.0.6.jar, create_atmospherics-2.1.0.jar (2.0.0 until 2026-11-24), lithium-neoforge-0.15.4+mc1.21.1.jar
  (0.16.0, her own pathfinder: no compile copies needed (Sable's ships and Atmospherics' currents are read by reflection),
  but all three in run-selftest/mods/: the checks then run with Sable's and Lithium's pathfinding mixins and cross
  Atmospherics' own river data. All three load on the dedicated test server; the checks adapt without them.)

  xaerominimap-neoforge-1.21.1-26.6.0.jar  (Xaero's Minimap; 0.21.6: compile-only for her places as waypoints in a
  "Maid Brain" set, client.XaeroPlaces, loaded only with the mod installed. Also in run-client/mods/, so the client
  test checks the set.)
