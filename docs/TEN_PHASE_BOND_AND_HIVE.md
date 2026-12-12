# Ten-phase bond and hive system

## Bond progression

Phase 0 means unbonded. A new bond starts at Phase 1. Default thresholds are:

| Phase | Bond ticks | Approx. active play time |
|---:|---:|---:|
| 1 | 0 | Bond begins |
| 2 | 12,000 | 10 minutes |
| 3 | 36,000 | 30 minutes |
| 4 | 48,000 | 40 minutes |
| 5 | 60,000 | 50 minutes |
| 6 | 72,000 | 60 minutes |
| 7 | 84,000 | 70 minutes |
| 8 | 96,000 | 80 minutes |
| 9 | 108,000 | 90 minutes |
| 10 | 120,000 | 100 minutes |

These values can be changed in the `venom` configuration. Phase milestones grant progressive passive effects:
night vision at Phase 2, healing at Phase 3, Strength at Phase 4, Speed at Phase 6,
Resistance at Phase 8, and Regeneration at Phase 10.

The permanent top-left bond HUD has been removed. At Phase 3, press **H** to ask Venom
for the current bond level and time remaining until the next evolution.

## Phase 10 hive

Press **J** to summon a small Venom slugling. Sluglings follow their owner and attack
the creature their owner most recently attacked. Summoning is limited by the current
hive capacity.

Press **N** while the suit is active to attempt to take over the nearest suitable
creature within 8 blocks. Larger creatures require more sluglings: one nearby slugling
per 10 maximum health points, rounded up. The required sluglings must be close to the
target; they merge into the creature when the takeover succeeds. Converted creatures
follow their owner, defend them, and are included in the hive follower count.

The hive starts with 3 follower slots at Phase 10. It gains one additional slot every
12,000 bond ticks (10 minutes) after Phase 10, up to 8 by default. The interval and
maximum can be adjusted in the `venom` configuration. Follower count is saved in the
player capability. It decreases when a slugling or controlled creature dies, or when
a converted creature's configured thrall duration expires.

## Controls

- **H** — ask the symbiote for bond status (Phase 3+)
- **J** — summon a Venom slugling (Phase 10)
- **N** — command a creature takeover using enough nearby sluglings (Phase 10; suit active)
