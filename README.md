# Spice of Life: Dragon Edition

<img src="src/main/resources/soldragon.png" width="128" height="128" alt="Three dragon heads on a rising chart">

By KyuuriDrago · [MIT License](LICENSE)

A standalone NeoForge compatibility addon for Dragon Survival and Spice of Life: Carrot Edition. It adds the foods a dragon can eat because of its species to Carrot Edition’s food counter, Food Book and tooltips.

## Installation

Install the same Dragon Edition JAR on the client and the dedicated server. For singleplayer, install it once in the client’s mods directory. Keep both original mods and their required dependencies installed. No modpack, scripts, new world or separate configuration are required.

| Component | Tested version |
| --- | --- |
| Minecraft Java | 1.21.1 |
| Java | 21 |
| NeoForge | 21.1.266 |
| Dragon Survival | 2.0.74 |
| Spice of Life: Carrot Edition | 1.16.6 |
| GeckoLib | 4.9.3 |

The addon pins the two mod versions because it hooks their internal code. Its mod ID is `soldragon`. Only install the release JAR. Never install a test harness in a playable instance.

## How progression works

- Normal foods continue to use Carrot Edition’s shared player history. They can count once per item ID across all forms.
- Extra foods come from Dragon Survival’s loaded diet for the current species. They use that diet’s nutrition and respect Carrot Edition’s minimum hunger, whitelist and blacklist. The addon gives no item new edible properties.
- Example — coal can count once while you are a cave dragon. Reverting to human removes its contribution to your milestones. Return to cave form to recover that credit. This can change maximum health, so check your health after transforming.
- Dragon-only credit stays separate for each player and species. An item present in more than one species diet can be discovered independently if it is an extra food. Only the active species contributes.
- Milestones, health modifiers, survival restrictions, death resets and the food reset command remain under Carrot Edition’s control. Clearing the food list also clears all species histories.
- Dragon Edition does not change dietary penalties. Eligibility for progression does not guarantee safe consumption or survival availability.

## Milestones

Version 1.0.0 uses the shared Carrot Edition thresholds. The number of available foods varies by species and installed content. Choose a final threshold within the smallest diet if you want all species to reach it without eating off-diet foods. This addon ships no changes to milestone settings.

## Saves and updates

The `soldragon:foods_v1` compound in the existing player food attachment stores item IDs by species. It travels with Carrot Edition’s normal save and sync data. A data reload rechecks the active diet. Removed diet entries stop contributing, and can count again if restored.

Existing human progress is retained. Old entries do not identify which species ate them, so eat any previously uncounted dragon foods again after installation. No retroactive credit is inferred.

Back up your world before changing mods. To roll back, stop the game and server and remove Dragon Edition on both sides. Carrot Edition recalculates its own bonuses on login. Saving without the addon can drop extra history. Restore a matching backup to recover it.

## Building and verification

Use Python 3.11 or newer, JDK 21 on PATH and an installed NeoForge 21.1.266 dedicated server with its libraries. The second argument is a directory containing the two original mod JARs and GeckoLib. No third-party code or game assets are bundled.

```text
python build.py "<server directory>" "<mods directory>"
python verify.py "<server directory>" "<mods directory>"
```

The build produces `build/soldragon-1.21.1-1.0.0.jar`. The verification script creates a fresh loopback server under `build/` using an existing EULA-accepted installation. It needs TCP port 25589 free. It copies libraries and creates two synthetic non-operator players. Expect a first run and a restart. Disposable files and logs stay under the generated test directory. Keep them out of source archives.

The integration checks use default milestone settings. They post item-use completion events for each diet entry and exercise actual item-use completion for coal. They also check duplicate entries, player isolation, transformations, health modifiers, normal foods, respawn and reconnect after restart. For a client check, open the Food Book as human, transform into a cave dragon, eat coal, and verify its entry and tooltip before and after reverting.

## Upstream projects

- [Spice of Life: Carrot Edition](https://www.curseforge.com/minecraft/mc-mods/spice-of-life-carrot-edition)
- [Dragon Survival](https://www.curseforge.com/minecraft/mc-mods/dragons-survival)

This is an independent compatibility addon. No upstream JARs are included.
