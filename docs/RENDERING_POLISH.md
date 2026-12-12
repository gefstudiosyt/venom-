# Rendering polish added

## Projectile meshes

`RenderTendril` and `RenderSpike` now inherit from `RenderSymbioteProjectile`. The shared renderer interpolates yaw and pitch, rotates the model to face the projectile's actual velocity, binds the correct mod texture, and draws a 3D mesh. The tendril mesh has hooked barbs; the spike mesh has a layered spear tip and side fins.

## Full player suit

`LayerSymbioteSuit` is registered on both player skin renderers. It uses `ModelPlayer` geometry to cover the head, body, arms, and legs and reuses the active player pose so animations, sneaking, and held-arm poses stay aligned. Separate `default` and `slim` instances account for Steve/Alex arm widths. The player capability selects Venom, Carnage, or Anti-Venom texture.

The textures use the standard 64x64 player skin UV layout. Regenerate the suit/projectile textures with:

```bash
python -m pip install Pillow
python tools/generate_textures.py
```

## In-game validation

1. Launch the client with JDK 8 and Forge 1.12.2-14.23.5.2860.
2. Bond with a symbiote and press G to toggle the suit.
3. View the player from third person and check head, torso, limbs, sneaking, walking, and held-item poses.
4. Test with both `default` and `slim` player skins.
5. Press R and V to inspect the tendril and spike meshes from different angles and while moving.
6. Check all three suit variants.

This pass has been source-reviewed and the generated PNG dimensions/resource paths checked, but it has not been compiled or rendered in a live Forge client in this environment. First-person hands and final in-game scale/UV tuning are still open polish items.
