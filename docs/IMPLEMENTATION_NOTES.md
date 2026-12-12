# Implementation notes

## Package layout

- `capability/`: bond data and Forge capability registration/storage.
- `network/`: client/server messages for state sync and key actions.
- `init/`: Forge item, block, model, and entity registration.
- `item/`, `block/`, `tile/`: gameplay objects and the vial storage block.
- `world/`: meteor crater generator.
- `logic/`: bonding progression, weaknesses, abilities, thralls, hive effects.
- `client/`: keybinds, HUD, wall-climb client control, basic renderers.

## Server authority

Gameplay-changing key actions are sent to the server and executed there. The player capability is stored server-side and synchronized to the owning client. The client HUD reads the synchronized capability.

## Future polish priorities

1. Run `setupDecompWorkspace` and `build` with JDK 8; fix any ForgeGradle mapping/compiler issues.
2. Add proper projectile render meshes and player armor render layer with matching UV textures.
3. Synchronize symbiote entity variant using `DataParameter`.
4. Add a dedicated server test and balance cooldowns/damage.
5. Add sound/particle polish and multiplayer validation for thrall ownership.


## Rendering polish pass

- `ModelSymbioteProjectile` builds 3D shaft, point, ridge, and barb geometry.
- `RenderSymbioteProjectile` interpolates projectile yaw/pitch and aligns the model's forward axis with its flight direction.
- `RenderTendril` and `RenderSpike` select their own 64x32 texture atlases.
- `ModelSymbioteSuit` extends the 1.12.2 `ModelPlayer`, so the head, torso, arms, legs, and skin outer layers animate with the player model.
- `LayerSymbioteSuit` selects the texture from the player's symbiote type.
- `ClientProxy` installs the layer on both the default and slim player renderers.
- `tools/generate_textures.py` generates the 64x64 player skin atlases and 64x32 projectile atlases.

The suit is rendered over the complete player in third person. The first-person hand renderer is still vanilla, and visual balancing in an actual Forge client is still required.
