# Symbiote Slug

The Symbiote Slug is a small, ground-level encounter separate from the full-size Symbiote.

## In-game behavior

- It can spawn rarely in Forest, Birch Forest, Roofed Forest, Swampland, and Taiga biomes when normal hostile-mob light checks allow spawning.
- It notices non-creative, non-spectator players within 10 blocks.
- It slowly navigates toward the player and gives up when the player gets more than 15 blocks away.
- When it reaches an unbonded player, it disappears and starts the existing Phase 1 Venom bond, with the capability state sent to the client.
- It has 6 health and awards 2 experience points.

For a quick test, use `/summon venom:symbiote_slug` in a world with cheats enabled. Natural spawns are intentionally uncommon.

## Implementation

`EntitySymbioteSlug` contains the server-side stalking/latching AI. `ModEntities` registers its entity ID and natural spawn biomes. `ClientProxy` registers `RenderSymbioteSlug`, which uses `ModelSymbioteSlug` and `textures/entity/symbiote_slug.png`.
