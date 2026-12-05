![Soul Catcher Plus](art/branding/logo-banner.png)

# Soul Catcher Plus

Capture the souls of defeated creatures and summon them as spectral companions.
Build your own collection, store soul energy in portable cages, and command your
companions in battle.

## Features

- Mark enemies with a soul scythe and capture their souls after defeating them.
- Collect creature forms, browse 3D previews, and keep favorites at the top.
- Store soul energy in iron, diamond, netherite, and supreme soul cages.
- Combine offhand/hotbar cages into one reserve, apply Soul Conduit to an item,
  and customize follow-teleport and aggression distances for each form.
- Summon spectral companions and give individual or group orders: follow, wait,
  guard, attack nearby enemies, or recall.
- Progress through four scythe tiers, custom enchantments, and advancements.
- Unlock Forgotten Souls: Raven collects items/souls, Courier opens each visitor's
  personal Ender Chest, and Shaman supplies support effects.
- Choose the color and opacity of your summoned souls.
- Bind guardians to Soul Pylons, display forms with Soul Projectors, and copy them
  onto scrolls at a Soul Transfer Altar.
- Power equipment and a Soul-Fueled Furnace with energy from soul cages.
- Read an optional English/Russian Patchouli guide.
- Extend creature support through a public API.

## Supported versions

**[1.4.0 Prerelease on GitHub](https://github.com/1PixelDemon1/soul-catcher-plus/releases/tag/v1.4.0-prerelease)** targets all four Forge versions below. See the [prerelease notes](docs/releases/1.4.0-prerelease.md) for features, artifacts, and validation limits.

**1.3.0.1** fixes loader compatibility on Forge 1.16.5 and 1.20.1. All four targets are listed below. See the [hotfix notes](docs/releases/1.3.0.1.md) and the [1.3.0 feature overview](docs/releases/1.3.0.md).

| Minecraft | Forge build target | Minimum Forge | Java |
| --- | --- | --- | --- |
| 1.16.5 | 36.2.42 | 36.2.26 | 8 |
| 1.19.2 | 43.5.0 | 43.1.10 | 17 |
| 1.20.1 | 47.4.28 | 47.1.4 | 17 |
| 26.3 | 66.1.0 | 66.0.0 | 25 |

Each Minecraft version has its own JAR. Install the matching core mod in the
`mods` folder on both client and server. The core does not require any creature
mods or animation libraries.

For dedicated creature-mod corrections, install the separate
[Soul Catcher Plus Compat addon](https://github.com/1PixelDemon1/soul-catcher-plus-compat)
on both sides with the matching core version. Creature mods and their libraries
are installed separately. Core builds do not load the addon's sources or JARs.
Each platform has its own artifacts and world/profile; no cross-version world
migration or universal creature-mod compatibility is promised.

## Quick start

Craft a soul scythe and a soul cage. Keep the cage in your offhand or hotbar,
mark an enemy with the scythe, defeat it, and collect its soul.

With a scythe in either hand, press **O** to open the collection or hold **R**
to open the command wheel. Both keys can be changed in Controls.

Patchouli is optional: guide baselines are **53.3** for 1.16.5, **77** for 1.19.2,
and **85** for 1.20.1. With it installed, receive a guide on first eligible login
or craft one from a book and soul sand. A compatible published Forge Patchouli
build has not been identified for 26.3; guide availability is not claimed there.


1.2.2 removes the core's artificial minimum Patchouli build. Install a build whose
own metadata matches the selected Minecraft/Forge version. The 53.3/77/85 examples
are historical development baselines, not hard minimums or fresh release results.

Aggressive companions keep an existing fight until the hard owner-distance limit;
idle/new-target ranges remain unchanged. Summoning and Teleport prefer clear space
but can use air/water or a bounded block-overlap fallback. Only in-wall suffocation
is blocked for souls; fall/drowning behavior is unchanged.
## Development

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
| `archive/neoforge-1.20.4` | Archived experimental port; outside the current release |

See the [changelog](CHANGELOG.md) for release history and version-specific notes.
Historical release artifacts and notes retain their original requirements.

## Release validation

The 1.4.0 prerelease passed fresh builds/package audits and four isolated paired
core/Compat client startups on the listed Forge build targets. No fresh gameplay,
multiplayer, or minimum-Forge verification is claimed. See the
[prerelease notes](docs/releases/1.4.0-prerelease.md) for exact dependency profiles.
The [1.3.0.1 notes](docs/releases/1.3.0.1.md) retain their historical Forge matrix.

## License

[MIT](LICENSE)
