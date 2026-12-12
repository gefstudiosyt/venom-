# Symbiote types

| Type | Obtained | Perk (Phase 2+) | Weakness |
|---|---|---|---|
| Venom | default | - | fire, loud sounds |
| Carnage | 5% of meteor cores | - | fire, loud sounds |
| Anti-Venom | 2% of cores, Anti-Venom Serum | - | fire, loud sounds |
| Azure | rare mutation | Water Breathing | fire damage x0.7 (resists) |
| Verdant | rare mutation | Regeneration under open sky by day | fire damage x1.4 |
| Volt | rare mutation | Speed; Haste while suited | water retracts the suit |
| Phantom | rare mutation | Invisible while sneaking suited (Phase 3) | loud-sound radius x2 |

Rare mutations share `meteor.rareMutationChance` (10% by default); the type is picked evenly.
Creative tab has a vial for every type (hover to see the type). Right-click a vial to bond.

Skins: `python tools/generate_textures.py` regenerates all suit skins (64x64 player atlas with lit, domed plates and glowing grooves; transparent
outer ridges), entity skins and the logo. To add a type: add an enum entry in `SymbioteType`,
a palette line in `TYPES` in the generator, then run the script.
