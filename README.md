![Soul Catcher Plus](art/branding/logo-banner.png)

# Soul Catcher Plus

Capture the souls of defeated creatures and summon them as spectral companions.
Build your own collection, store soul energy in portable cages, and command your
companions in battle.

## Features

- Mark enemies with a soul scythe and capture their souls regardless of how they die.
- Collect creature forms, browse 3D previews, and keep favorites at the top.
- Store soul energy in iron, diamond, netherite, and supreme soul cages.
- Combine offhand/hotbar cages into one reserve, apply Soul Conduit to an item,
  and customize follow-teleport and aggression distances for each form.
- Summon spectral companions and give individual or group orders: follow, wait,
  guard, attack nearby enemies, or recall.
- Progress through four scythe tiers, custom enchantments, and advancements.
- Unlock Forgotten Souls: Raven collects items/souls, Courier opens each visitor's
  personal Ender Chest, and Shaman supports the party. Ride the Soul Wyrm on
  land or underwater. Press **Ctrl** to toggle spirit flight and pass through
  up to 12 blocks of terrain in one stretch.
- Choose the color and opacity of your summoned souls.
- Bind guardians to Soul Pylons, display forms with Soul Projectors, and copy them
  onto scrolls at a Soul Transfer Altar.
- Power equipment and a Soul-Fueled Furnace with energy from soul cages.
- Read an optional English/Russian Patchouli guide.
- Extend creature support through a public API.

## Supported versions

**[Soul Catcher Plus 1.5.0](docs/releases/1.5.0.md)** is available on Forge and Fabric.
Choose one runtime JAR for the loader and Minecraft version you use. Install that build on both client and server.

| Minecraft | Java | Forge target | Declared Forge minimum | Fabric API target |
|---|---|---|---|---|
| 1.16.5 | 8 | 36.2.42 | 36.2.26 | 0.42.0+1.16 |
| 1.19.2 | 17 | 43.5.0 | 43.1.10 | 0.77.0+1.19.2 |
| 1.20.1 | 17 | 47.4.28 | 47.1.4 | 0.92.13+1.20.1 |
| 26.3 | 25 | 66.1.0 | 66.0.0 | 0.170.0+26.3 |

- Forge uses `soulcatcherplus-1.5.0+<minecraft>.jar`.
- Fabric uses `soulcatcherplus-fabric-1.5.0+<minecraft>.jar` with Fabric Loader 0.20.1 or later and Fabric API.
- Files ending in `-sources.jar` contain source code for developers.

The optional Compat addon covers all four Forge versions and Fabric 1.19.2, 1.20.1 and 26.3.

For creature-specific behavior, install the separate
[Soul Catcher Plus Compat addon](https://github.com/1PixelDemon1/soul-catcher-plus-compat)
on both sides with the matching core version. Creature mods and their libraries
are installed separately. Core builds do not load the addon's sources or JARs.
Each platform has its own artifacts and world/profile; no cross-version world
migration or universal creature-mod compatibility is promised.

## Quick start

Craft a soul scythe and a soul cage. Keep the cage in your offhand or hotbar,
mark an enemy with the scythe and collect its soul if it dies while the mark is active.

With a scythe in either hand, press **O** to open the collection or hold **R**
to open the command wheel. Both keys can be changed in Controls.

On Forge, Patchouli is optional. Guide baselines are **53.3** for 1.16.5, **77** for 1.19.2,
and **85** for 1.20.1. With it installed, receive a guide on first eligible login
or craft one from a book and soul sand. A compatible published Forge Patchouli
build has not been identified for 26.3; guide availability is not claimed there.


1.2.2 removes the core's artificial minimum Patchouli build. Install a build whose
own metadata matches the selected Minecraft/Forge version. The 53.3/77/85 examples
are historical development baselines, not hard minimums or fresh release results.

When you teleport over four blocks within a dimension, loaded companions on Follow or Aggressive
travel with you at no energy cost. Wait and Guard keep their positions.

Aggressive companions keep an existing fight until the hard owner-distance limit;
idle/new-target ranges remain unchanged. Summoning and Teleport prefer clear space
but can use air/water or a bounded block-overlap fallback. Only in-wall suffocation
is blocked for souls; fall/drowning behavior is unchanged.
## Development

Fabric branches use Loom. Run `python scripts/bootstrap.py`, then `.\scripts\gradle.ps1 build -x test`.
Use JDK 17 for Gradle through 1.20.1 and JDK 25 for 26.3. The 1.16.5 game runs on Java 8.
Fabric artifacts are in `build/fabric/<minecraft_version>/libs/`.

### Forge development

Primary 1.16.5 development uses Java 17 for Gradle/javac with compile-only Jabel,
and Java 8 for the game:

```powershell
python scripts/bootstrap.py
.\scripts\gradle.ps1 build -x test
.\scripts\gradle.ps1 runClient -PgameTests -PwithPatchouli
```

In this 1.16.5 example, `-PgameTests` enables the manual QA command; launching does
not execute tests. Integrations are developed separately in Compat. Use the
matching branch/toolchain on other platforms: Java 17 for 1.19.2/1.20.1 and Java 25
for 26.3. The 26.3 port uses native current APIs rather than loading an older JAR.

See the [extension API](docs/API.md) and [asset authoring guide](docs/ASSETS.md)
for development details. Generated previews and local reports are ignored;
approved model sources and editable pixel maps are kept in the repository.

## Repository branches

| Branch | Purpose |
| --- | --- |
| `main` | Release source and project overview |
| `develop` | Primary development for Forge 1.16.5 |
| `forge/1.19.2` | Forge 1.19.2 port |
| `forge/1.20.1` | Forge 1.20.1 port |
| `forge/26.3` | Forge 26.3 port; limited third-party integration availability |
| `fabric/1.16.5`, `fabric/1.19.2`, `fabric/1.20.1`, `fabric/26.3` | Fabric ports |
| `archive/neoforge-1.20.4` | Archived experimental port; outside the current release |

See the [changelog](CHANGELOG.md) for release history and version-specific notes.
Historical release artifacts and notes retain their original requirements.

## Release validation

Use the same loader and Minecraft version for the core and Compat.
See the [release notes](docs/releases/1.5.0.md) for the scope of these checks.

## License

[MIT](LICENSE)
