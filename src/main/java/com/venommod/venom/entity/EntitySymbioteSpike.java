package com.venommod.venom.entity;

import com.venommod.venom.config.VenomConfig;
import com.venommod.venom.logic.ThrallHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

public class EntitySymbioteSpike extends EntityThrowable {
    public EntitySymbioteSpike(World world) { super(world); }
    public EntitySymbioteSpike(World world, EntityLivingBase thrower) { super(world, thrower); }

    @Override
    protected void onImpact(RayTraceResult hit) {
        if (world.isRemote) return;
        if (hit.entityHit instanceof EntityLivingBase && hit.entityHit != getThrower()
                && !ThrallHelper.isHiveMember(hit.entityHit)) {
            hit.entityHit.attackEntityFrom(DamageSource.causeThrownDamage(this, getThrower()),
                    (float) VenomConfig.abilities.spikeDamage);
        }
        setDead();
    }
}
