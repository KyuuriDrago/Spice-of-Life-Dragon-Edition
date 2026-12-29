# Dragon Edition 1.1.0 verification

Tested on 29 December 2026 using Minecraft 1.21.1, Java 21, NeoForge 21.1.266, Dragon Survival 2.0.74, GeckoLib 4.9.3 and Carrot Edition 1.16.6.

The SHA-256 digest of the Dragon Edition JAR in the server and client runs was `128b03bdcfb6be30d424507aea7d8edceee75f572a37343f58e3055c3f855cf0`.

## Dedicated server

Two synthetic non-operator players used separate embedded connections. The minimal server ran the original mods, GeckoLib, Dragon Edition and a test harness. A disposable pack copy used the pack's server mods, configs, scripts and data with backups disabled. Neither test touched an existing player save.

| Environment | Species | Mode | Diet entries | Thresholds |
| --- | --- | --- | ---: | --- |
| Minimal | Cave | diet | 13 | 2, 4, 6, 8, 10 |
| Minimal | Forest | shared | 23 | 1, 3, 7, 11, 17 |
| Minimal | Sea | diet | 10 | 1, 2, 4, 6, 9 |
| Pack | Cave | diet | 15 | 2, 4, 6, 8, 10 |
| Pack | Forest | diet | 81 | 5, 10, 15, 20, 25 |
| Pack | Sea | diet | 22 | 3, 6, 9, 12, 15 |

For each diet the harness sent two item-use completion events per entry. After each entry it checked the counter, duplicate handling, next threshold, remaining foods, milestones achieved, completion and the actual Carrot Edition health modifier. Each species reached +20 HP. Coal also passed actual item-use completion. Frozen Raw Fish counted even when another event listener emptied the stack.

Humans retained 41 qualifying foods in the minimal install and 429 in the pack. Full human history contributed zero to a cave dragon in diet mode. Switching back restored the human count and modifier. Save round-trip, clearing history, player isolation, switching species and respawn passed. The minimal server also passed restart, reconnect and fallback after removing the configuration. The parser tests covered addon IDs, duplicate species, invalid modes, malformed integers and non-increasing thresholds.

## Client

A separate offline singleplayer test inspected Carrot Edition's Food Book, graph, config page and tooltip handler. The human list contained 41 items and no coal tooltip. The cave list contained 13 items and no apple tooltip. After coal and charcoal the graph showed the previous milestone at 2 and the next at 4. It completed at 10 and stayed complete through 13. Reverting restored the human list and apple discovery.

A separate client joined a whitelisted, loopback-only dedicated server using a dummy profile. For a simulated cave form on the client the server supplied a first threshold of 3 instead of the local value of 2. Editing the server config changed that threshold to 1 without reconnecting. Replacing the list with only two thresholds caused a warning and restored the shared first milestone of 5.

## Scope

These tests verify credit and progress. They do not establish that every item can be obtained or consumed safely in survival. The pack logged unrelated data-loading errors and a lingering worker after saving. GeckoLib logged animation parsing errors in the client. The included verification script reproduces the minimal dedicated server tests. The client and larger pack checks used separate local harnesses.
