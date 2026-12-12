# Venom: Symbiote Mod (Minecraft Forge 1.12.2)

A Java 8 / ForgeGradle 5.1 project for a Venom-inspired symbiote gameplay mod.

## Requirements

- JDK 17 to run Gradle (Temurin 17 recommended). The build downloads a JDK 8 toolchain automatically and the mod is compiled for Java 8.
- Minecraft Forge 1.12.2 (14.23.5.2860), MCP `stable_39`, provided by RetroFuturaGradle.
- IntelliJ IDEA or Eclipse (optional)

The build uses the MIT-licensed [GregTechCEu Buildscripts](https://github.com/GregTechCEu/Buildscripts) template
(`build.gradle`, `settings.gradle`, `dependencies.gradle`, `repositories.gradle`, wrapper). Mod settings live in `buildscript.properties`.
ForgeGradle 2.3 was dropped because Forge's maven no longer serves its `userdev` jar.

## First setup

```bash
./gradlew setupDecompWorkspace   # one-time decompile, needs ~3 GB RAM
./gradlew runClient              # launch Minecraft with the mod
./gradlew build                  # jar ends up in build/libs/
```

## Controls

| Key | Action |
|---|---|
| G | Toggle symbiote suit |
| R | Tendril area attack |
| V | Spike burst |
| B | Bite heal |
| N | Hive takeover (uses nearby sluglings; Phase 10) |
| H | Ask Venom for your bond level (Phase 3+) |
| J | Summon a loyal Venom slugling (Phase 10) |
| C | Grapple to the block you look at (Phase 2 suit) |
| H / J | Ask bond status (Phase 3) / summon slugling (Phase 10) |
| Left Ctrl | Wall climb while suited and touching a wall |

## Gameplay loop

1. Explore the Overworld; meteor craters can generate away from world spawn. Watch for rare Symbiote Slugs in dark forests, birch forests, roofed forests, swamps, and taigas at low light.
2. A slug notices players nearby and slowly crawls toward them. Let it reach you while unbonded to begin a Phase 1 Venom bond. You can also test it with `/summon venom:symbiote_slug`.
3. Right-click a Symbiote Core to release a full symbiote.
4. Right-click a full symbiote to bond with it (only when you are unbonded).
5. Bonding advances through 10 phases over time. Phase 3 unlocks the H-key bond-status answer; later phases grant night vision, strength, speed, resistance, and stronger regeneration.
6. Craft vials and a Containment Vat. Use a filled Symbiote Vial on the vat to store the symbiote, and an Empty Vial to extract it.

## Included systems

- Forge capability with phase/type/suit state, cooldowns, NBT persistence, death cloning, and packet sync
- Venom / Carnage / Anti-Venom bond types
- Suit toggle, hidden HUD (no permanent top-left readout), wall climbing, hunger cost, phase perks, and whispers
- Tendril AoE, projectile spike burst, bite heal, cooldowns
- Fire weakness and forced suit retraction
- Rare ground-dwelling Symbiote Slug with player-detection stalking AI and contact bonding
- Phase 10 slugling summons, slug-cost creature takeovers, persistent hive ownership, and a follower limit that grows every 10 minutes after Phase 10
- Meteor crater world generation, Meteor Rock, and Symbiote Core
- Containment Vat tile entity and vial storage/extraction interactions
- Recipes, language strings, block/item models, loot tables, and included PNG textures

## Known limitations — read before release

- This is a substantial starter implementation, **not a fully polished or build-verified release**. It has not been compiled against ForgeGradle in this environment.
- Tendrils and spikes now use custom directional 3D meshes and dedicated 64x32 texture atlases.
- The player suit now renders as a full third-person player-model layer with standard 64x64 skin UVs, separate Venom/Carnage/Anti-Venom textures, and correct default/slim arm proportions. First-person hand rendering is not yet replaced.
- Entity variant synchronization, advanced Carnage/Anti-Venom-specific abilities, grapple swinging, first-person suit arms, and dedicated-server multiplayer testing remain future polish tasks.
- The PNG textures are included directly in the repository. Run `python tools/generate_textures.py` (with Pillow installed) to regenerate the player suit and projectile atlases.

## GitHub

Create a repository named `venom-mod-1.12.2`, extract this ZIP, and upload the contents of the `venom-mod-1.12.2` folder. Keep `src/`, `build.gradle`, `settings.gradle`, `gradle.properties`, `README.md`, and `.gitignore`. Do not commit generated `.gradle/`, `build/`, `run/`, or IDE caches.
## Build configuration update

See `docs/BUILD_CONFIGURATION_FIXES.md` for the Gradle 7.6.4 alignment and local verification steps.


See `docs/REVIEW_FIXES.md` for the latest review fixes and build notes.

See `docs/SYMBIOTE_TYPES.md` for the seven symbiote types and their perks.
