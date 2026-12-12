package com.venommod.venom.client.model;

import net.minecraft.client.model.ModelPlayer;

/**
 * A complete player-shaped symbiote shell. ModelPlayer supplies the correct
 * head/body/limb pivots and the extra skin layers; smallArms preserves Alex's
 * slimmer arm proportions.
 */
public class ModelSymbioteSuit extends ModelPlayer {
    public ModelSymbioteSuit(boolean smallArms) {
        // A little inflation keeps the symbiote shell just outside the player's skin.
        super(0.075F, smallArms);
    }
}
