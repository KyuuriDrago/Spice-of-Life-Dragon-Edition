# Spice of Life: Dragon Edition

<img src="src/main/resources/soldragon.png" width="128" height="128" alt="Three dragon heads on a rising chart">

**1.1.0** · KyuuriDrago · [MIT License](LICENSE)

A standalone NeoForge addon that lets Dragon Survival foods count toward Spice of Life: Carrot Edition hearts. Cave dragons can discover coal, forest dragons can discover mushrooms and sea dragons can discover kelp. Pack authors can set different food milestones for each species.

## Installation

Install `soldragon-1.21.1-1.1.0.jar` in the client and server `mods` directories. For singleplayer, install it once in the client. Remove the older Dragon Edition JAR first. All players and the server should run the same release. The other mods are distributed separately.

| Component | Version |
| --- | --- |
| Minecraft Java | 1.21.1, JDK or runtime 21 |
| NeoForge | Tested on 21.1.266 |
| [Dragon Survival](https://www.curseforge.com/minecraft/mc-mods/dragons-survival) | 2.0.74 required |
| [Spice of Life: Carrot Edition](https://www.curseforge.com/minecraft/mc-mods/spice-of-life-carrot-edition) | 1.16.6 required |
| GeckoLib for Dragon Survival | Tested on 4.9.3 |

The addon hooks the two mods' internal classes, so their versions are pinned. No modpack, scripts or new world are required.

## Configure species milestones

Start a world once to generate **`config/soldragon-server.toml`**. On a dedicated server, edit the server's copy. In singleplayer, edit the instance's copy. A world-specific server config takes precedence if present. NeoForge syncs settings when players connect. Dragon Edition also sends changed rules to connected clients on a server config reload.

The default `overrides = []` preserves 1.0.0 behavior. Humans always use `solcarrot-server.toml`. To customize a species, replace the empty list with one or more rows. For example, this profile gives three species five milestones each with different requirements.

```toml
overrides = [
    "dragonsurvival:cave_dragon | diet | 2, 4, 6, 8, 10",
    "dragonsurvival:forest_dragon | diet | 5, 10, 15, 20, 25",
    "dragonsurvival:sea_dragon | diet | 3, 6, 9, 12, 15"
]
```

[Download the example config](examples/soldragon-server.toml). The example assumes a pack with at least 10 cave, 25 forest and 15 sea foods. In our minimal test install the respective diets contained 13, 23 and 10 qualifying items. Check each form's Food Book and choose thresholds for the foods available in your world.

Each row has three fields separated by `|`.

1. **Species ID** — Use the full registry ID, including the namespace. Addon species work the same way, for example `myaddon:ice_dragon` if that ID exists.
2. **Counting mode** — `diet` counts only items in the active species' diet. `shared` includes all normal qualifying foods plus the species' extra foods. Each species can choose either mode.
3. **Thresholds** — List the cumulative number of distinct foods required at each milestone. Use positive, strictly increasing whole numbers. Match the number of milestones in Carrot Edition. With five milestones worth two hearts each, every route has the same potential +10 hearts. Dragon growth and other health modifiers still apply separately.

To change only the sea dragon's targets without restricting normal foods, use `overrides = ["dragonsurvival:sea_dragon | shared | 2, 4, 6, 8, 10"]`.

Carrot Edition controls base hearts, hearts per milestone, food filters, mode restrictions and death resets. If you change the number of milestones there, update the species rows to match. Omitted species inherit Carrot Edition. Invalid or duplicate rows fall back to shared progression for that species and produce a warning. A syntactically invalid TOML file can prevent NeoForge from loading the config. Save a backup before editing it.

## Progress and upgrades

- Ordinary food history is shared by item ID. In `diet` mode, only the part of that history in the current diet contributes. Eating an off-diet food can still add it to ordinary history. Returning to human form restores the normal view.
- Extra foods use the active species' nutrition when default nutrition is insufficient. The addon respects Carrot Edition's minimum nutrition and allow/deny lists. It does not change dietary penalties or make new items edible.
- Extra discoveries are stored per species and player under `soldragon:foods_v1` in Carrot Edition's food attachment. This is the same format as 1.0.0. If upgrading from Carrot Edition alone, previously uncredited foods must be eaten again.
- The active thresholds drive health, the next goal, completion, chat feedback and the Food Book graph. A form change, diet change or stricter rule can reduce your current maximum health. Discoveries remain stored. Reopen an already open Food Book after changing settings.
- Clearing the food list also clears all species histories. To undo custom rules while keeping progress, set `overrides = []`. To uninstall, back up the world and stop both sides first. Saving without Dragon Edition can discard extra discoveries.

## Build and test

Use Python 3.11+, JDK 21 on PATH and a local NeoForge 21.1.266 dedicated server with its libraries. The second argument is a directory containing the two required mods and GeckoLib. No third-party JARs are bundled.

```text
python build.py "<server directory>" "<mods directory>"
python verify.py "<server directory>" "<mods directory>"
```

The build produces `build/soldragon-1.21.1-1.1.0.jar`. The verification script creates a disposable server under `build/` from an existing EULA-accepted installation. It binds to loopback port 25589. It tests a custom profile, restarts with saved progress, then removes the overrides and checks the defaults. The separate test JAR is only for that disposable environment. Keep the generated test worlds and logs out of distributions.

See [verification notes](VERIFICATION.md) for additional client and server checks.
