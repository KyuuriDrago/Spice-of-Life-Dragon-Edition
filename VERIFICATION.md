# Dragon Edition 1.0.0 verification

Tested on 29 December 2026 with Java 21, Minecraft 1.21.1, NeoForge 21.1.266, Dragon Survival 2.0.74, GeckoLib 4.9.3 and Carrot Edition 1.16.6.

The updated JAR has SHA-256 `e44d6dd685daeb11d80bbb9bfac5c1dc1c9240e08ceccf27acb27ffb1d7da786`. Only `soldragon.png` changed in the archive. The previous MIT release JAR had SHA-256 `86aac6680b104528dca7d2cb221228e2990b9fae8bc31303287f108e153f8250`. Its gameplay classes match the tested build byte for byte. The minimal server test and restart passed again with the MIT build before final whitespace normalization. The original test build had SHA-256 `22d268bb2a8d63b4d96de9b2ad9bca79f468b353039ea2d754580c546c8f440c`.

## Dedicated server

Two synthetic, non-operator players used separate embedded connections. The minimal server included just the required mods, Dragon Edition and the test harness. A second disposable server used a copy of the pack's server mods, configs, scripts and data with backups disabled. Both used the default Carrot Edition milestones.

| Environment | Human before and after | Cave before → after | Forest before → after | Sea before → after |
|---|---:|---:|---:|---:|
| Standalone | 41 | 0 → 13 | 12 → 23 | 4 → 10 |
| Akashic Horizons | 429 | 0 → 15 | 49 → 81 | 16 → 22 |

The dragon columns count entries within that species’ diet, not the total number of entries in the Food Book. The pack has 53 newly qualifying items across the three diets. One existing food occurs in two diets.

- Each default stack in each diet went through the NeoForge use-finish event twice. Each unique ID incremented progress once, including Frozen Raw Fish when another listener emptied the event stack.
- Coal also went through actual item-use completion. It restored one hunger point and increased progress from one to two for the cave dragon. The human control received no coal credit.
- The fifth qualifying food gave a +4 HP Carrot Edition modifier. All milestone counts matched the existing thresholds. Switching back to human removed species-only credit and recalculated health. Switching back to dragon restored the credit.
- Save round-trip, clearing history, player isolation, switching species and respawn passed. The minimal server also passed a second process launch with both players reconnecting.
- The full pack had unrelated data-loading errors and a lingering worker after saving. The test stopped that disposable JVM after all dimensions were saved.

## Client

A separate offline NeoForge client loaded the minimal world in singleplayer. The test inspected Carrot Edition's actual Food Book data model and tooltip handler. The human list contained 41 items and no coal tooltip. The cave list contained 54 items. Coal changed from uneaten to eaten, and reverting restored 41 items with no coal tooltip. GeckoLib logged animation parsing errors unrelated to these checks.

These checks do not certify every item’s survival acquisition, every item’s full use animation, or two physical clients connected over a network. The client test used an isolated local harness. The included verify.py reproduces the minimal dedicated server tests.
