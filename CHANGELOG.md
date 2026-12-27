# Changelog

## Unreleased

No changes yet.

## 1.5.0

- Add Fabric builds alongside Forge for Minecraft 1.16.5, 1.19.2, 1.20.1 and 26.3. Fabric requires Fabric Loader 0.20.1 or later and Fabric API.
- Store up to 5,000 souls in a portable Soul Flask. Stack flasks above and below a Soul Pylon to fund summons and collect surplus energy.
- Unlock the Soul Wyrm through an Inactive Soul Scroll and the End void. Toggle spirit flight with Ctrl, fly 30% faster and cross up to 12 blocks of terrain at a time.
- Keep capture rights with the player who marked the creature, regardless of the cause of death. Soul Energy Bow hits apply a mark for five souls per shot.
- Bring loaded followers through same-dimension teleports. Give personal companions tameable-style experience credit and remember group orders for standard summons.
- Add a chain visibility setting, projection height controls and 3D guide layouts. Improve altar scrolling, search help, Forgotten Soul shading and pickaxe mining.

See the [1.5.0 release notes](docs/releases/1.5.0.md) for installation and upgrade details.

## 1.5.0-prerelease

- Add the 5,000-soul Soul Flask, two-way cage transfers and storage that survives breaking the block. Place a flask above a pylon for summons, below it for excess energy, or in both positions.
- Find the Soul Wyrm through an Inactive Soul Scroll thrown into the End void. Toggle spirit flight with Ctrl, fly 30% faster and pass through up to 12 blocks of terrain. Running out of range inside a wall preserves flight at the last safe position.
- Separate active marks from kill credit. Improve marking on interactive and multipart targets. Soul Energy Bow hits apply a mark and each shot costs five souls.
- Give personal companions tameable-style experience credit, remember group orders for standard summons and bring loaded followers along on same-dimension teleports. Wait and Guard stay in place.
- Add a pylon chain checkbox, volumetric links, projector height controls and faster pickaxe mining. Improve altar scrolling, Forgotten Soul shading, raven placement, localized search help and Patchouli diagrams.
- Update the core network protocol from 23 to 26. Use matching client and server builds.

See the [prerelease notes](docs/releases/1.5.0-prerelease.md) for all four Forge targets.

## 1.4.0 — 2026-12-14

Stable public release for core and separate Compat on Minecraft 1.16.5/1.19.2/1.20.1/26.3.

- Add Soul Wyrm on all four ports: a 20-HP Forgotten Soul with owner-only mounting, ground/swim travel, held-Ctrl phasing (eight-block budget), and loaded-terrain air-pocket vision. Return to the last validated open rider position when phasing ends.
- On 1.16.5 only, migrate experimental `void_worm` entity references, scroll/collection payloads, and favorites to `soul_wyrm`, retaining custom names.
- Extend allied-soul protection to direct/sweeping player hits, friendly/piercing arrows, and multipart targets; preserve owned standard mobs/Wither through vanilla Peaceful despawn checks.
- Improve Wyrm, preview/projector and cuboid rendering, 26.3 culling, and newer-port client cache references. On 26.3, keep detached previews in their resting coil and align live head/trail interpolation. Preserve mount interaction while holding a soul medium and detach riders before logout saves.
- Include 29 guide entries in each of English/Russian on every port, with the final two-page Wyrm spirit-form entry, alongside the prerelease's pooled cages, Soul Conduit, per-entry distances, equipment-aware identity, shrines, and intentional debug items.
- Use protocol 23 on all ports, replacing prerelease 21; client/server core builds must match.

Final publication checks passed: eight `build -x test` runs, 16 runtime/sources archives, and four isolated core/Compat pair client startups with normal exit 0, without external creature mods or worlds. All eight launched runtime JARs match the release files, including the final 26.3 preview/head and Wyrm-text updates. No gameplay, multiplayer, automated tests, GameTests, UI automation, dedicated-server, or minimum-Forge checks are claimed. See [release notes](docs/releases/1.4.0.md).

## 1.4.0-prerelease — 2026-12-05

Prerelease for Minecraft 1.16.5, 1.19.2, 1.20.1 and 26.3, alongside the separate Compat addon.

- Pool energy/capacity across carried offhand/hotbar cages for summons and soul-powered equipment, with ordered payment/refund receipts. Show the reserve in collection/wheel UI; make the energy command replace the combined total. Device cage slots stay independent.
- Add Soul Conduit smithing to give an item soul-medium interactions, collection/wheel access, and one base companion slot, preserving its copied tags/capabilities and ordinary interaction priority. Held scythes retain their tier rules.
- Save per-entry follow-teleport/aggression distances with Auto or explicit 8-128-block settings. Default idle teleport distance is 16; automatic aggression is at least 64 or the adapter's larger range.
- Distinguish captured forms by supported equipment fingerprints as well as native/adapter appearance. Persist the original capture identity through Seal updates and ignore known native cargo/trade inventories in the fallback equipment scan.
- Extend friendly-target prevention across native attack predicates, brain memories, and Piglin/Piglin Brute paths; add companion-aware Dragon breath damage that excludes allies and damages undead enemies.
- Add rare abandoned shrines on suitable newly generated plains/forest ground, plus guide entries and English/Russian revisions for cages, controls, devices, conduits, and seals.
- Improve detached previews and tolerate renderers without an entity texture.
- Add intentional production debug items: a Debug Soul Scythe with 300 displayed base damage and unlimited summon slots, an unlimited cage, and a scroll that batches eligible registered mob forms into the collection. Keep the optional developer QA command distinct; no normal survival recipes are provided. Normalize creative-tab item order to the 1.16.5 order across all ports.
- Use protocol 21 for the reserve and distance data on all four ports. Use matching core builds on the client and server.

All eight fresh core/addon builds and eight runtime plus eight sources archive audits passed. Four isolated packaged core/Compat pair clients completed startup and normal exit 0 on their Forge build targets. The 1.19.2/1.20.1 profiles included Cataclysm, Meet Your Fight, and Mutant Monsters; 1.20.1 also included Mutant More. No new gameplay, multiplayer, minimum-Forge, dedicated-server, automated-test, GameTest, or UI-automation verification ran. See the [prerelease notes](docs/releases/1.4.0-prerelease.md) for exact profiles and limits.

## 1.3.0.1 — 2026-11-26

Core and Compat maintenance release for Minecraft 1.16.5/1.19.2/1.20.1/26.3, with artifact versions `1.3.0.1+<minecraft>`.

- Raise the declared Forge minimum for 1.16.5 from 36.0.42 to 36.2.26 in both projects; retain the 36.2.42 build target. Other platforms retain their existing build targets and runtime minima.
- Use a no-argument core mod entrypoint on 1.20.1, obtaining the mod event bus through the existing loading context instead of requiring constructor injection, for compatibility with the declared older Forge floor.
- Pair with Compat 1.3.0.1, which accepts matching-Minecraft core 1.3.0.1, 1.3.0, or 1.3.0-prerelease. Retain protocol 17 and the existing gameplay/API behavior.

All eight fresh versioned builds and 16 runtime/sources archive audits passed. A new 26-run installed-client matrix verified exact 1.3.0.1 release bytes across 13 Minecraft/Forge combinations, with normal exit 0; a separate isolated OccultCraft copy on Forge 47.2.5 also passed startup with both final JARs. No worlds, gameplay, multiplayer, dedicated-server checks, automated tests, GameTests, or UI automation were run. The earlier 1.3.0-versioned matrix remains separate historical evidence. See [release notes](docs/releases/1.3.0.1.md).

## 1.3.0 — 2026-11-25

Stable core and separate Compat addon release for Minecraft 1.16.5/1.19.2/1.20.1/26.3. Build targets remain Forge 36.2.42/43.5.0/47.4.28/66.1.0 and game Java 8/17/17/25; declared Forge minima are listed separately in the release notes.

- Add Soul Seal after the prerelease: use it on your active personal companion to update its collection snapshot through the registered adapter, including supported equipment/state and current maximum health. Preserve the collection name and active identity; recalculate summon cost. Consume one seal only when the saved snapshot changes, except in Creative.
- Remove temporary effects, live position/identity, and Soul Catcher ownership from restored snapshots; set captured equipment drop chances to zero. Merge legacy experimental `SealedEquipment` data into the unified snapshot on load; include `SaddleItem` in equipment previews.
- Bring the 1.3 prerelease features into the stable release: saved Soul Pylon guardians and Raven stockpiles, dark/quartz Soul Projectors, shareable altar scrolls, Soul-Fueled Furnace, Soul Energy Bow, Soulbound Hoe, and reusable Soul Sacrifice Totem.
- Retain alternate Long-tailed Tit/Miku collection forms, refreshed Forgotten Soul models, owner-synchronized color/opacity, and stationary Wait for recognized flying souls.
- Correct empty Pylon/Projector slot encoding on 26.3, fit the furnace's displayed cage, reject appearance updates from an obsolete connection, and allow Raven pylon deliveries below Y=0 within native build-height bounds on 1.19.2/1.20.1/26.3.
- Fix 26.3 startup with default mipmap settings by doubling ten 8-pixel device-block sprites to 16 pixels with nearest-neighbor sampling, preserving their pixel art and UV layout.
- Expand the optional English/Russian guide from the last stable release to 25 entries across six categories per language. The 26.3 JAR includes text resources without claiming working Forge Patchouli or guide crafting there.
- Use network protocol 17 (1.2.3 used 13). Install the matching core release for the same Minecraft version on both sides.
- Separate Forge build targets from lowered runtime minima and retain standalone core/Compat isolation. No universal creature-mod compatibility or cross-Minecraft world migration is promised.

All eight fresh core/addon builds and 16 runtime/sources archive audits passed. All eight installed-production-client profiles completed startup and normal closure with exit 0 using JARs whose hashes match the final release assets, including both corrected 26.3 profiles at default mipmap settings. No new dedicated-server, automated-test, GameTest, UI-automation, gameplay, or multiplayer verification ran. See [release notes](docs/releases/1.3.0.md) for exact profiles and limits.

## 1.3.0-prerelease — 2026-11-21

Core-only prerelease for Minecraft 1.16.5/1.19.2/1.20.1/26.3, Forge 36.2.42/43.5.0/47.4.28/66.1.0, and game Java 8/17/17/25. Compat is not part of this release.

- Add Soul Pylons with saved, block-bound guardians fueled by an inserted cage and scroll. Support ordinary Guard-compatible mobs and Raven collectors; use separate world reservations rather than personal companion slots. New summons require the owner online, and pylons do not force-load chunks.
- Give pylon Ravens an item stockpile near the anchor, preferring a safe adjacent hopper/drop position and avoiding repeated collection of the stockpile. Personal Raven item/soul collection remains separate.
- Add dark/quartz Soul Projectors with detached decorative previews and adjustable size, angle, color, opacity, and rotation.
- Add the Soul Transfer Altar: copy a collected form into a shareable scroll using paper and the displayed soul-energy cost, retaining the original collection entry.
- Add a Soul-Fueled Furnace using one soul energy per smelting operation, plus a Soul Energy Bow (10 per shot), Soulbound Hoe (5 per successful fertilization), and reusable Soul Sacrifice Totem (500 per revival). Equipment draws the entire cost from one sufficiently charged offhand/hotbar cage.
- Require the vanilla Netherite Upgrade smithing template for Soul Energy Bow/Soulbound Hoe recipes on 1.20.1 and 26.3; the older recipe formats remain platform-specific.
- Add unlockable Long-tailed Tit and Hatsune Miku forms for Raven/Shaman, refreshed Forgotten Soul geometry/materials, and owner-based appearance synchronization instead of viewer-only coloring.
- Hold recognized flying souls in place during Wait while retaining ordinary ground-mob gravity. Reuse guard/ownership rules for block-bound companions and descendants.
- Expand the optional English/Russian guide to 25 entries across six categories per language, adding devices, scroll copying, and equipment recipes. Forge Patchouli support for 26.3 remains unverified.
- Advance the network protocol from 13 to 17; both sides must use the matching prerelease for the same Minecraft version.

All four fresh `build -x test` packages and archive/resource audits passed. Isolated local Forge development servers reached Done and saved/stopped normally with exit 0 on all four versions. These are build/archive/server-startup checks; no clients, automated tests, GameTests, UI automation, gameplay, or multiplayer verification ran. Frozen runtime/sources JARs, `SHA256SUMS.txt`, and `archive-audit.json` are in `build/releases/1.3.0-prerelease`. See [prerelease notes](docs/releases/1.3.0-prerelease.md) for validation limits.

## 1.2.3 — 2026-11-13

Matching core/Compat releases target Minecraft 1.16.5/1.19.2/1.20.1/26.3 with Forge 36.2.42/43.5.0/47.4.28/66.1.0 and game Java 8/17/17/25.

- Retain valid Aggressive combat targets until the companion crosses the hard owner-distance threshold: 64 blocks by default, or a larger adapter range such as 100 for IAF dragons. Idle following, Follow combat, and new-target acquisition keep their existing ordinary ranges.
- Remove the dragon's separate 32-block flight-destination clamp only during Aggressive combat with a target; retain idle/Follow orbit and fireball rules.
- Share size-aware summon/teleport placement across 16 directions and five vertical offsets. Prefer clear space away from the owner; permit bounded block-overlap fallback, air, and water while retaining loaded bounding-box/world-border/build-height checks.
- Protect owned souls/minions from in-wall suffocation only; fall and drowning damage remain unchanged.
- Update English/Russian guide coverage of seven orders, guard relocation, recall, and manual scythe attacks switching recipients to Follow. Keep the orders chapter focused on commands.
- Include the previously published 1.20.1 Warden shadow-field remapping hotfix in the new build; preserve earlier release tags/artifacts.

All eight fresh core/Compat builds, archive audits, and ordinary installed-production-client startups passed before publication; clients closed normally without entering worlds. Final source/API review found no actionable issues. QA/test/processor code remains excluded from production archives. No automated tests, GameTests, UI automation, gameplay, multiplayer, manual combat, or fresh dedicated-server checks ran. See [release notes](docs/releases/1.2.3.md) for profiles, artifacts, and known external warnings.

## 1.2.2 — Minecraft 1.20.1 hotfix 1 — 2026-11-12

- Fix the installed Forge 47.4.28 client's `Non-private field cannot be aliased` Warden Mixin crash through generated field reobfuscation mappings.
- Add supplemental `hotfix.1` runtime/sources JARs, audit and checksums to the existing release; retain original tags/artifacts and label the original 1.20.1 files as superseded. Runtime version remains `1.2.2+1.20.1`, with no AI/API change.
- Reproduce the original failure and confirm startup with the corrected installed client. Ordinary-client startup also passes for the unchanged published 1.19.2/Forge 43.5.0 and 26.3/Forge 66.1.0 builds. No automated tests, GameTests, UI automation or gameplay verification ran.

See the [updated 1.2.2 notes](docs/releases/1.2.2.md) for downloads and source references.

## 1.2.2 — 2026-11-12

Core/Compat targets: Minecraft 1.16.5 / Forge 36.2.42 / Java 8, 1.19.2 / Forge 43.5.0 / Java 17, 1.20.1 / Forge 47.4.28 / Java 17, and 26.3 / Forge 66.1.0 / Java 25.

- Add adapter-level `followRange` and detached `SoulPreviews` APIs across ports. Keep ordinary 40/64-block defaults while allowing integrations to raise the owner range and hard-teleport ceiling.
- On 1.19.2/1.20.1/26.3, correct perched Raven rotation sampling/yaw wrapping and owned Wither hover/return/head interpolation.
- Add command-driven Warden melee/Sonic Boom and suppress autonomous encounter targeting/digging/darkness on those newer ports; no Warden is added to 1.16.5.
- Remove the artificial Patchouli minimum while requiring a matching Minecraft/Forge artifact. Forge 26.3 Patchouli support remains unverified.
- Retain standalone core/Compat isolation and historical release requirements.

All four fresh core builds, archive audits, and dedicated-server startups passed; servers stopped normally with exit 0. The 1.16.5 core/Compat client completed resource/sound/atlas startup. Source/API review found no remaining actionable issues. No automated tests/GameTests/UI or gameplay/multiplayer tests ran. See [release notes](docs/releases/1.2.2.md) for profiles, frozen outputs, and known external diagnostics.

## 1.2.1 — 2026-11-10

Core-only release for Minecraft 1.16.5 / Forge 36.2.42 / Java 8, 1.19.2 / Forge 43.5.0 / Java 17, 1.20.1 / Forge 47.4.28 / Java 17, and 26.3 / Forge 66.1.0 / Java 25. The 26.3 target/minimum changes from 66.1.5; historical releases keep their original requirements. Compat is not updated or released, and its compatibility with core 1.2.1 was not verified.

- Add built-in vanilla Wither and Ender Dragon companion adapters/controllers on all four platforms, retaining native entities and shared commands, ownership, targeting, return, recall, and recovery rules. Direct Wither heads at approved targets without random idle shots or spawn/terrain effects; replace Dragon encounter flight paths with owner/guard/attack movement.
- Scope boss protection changes to owned vanilla companions: filter allied explosion/contact/breath effects and terrain damage, detach soul dragons from End-fight adoption/completion, prevent crystal healing/encounter rewards, and validate persisted breath ownership. Native enemy attacks and multipart bodies remain; gameplay correctness is not established by startup checks.
- Add production `/soulcatcher scroll <namespace:entity|namespace@entity> [player]`, permission level 2, for a registered mob type's default form. Validate an unspawned sample, use shared scroll classification, and refuse inventory overflow. Retain production energy commands; neither requires QA sources.
- Add an inventory-triggered Forgotten Soul advancement for obtaining a Forgotten Soul Scroll.
- Revise Russian names and translate unnamed built-in companions in the wheel per client's language while preserving custom names. Use protocol 13; client and server must run the matching release for the same Minecraft version.
- Fix collection group-order highlighting/mode availability to ignore unloaded and custom-brain recipients such as Raven while keeping Recall/Teleport as separate actions.
- Expand the optional English/Russian guide to 18 entries and five categories per language (46 localized content JSON files plus the book definition), with production command examples and four recipe-only pages showing four recipes per spread. Use real recipe IDs and keep prose outside recipe spreads. No working Forge Patchouli integration is claimed for 26.3.
- Remove obsolete/generated asset intermediates and unsupported legacy 1.16.5 test sources/dependency. Retain approved authoring/runtime inputs and consolidate workflows in `docs/ASSETS.md`.

All four fresh `build -x test` runs and JAR audits passed, including ZIP/class-major 52/61/61/69, metadata/JSON, guide pagination/recipe references, and exclusion of QA/JUnit/Jabel/addon content. All four dedicated servers reached Done in isolated playerless worlds and saved/stopped with exit 0, including the fresh 26.3 repeat after final breath-Mixin corrections. The 1.16.5 development client loaded Patchouli/resources, sound, and atlases with Twilight Forest/Aquamirae present and was left open for the user; no fresh other-platform client result is claimed. Known external Twilight resource and development Realms warnings remain.

No automated tests, GameTests, or UI automation ran. These are build/archive/startup checks, not gameplay, multiplayer, boss/terrain/friendly-fire, or exhaustive visual checks. Earlier release results are not reused as fresh evidence. See [1.2.1 release notes](docs/releases/1.2.1.md) for frozen runtime hashes and limits.

## 1.2.0 — 2026-11-10

Release core builds for Minecraft 1.16.5 / Forge 36.2.42 / Java 8, Minecraft 1.19.2 / Forge 43.5.0 / Java 17, Minecraft 1.20.1 / Forge 47.4.28 / Java 17, and Minecraft 26.3 / Forge 66.1.5 / Java 25. Each has a separate matching 1.2.0 Compat build.

- Add Soul Shaman, a passive 8-HP Forgotten Soul. When near its owner, its cast grants Strength I and Regeneration I for eight seconds to the owner and eligible active souls within six blocks of the owner. Casts begin at seven-second intervals; native effect merging/immunities remain in force.
- Add Shaman to Forgotten Scroll creative presets and the existing 2% root-chest loot roll, sharing successful drops equally with Raven and Courier. Shaman unlocks through scrolls rather than ordinary scythe capture.
- Give Forgotten Soul models shared amulet artwork and synchronized Shaman casting, with editable model sources and export tooling.
- Add an optional English/Russian Patchouli guide, first-login delivery, conditional book-plus-soul-sand recipe, and creative availability. Paginate translations independently with reserved title/footer space and escaped percent signs; recipe pages reference real recipe IDs. Baselines are 53.3/77/85 for 1.16.5/1.19.2/1.20.1. No matching Forge 26.3 Patchouli build was identified for this release, so guide availability is not claimed there.
- Adopt the supplied transparent branding: lettered presentation banner, 256-pixel mod icon, and 32-pixel creative icon, preserving original PNGs.
- Bring the older maintained ports forward from 1.0.0, including the 1.1.0 Forgotten Souls, scrolls, cage models, appearance settings, offline persistence, and Teleport/return behavior. Keep generic extension APIs in the core and mod-specific corrections in the standalone Compat project.
- Add a native 26.3 port using queued rendering, SDL input, item-component NBT, dynamic enchantments, current recipe formats, and a legacy flat-ledger fallback. This data fallback does not establish universal cross-Minecraft world migration.
- Use Forge 43.5.0 as the new 1.19.2 build target/minimum and retain Forge 47.4.28 for 1.20.1. Existing released artifacts/notes keep their historical baselines. All four core builds use protocol 12; matching protocol values do not allow cross-Minecraft connections.

All four core JARs built successfully. Three existing persistence JUnit checks passed on each of 1.19.2 and 1.20.1, and three adapted checks passed on 26.3; legacy automated tests were not run on 1.16.5. All four core clients reached title/resource reload. Patchouli startup and the 15-entry bilingual guide (38 JSON resources) passed resource loading on the older three versions. All four dedicated core servers reached the startup marker in isolated new worlds without players and saved/stopped normally.

These are build, persistence-unit, and startup checks. They do not establish in-game loot, buffs, combat, multiplayer, every renderer, or universal world migration. Compat's 26.3 startup used only the core; Mowzie/Aquamirae/Patchouli Forge 26.3 releases were not identified in the release lookup, and an official Twilight Forest Forge 26 build was not verified. See [release notes](docs/releases/1.2.0.md).

## 1.1.0+1.16.5 — 2026-11-08

Local release for **Minecraft 1.16.5 / Forge 36.2.42 / Java 8**. This milestone updates the core only; the 1.19.2/1.20.1 ports and external integration addon have no new release here.

### Forgotten Souls and scrolls

- Add rare Forgotten Soul Scrolls to root loot tables whose path begins with `chests/`, in any namespace. Each table generation gets one 2% chance to append one scroll, with equal Raven/Courier selection. The additive Forge global loot modifier is datapack-configurable; generated chests and nonstandard chest paths are not rerolled or automatically covered.
- Add Soul Raven, a passive 4-HP collector with its own AI. It fetches eligible real dropped items and owner-bound soul remnants within 20 blocks, carries up to eight entities, delivers to the owner, and perches on their shoulder when idle. Soul delivery requires an eligible cage, but no held scythe. Preserve actual cargo and ordinary pickup rules; inventory overflow remains in the world rather than being copied or discarded.
- Add Soul Courier, a passive 8-HP porter whose chest opens each visitor's own 27-slot Ender Chest. Animate its chest and pause walking while it is open. Both Forgotten Souls unlock through scrolls rather than ordinary combat capture.
- Add consumable Soul, Boss, and Forgotten Scroll families with distinct 16×16 sprites and explicit Forgotten creative variants. Ordinary scrolls default to Pig; Boss Scrolls default to Wither. Successful use adds a fresh collection identity without energy and consumes one scroll even in creative mode; known forms, invalid data, and full collections keep the item. Retain the old courier-scroll ID outside the creative tab.

### Companion behavior and presentation

- Preserve active companions, minions, native saved state, and carried entities across logout/world reload. Pause valid owned entities' native ticks while their owner is offline; resume loaded entities when the owner returns. Player death and dimension changes retain their recall behavior.
- Replace the old 24-block forced teleport with a standard-brain Follow/Aggressive return policy: abandon combat beyond 40 blocks, path back until within four blocks, and attempt a safe teleport beyond 64 blocks or after 100 ticks without progress. Failed searches retry at most once per 20 ticks.
- Add manual Teleport in the collection and wheel for one recipient or the group, requiring a held scythe and loaded companions in the current dimension. Preserve HP, energy, identity, and behavior mode; clear targets and move Guard anchors to the destination without loading chunks.
- Lock wheel recipients until the pointer returns to the center, preserving selection through roster changes and preventing paging from switching a locked recipient. Highlight the current collection order, including group scope only when all active entries share it.
- Add a local soul color/opacity editor with live previews, HSV/HEX controls, reset, and 10–100% opacity (42% default). Save per-client settings without synchronizing them to other players.
- Synchronize names as `PlayerName's CreatureName`, preserving captured names and exposing ownership through normal entity metadata while hiding floating soul nameplates.
- Render all four cages as animated 3D meshes in first/third-person hands, with glass, chain grips, orbiting souls, and material-specific details. Retain inventory sprites and add editable Blockbench/model/sprite sources and export scripts.

### Core isolation and upgrade

- Move mod-specific integration sources/resources into an external project. Routine core builds, development launches, and playtest packaging no longer include the addon; generic public APIs remain in the core, including `SoulAdapter.usesStandardBrain` for custom behavior with canonical ownership/lifecycle checks.
- Register creative-scroll use through the common `SoulEvents` handler instead of subscribing the item class, avoiding dedicated-server event-bus reflection over its client tooltip signature. This correction was checked in source/bytecode; a dedicated server was not launched.
- Use protocol **12** for Teleport support; clients and servers must update together from 1.0.0/protocol 11. Retain ledger schema 3 and compatible 1.16.5 collection/cage data. Normalize the old 20-HP Courier prototype to 8 HP without replacing its identity.
- Do not assume a 1.0.0 integration addon accepts this core: earlier addon metadata requires an exact core version, and addon compatibility is outside this release's validation.

### Validation

Final release packaging succeeded in 18 seconds with `.\scripts\gradle.ps1 build -x test --offline` using no QA or playtest flags. Read-only artifact inspection passed: 146 Java 8 runtime classes, 46 parsed JSON documents, correct version/dependencies, five advancements, resource format 6, scroll/model/loot resources, and no QA/test helpers, Jabel, embedded JARs, addon classes, or Java 17 record-runtime leaks. Final source review found no further blocking issues after the creative-scroll registration fix.

The development client compiled and reached sound-engine/texture-atlas startup with the manual QA sources, Twilight Forest, and Aquamirae enabled, without the compatibility addon; it was left open for the user. Existing Twilight resource and unauthenticated-development Realms warnings remain, with no fatal Soul Catcher error observed during startup. The QA command was not executed. No automated tests, GameTests, UI automation, dedicated-server launch, multiplayer checks, or in-game chest-loot verification were performed. Earlier development/prototype results do not validate this final release. See [1.1.0 release notes](docs/releases/1.1.0.md) for artifacts, checksums, and validation limits.

## 1.0.0+1.19.2 — 2026-10-31

Add a Forge **1.19.2 / 43.5.2 / Java 17** release of the 1.0.0 core and separate combined integration addon, identified as `v1.0.0+1.19.2`. This is an additive platform release; the original `v1.0.0` tag and its 1.16.5/1.20.1 release history remain unchanged.

- Bring the earlier 1.19.2 development port to the 1.0.0 feature set: four scythe/cage tiers, Supreme equipment, Soul Capacity/Harvester/Slot, five advancements, scrolling/searchable collection, favorites, confirmed form deletion, individual/group commands, Aggressive mode, minion ownership/cleanup, and spectral presentation.
- Use native 1.19.2 UI, explicit supported summoner links, and the version's music APIs. Netherite smithing uses a diamond item and netherite ingot without an upgrade template, preserving cage contents.
- Require Forge `[43.5.2,44)` and matching `1.0.0+1.19.2` core/addon builds. Optional integration API baselines are Mowzie's Mobs 1.6.3 with GeckoLib 3.1.40, Twilight Forest 4.2.1518, and Aquamirae 6.API15 with Obscure API 15 or later for the matching Minecraft version. Source/bytecode inspection is not gameplay validation or a promise covering every third-party version.
- Use protocol **11** with collection snapshots split into at most 32 rows per part. Update clients, servers, and installed addons together; the old 1.19.2 development protocol 9 is incompatible. Preserve compatible same-Minecraft collection data; old player energy is not converted into cage energy, and cross-Minecraft world migration is not supplied.

Release packaging with `.\scripts\gradle.ps1 build -x test` and separate isolated compilation of the manual QA command succeeded. Both runtime JARs passed archive, JSON, version metadata, Java 17 bytecode, and core/addon isolation checks, with five core advancements, resource format 9, legacy smithing recipes, and no bundled QA/test helpers, Jabel, or embedded dependencies. Tests were excluded; no game launch, automated tests, GameTests, or UI automation were run for this supplement. See the [Forge 1.19.2 release supplement](docs/releases/1.0.0-forge-1.19.2.md) for artifacts, checksums, installation, and validation limits.

## 1.0.0 — 2026-10-31

First major release, with separate Forge builds for **Minecraft 1.16.5 / Forge 36.2.42 / Java 8** and **Minecraft 1.20.1 / Forge 47.4.28 / Java 17**. Artifact versions are `1.0.0+1.16.5` and `1.0.0+1.20.1`; each has a core JAR and a separate combined integration addon. These are version-specific builds, not one cross-version JAR.

### Equipment and soul energy

- Move energy from the player ledger into transferable, non-stackable soul cages. Iron, diamond, netherite, and supreme cages hold 150, 400, 1000, and 2000 energy before enchantments. Old player energy is not converted; collection entries and favorites remain player-owned.
- Use only cages in the offhand or hotbar. Spending uses one active cage, preferring the offhand and then the leftmost hotbar cage; an empty or undersized active cage is not bypassed, and cages never pool a summon price. Rewards and recall returns fill eligible cages in that order; excess energy is lost.
- Add the supreme bone scythe and Nether Star cage. Scythes have base companion limits of 1/2/3/4, attack damage of 8/8/9/10, and attack speeds of 0.7/0.8/0.8/0.8. Preserve the original iron scythe item ID.
- Add Soul Capacity I–III for cages (+one third of base capacity per level), Soul Harvester I–II for held scythes (+50%/+100% victory energy), and rare Soul Slot I armor (+one companion per worn piece, up to four). A supreme scythe with four enchanted armor pieces allows eight companions; changing equipment does not dismiss existing summons.
- Keep health-based summon prices and victory rewards, and `floor(current HP / 2)` recall returns for living, loaded root companions only. Capturing an already known form grants no second energy reward. Capturing requires an eligible cage but spends no energy.
- Add crafting recipes for cages and supreme equipment. Netherite smithing preserves cage contents; 1.16.5 uses diamond equipment plus an ingot, while 1.20.1 also requires the vanilla upgrade template.

### Collection, commands, and presentation

- Require a soul scythe in either hand for the remappable O collection and held-R wheel. Add whole-group wheel orders and Aggressive following, which selects eligible visible hostiles within 16 blocks of both companion and owner.
- Force companions in Follow or Aggressive mode to leave combat and attempt a safe return when more than 24 blocks from the owner. Retry every five server ticks independently of native attack goals.
- Replace collection paging with scrolling and name/ID search. Keep species favorites and captured-form previews, and add confirmed deletion of one form, recalling it first if active. Other forms remain; a deleted form can be captured again.
- Highlight species containing a captured form with at least 150 maximum HP in purple. Use floating soul-lantern remnants graded by base victory energy and a flaming skull for the same high-health threshold; this is a health rule, not a universal boss detector.
- Add animated four-frame soul cages, refreshed scythe icons and held meshes, supreme bone/Nether Star artwork, a dedicated creative tab, and a medium soul-lantern mod logo.
- Add five advancements for joining, first capture, obtaining both supreme items, capturing a high-health soul, and reaching eight available companion slots.
- Correct the 1.20.1 follow-goal repath delay for its reduced tick cadence and include the medium-soul creative icon in that version's item atlas.

### Integrations and synchronization

- Separate Mowzie's Mobs, Twilight Forest, and Aquamirae corrections into optional `soulcatcherplus-compat` JARs. Each addon requires its exact matching core version; install chosen creature mods and their libraries separately. The core requires no creature mod or animation library.
- Keep generic capture, native companion AI, spectral rendering, ownership, boss-bar suppression, music filtering, and public extension hooks in the core. Preserve ownership-based minion cleanup, with native master restoration before AI and opt-in attribution for children constructed during a summoner tick. Unrecognized summons still require adapters.
- Add Twilight Forest Snow Queen ice-crystal attribution and Lich clone/minion master links, Wroughtnaut activation/appearance and area-attack ally filtering, and version-specific Aquamirae Cornelia music-cooldown hooks. Suppress identifiable companion boss music without globally muting hostile bosses or ordinary sounds.
- Use network protocol **11** on both Minecraft lines. Split collection snapshots into parts of at most 32 rows and display only fully assembled snapshots. Update clients, servers, and installed addons together; protocol 6 from 0.2.0 is incompatible.
- Write ledger schema 3. Retain compatible same-version collection data, while storing new energy on cages; no cross-Minecraft world migration is supplied.

### Validation and limitations

Release packaging succeeded with `.\scripts\gradle.ps1 build -x test` for both Minecraft versions. All four runtime JARs passed archive/JSON/metadata/isolation inspection, with Java class versions 52 for 1.16.5 and 61 for 1.20.1, five advancements in each core, and no bundled Jabel, QA helpers, or nested third-party JARs. The 1.20.1 manual QA command was also compiled separately and is excluded from release JARs; compilation did not execute tests.

At the user's request, no release client/server launch, automated tests, GameTests, or UI automation were run. Earlier user gameplay reports apply to their development snapshots, not to comprehensive validation of these final artifacts or the new 1.20.1 port. Dedicated source/API review and successful packaging do not establish universal mod compatibility. See [1.0.0 release notes](docs/releases/1.0.0.md) for installation, integration baselines, migration, and remaining limits, and the [validation record](docs/releases/1.0.0-validation.md) for source revisions and completed checks.

## 0.2.0+1.20.1 — 2026-10-27

Release tag: `v0.2.0`. Artifact version: `0.2.0+1.20.1`. Targets Minecraft 1.20.1, Forge 47.4.28, and Java 17.

### Controls, collection, and following

- Fix intermittent following with a goal-local path timer and immediate path updates when the follow goal starts, instead of relying on global mob-tick parity. Preserve native combat and command behavior.
- Add remappable O and held-R bindings for the collection and a non-pausing command wheel, replacing Shift + right-click menu opening. Viewing collections and issuing orders no longer require a held scythe; new summons still do.
- Show soul energy, active companion names, live HP, and current orders in the wheel. Hover a companion and a command, then release the trigger to issue an individual follow/wait/guard/recall order. Releasing in the center/outside, Escape, or focus loss cancels.
- Keep wheel requests separate from collection selection/group scope, validate ownership on the server, and mark unloaded companion health as unknown without loading chunks.
- Add persistent species-wide favorites with a star control and stable favorites-first collection ordering. Older saves begin with no favorites; selection, commands, energy, and captured variants remain independent of the favorite flag.

### Rendering, recalls, and summoned minions

- Apply spectral rendering once through the entity dispatcher, extending support to renderers that bypass `RenderLivingEvent`, including compatible GeckoLib renderers. Preserve ordinary entity buffers and separate dissolve fades; custom buffers, materials, and shaders can still require adapters.
- Refund `floor(current HP / 2)` energy when recalling a living, loaded root companion, with a minimum of zero. Use actual current health, invalidate the reservation before callbacks, and grant no refund for dead, missing, or unloaded companions. Single, group, and automatic recalls use the same rule.
- Let recognized summoned Mob descendants inherit the root companion's player allegiance, permitted target, spectral rendering, and lifecycle through explicit ownership chains. Preserve native child movement/attacks and provide adapter hooks for custom ownership and AI.
- Keep child mobs outside the collection, scythe limits, and independent refunds. Their deaths produce no loot, XP, or soul energy; their credited enemy kills belong to the player.
- Persist minion root links, restore Vex ownership and idle origin when the root is loaded, and keep valid minions idle while the root is unloaded. Recall, death, or permanent removal of the root dismisses loaded descendants; unloaded descendants are rejected when reloaded after invalidation.
- Add `SoulAdapter.summoner`, `configureMinion`, `tickMinion`, and the server-side `SoulMinions.attach` integration hook. Discovery uses ownership rather than proximity guesses; unknown creator links and nonstandard AI can require explicit integration.

### Developer support and compatibility

- Add dev-only `/soulcatcherqa --all` to populate one constructor-default capturable form per registered Mob type in bounded server-tick batches. Preserve known entries and selection, summarize unsupported samples, and enforce the shared 4096-entry collection limit. This tool does not enumerate every appearance and is excluded from normal release builds.
- Use network protocol **6** for collection, favorites, wheel, preview, and departure messages. Update clients and servers together; released 0.1.0 uses protocol 4.

### Validation and limitations

The user manually reported that following, controls, transparency, favorites, and summoned minions work, including an overall positive report for the latest development state. These are user observations, not automated or exhaustive compatibility evidence. No new automated tests, Minecraft launches, or UI automation were run by the agent for this release.

Fresh release packaging completed successfully with `./scripts/gradle.ps1 clean build -x test`, without `-PgameTests` or `-PwithMowzies`. Compilation, resources, runtime JAR reobfuscation, and sources packaging succeeded. Artifact inspection confirmed version 0.2.0+1.20.1, the new controls/minion/rendering code and client Mixin configuration, and exclusion of QA/GameTest content and bundled third-party packages. Tests were excluded; successful packaging is not gameplay validation. Historical 0.1.0 checks do not validate 0.2.0. This remains a pre-1.0 release with experimental APIs and integration limits; see [release notes](docs/releases/0.2.0.md).

## 0.1.0+1.20.1 — 2026-10-25

First tagged pre-1.0 milestone. Release tag: `v0.1.0`. Artifact version: `0.1.0+1.20.1`.

### Soul collection and companions

- Add a Forge 1.20.1 mod targeting Java 17, with a Gradle wrapper and local development bootstrap.
- Mark enemies with a scythe for three minutes, earn energy for credited victories, and collect owner-bound soul remnants within one minute.
- Store the collection and energy by player UUID, independently of the scythe. Group entries by species and unlock appearance variants through capture.
- Restore the original mob type as a spectral companion with follow, wait, guard, attack, and recall commands for one species or the group.
- Enforce one active form per species, a shared 60-second recovery cooldown after defeat, and the held scythe's companion limit. Existing companions remain when equipment changes.
- Validate commands on the server, reject stale summons, block allied damage, and suppress companion loot and energy rewards.
- Add an optional Ferrous Wroughtnaut adapter that preserves native combat and excludes allies from area-target queries.
- Suppress discovered entity-owned companion boss bars while preserving encounter participants. Add `SoulAdapter.bossBars` for helper-owned events and excluding shared bars; automatic discovery remains heuristic.

### Scythes, economy, and artwork

- Add iron, diamond, and netherite scythes with limits of 1, 2, and 3 companions; attack damage of 8, 8, and 9; and attack speeds of 0.7, 0.8, and 0.8 attacks per second.
- Set summon cost to `ceil(captured maximum HP * 2)` and victory energy to `floor(maximum HP / 2)`, each at least one. Collecting an already owned variant gives no second energy reward.
- Craft iron and diamond scythes using two matching materials, a soul lantern, and two sticks. Upgrade the diamond scythe with a netherite ingot and netherite upgrade template at a smithing table.
- Add material-specific scythe artwork with exact 16x16 inventory icons and separate 128x128 held textures. Icons follow the crafting layout and use compact lanterns with two-pixel-high cyan flames.
- Keep enlarged held scythes one model pixel thick, anchor their shafts at the fist, and use closed opaque meshes to address see-through seams. Keep editable pixel maps, source artwork, and packaging instructions in `art/scythes`.

### Interface, effects, and integrations

- Add an English/Russian ink, brass, and teal collection interface with species cards, captured-form selection, health and resource indicators, and contextual orders.
- Add detached, rotatable, zoomable previews with extra margins for large models and weapons. Request bounded appearance data instead of full captured snapshots; preview entities are not inserted into the world or AI-ticked.
- Pause unpublished singleplayer worlds while the collection is open. Tie recovery displays to world time and use session-only monotonic network rate limits so menu actions remain available during a pause.
- Add 18-tick client-side departure echoes on death and recall, with a noisy bottom-to-top dissolve, fading, soul-fire particles, and a quiet escape sound. Keep server entity removal in its existing lifecycle and retain a particle/sound fallback when an echo cannot be rendered.
- Expose experimental adapter, event, appearance-identity, preview, and visual hooks. Datapack profiles control capture availability; legacy cost, slots, and energy overrides are ignored.
- Use protocol **4** for collection, preview, departure, and scythe-limit state. Update clients and servers together.
- Write ledger schema 2 and migrate older entries to maximum-health pricing from saved attributes where available, falling back to half the old cost as inferred HP. Keep the iron scythe's original item ID.

### Validation and limitations

Fresh release packaging completed successfully with `./scripts/gradle.ps1 clean build -x test`, without development test sources or optional integration dependencies. The runtime JAR was inspected for version metadata, final artwork, meshes, smithing recipe, mixins, and exclusion of test content and third-party packages. Tests were not run.

The user reported that earlier base gameplay and the held grip/seam correction work in game. The latest inventory artwork, independent held-model depth, and netherite smithing changes have not been explicitly confirmed in game. No new automated tests, game launches, or UI automation were run for this milestone at the user's request. Successful packaging is not gameplay validation.

The passing checks in [historical prototype validation](docs/VALIDATION.md) describe an earlier development snapshot, not this release. Balance and public interfaces remain provisional; arbitrary modpacks, custom AI/renderers, shaders, and two-client multiplayer are not comprehensively validated. See [release notes](docs/releases/0.1.0.md).
