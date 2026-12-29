# Spice of Life: Dragon Edition

<img src="src/main/resources/soldragon.png" width="128" height="128" alt="Three dragon heads on a rising chart">

**1.2.0** · KyuuriDrago · [MIT License](LICENSE)

A standalone NeoForge addon for Dragon Survival and Spice of Life: Carrot Edition. Cave dragons can discover coal, forest dragons can discover mushrooms and sea dragons can discover kelp. Pack authors can give each species its own food targets, point values, milestone rewards and maximum food bonus. Humans keep their Carrot Edition settings.

## Installation

Back up your world and config, then stop the game and server. Replace the old Dragon Edition JAR with `soldragon-1.21.1-1.2.0.jar` in the client and server `mods` directories. For singleplayer, install it once in the client. Use the same version on both sides. The network protocol changed in 1.2.0.

| Component | Version |
| --- | --- |
| Minecraft Java | 1.21.1, Java 21 |
| NeoForge | Tested on 21.1.266 |
| [Dragon Survival](https://www.curseforge.com/minecraft/mc-mods/dragons-survival) | 2.0.74 required |
| [Spice of Life: Carrot Edition](https://www.curseforge.com/minecraft/mc-mods/spice-of-life-carrot-edition) | 1.16.6 required |
| GeckoLib for Dragon Survival | Tested on 4.9.3 |

The addon hooks the two mods' internal classes, so their versions are pinned. No modpack, scripts or new world are required. No dependencies are bundled.

## Configure progression

Start a world once to generate **`config/soldragon-server.toml`**. On a dedicated server, edit the server's copy. In singleplayer, edit the instance's copy. A world-specific server config takes precedence. NeoForge syncs server settings at login. Dragon Edition sends updated rules to connected clients on a server config reload. Reopen an already open Food Book after editing settings.

The default lists are empty. Unlisted species share ordinary Carrot Edition progression and can also discover their own extra foods. Humans always use `solcarrot-server.toml`. Base hearts, death resets, food filters and game mode restrictions still come from Carrot Edition.

[Download an example with all three species](examples/soldragon-server.toml). The following smaller example gives Cave and Sea dragons different routes to +6 hearts.

```toml
overrides = [
    "dragonsurvival:cave_dragon | diet | 2, 5, 9 | 1, 2, 4 | 6",
    "dragonsurvival:sea_dragon | diet | 3, 7 | 3"
]
weights = [
    "dragonsurvival:cave_dragon | 2 | dragonsurvival:charged_coal, dragonsurvival:double_quartz",
    "dragonsurvival:cave_dragon | 4 | dragonsurvival:charged_soup"
]
```

### Species profiles

Use one quoted row per species in `overrides`. The first four fields define an independent profile. The fifth field is optional.

| Field | Meaning |
| --- | --- |
| Species ID | Full registry ID. Addon species such as `myaddon:ice_dragon` work too. |
| Counting mode | `diet` uses only eligible items in the active diet. `shared` includes ordinary qualifying foods plus the species' extra foods. |
| Targets | Positive, strictly increasing cumulative totals. Use unique food counts, or points if this species has weights. Enter any curve as a list of integers. |
| Rewards | One whole-heart reward for every step, or a comma-separated reward per step. Each value is 1–1000. One heart equals 2 HP. |
| Bonus cap | Optional maximum **additional** hearts, 1–1000. Without it, rewards must sum to at most 1000. The game and other mods can impose lower health limits. |

In the example, Cave earns 1 heart at 2 points, 2 more at 5 and 3 more at 9. The cap clips the last reward from 4 to 3. If a cap is reached early, later milestones disappear. Sea earns 3 hearts at each of 3 and 7 distinct foods. The number of targets can differ across species and from Carrot Edition.

### Discovery points

Each row in `weights` contains a listed species ID, an integer from 0 to 1,000,000 and one or more exact item IDs separated by commas. Use `*` for the species' default weight. Specific IDs take precedence. Without a default row, other qualifying foods are worth 1 point. A zero-point food still appears as a discovery. One item can cross multiple targets. All earned rewards are added together and capped.

A weight never makes an item edible or overrides a filter. Each eligible item ID scores once. Item variants with the same ID do not give extra points. Missing items contribute nothing. Check survival availability before setting the last target.

The Food Book still lists actual foods tasted. Weighted profiles use points for the progress graph, target tooltips and remaining distance. Item tooltips show the discovery value when Carrot Edition's food tooltips are enabled. The heart fraction shows the earned and attainable bonus for the current form.

### Compatibility and recovery

- [1.1.0 three-field profiles](examples/legacy-1.1.toml) still inherit Carrot Edition's reward and require the same milestone count. To choose another count, add a fourth field with the reward. NeoForge may add the new empty `weights` list on first load.
- Ordinary food history is shared by ID. The active diet filters which discoveries contribute. Off-diet ordinary foods can still enter history. Returning to human form restores the ordinary view.
- Extra discoveries remain per species and player under `soldragon:foods_v1` in Carrot Edition's attachment. The save format has not changed since 1.0.0. Points and hearts are recalculated from existing discoveries. A stricter rule, form change or diet change can reduce your current maximum health.
- Use one profile per species and one assignment per item per species. Invalid profiles, duplicate profiles or invalid weights for an identified species disable that override and log a warning. A syntactically invalid TOML file can prevent NeoForge from loading the config.
- To restore shared progression, set both lists to `[]`. Clearing the food list also clears species histories. Back up before uninstalling. Saving without Dragon Edition can discard extra discoveries.

## Build and test

Use Python 3.11+, JDK 21 on PATH and a local NeoForge 21.1.266 dedicated server with its libraries. The second argument is a directory containing the two required mods and GeckoLib.

```text
python build.py "<server directory>" "<mods directory>"
python verify.py "<server directory>" "<mods directory>"
```

The build produces `build/soldragon-1.21.1-1.2.0.jar`. The verification script creates a disposable server under `build/` from an existing EULA-accepted installation. It binds to loopback port 25589. Keep the test JARs, worlds and logs out of distributions.

See [verification notes](VERIFICATION.md) for the server suite, upgrade and separate client checks.
