# Dragon Edition 1.2.0 verification

Tested on 29 December 2026 using Minecraft 1.21.1, Java 21, NeoForge 21.1.266, Dragon Survival 2.0.74, GeckoLib 4.9.3 and Carrot Edition 1.16.6.

The SHA-256 digest of the Dragon Edition JAR in the server, upgrade and client runs was `d34ce53cb71f988c9f9b9be18e576a37c37bf1d475deb3a3a18851a96c289a18`.

## Dedicated server

Run `verify.py` as described in the README. Two synthetic non-operator players used separate embedded connections on a disposable loopback server. The minimal install contained 41 qualifying human foods and 13 Cave, 23 Forest and 10 Sea diet entries. All seven starts passed.

| Test | Result |
| --- | --- |
| Three-field profiles | Tested every diet entry twice, including an event whose stack was emptied by another listener. Verified counts, actual health modifier, next target, completion, normal food history, player isolation, respawn and save round-trip. Coal also passed actual item use. |
| Restart | Retained ordinary and species-only discoveries across a reconnect. |
| Defaults | Removing the config restored shared progression and generated empty lists. |
| Independent profiles | Cave crossed three milestones in one discovery, gained exactly 6 hearts with a clipped final step and gained zero on repeat. Forest counted a shared apple with a custom weight. Sea counted a zero-point discovery plus ordinary and extra weighted foods. Switching back to human restored the original progression. |
| Weighted restart | Reconstructed two discoveries, 9 points and 6 earned hearts. |
| Thirty milestones | A test diet with 3 points per discovery and targets 7 through 36 reached +60 HP on its twelfth item. The thirteenth gave no further health. Carrot Edition retained five human milestones. |
| Example | All three species reached +10 hearts using the included example on the minimal installation. |

Parser checks covered addon IDs, invalid IDs, duplicates, zero and negative values, bad modes, malformed numbers, reward length, capped rewards, wildcard defaults, orphan weights and non-increasing thresholds.

## Upgrade

A separate disposable world was created and saved by the actual 1.1.0 JAR with the original test harness. The 1.2.0 JAR reopened the same world with its three-field profiles. Both players retained their food histories. Reopening under extended rules applied weights to the existing discoveries.

## Food Book and live sync

A separate Minecraft client using a dummy profile joined a whitelisted loopback server. The test-only [client probe](test-client/BookCheck.java) simulated a complete Cave form locally and inspected the Food Book's actual labels, tooltips and item counts. It requires a disposable client directory with a `.test-book` marker, English language and default Carrot client settings. It is separate from the dedicated server suite.

1. Start with the weighted server profile in `verify.py`. The client showed 0/41 human foods and 0/10 bonus hearts. After coal, Cave showed 1/13 foods, 1 point, 20 possible points and 0/6 hearts. After charcoal, it showed 2/13 foods, 9 points and 6/6 hearts. The tooltip for charcoal showed 8 points. Off-diet apple had no point tooltip.
2. On the probe's `ready` marker, change the server profile to `dragonsurvival:cave_dragon | diet | 3,4,8 | 1,3,2 | 5` and replace the weights with `dragonsurvival:cave_dragon | 3 | minecraft:coal`. Without reconnecting, the client showed 3 points for coal, 1/5 hearts, targets 3 and 4, and rewards of 1 and 3. Returning to human restored the original food and heart counts. The probe wrote `passed`.

## Scope

These checks establish progression behavior with the pinned mods. They do not prove survival availability, balance, or compatibility with every other mod. No existing player world or live modpack was used for the 1.2.0 runtime tests.
