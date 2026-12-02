package com.grinandrij80blip.manik;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** A thrown bundle of hay: flies like a snowball and runs the hay joke on the player it hits. */
public class HayProjectile extends ThrowableItemProjectile {
    public HayProjectile(EntityType<? extends HayProjectile> type, Level level) {
        super(type, level);
    }

    public HayProjectile(Level level, LivingEntity owner, ItemStack stack) {
        super(ManikEntities.HAY_PROJECTILE.get(), owner, level, stack);
    }

    @Override
    protected Item getDefaultItem() {
        return ManikItems.HAY.get();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!this.level().isClientSide() && result.getEntity() instanceof ServerPlayer hit
                && this.getOwner() instanceof ServerPlayer thrower && hit != thrower) {
            ExtraManiacs.hayHit(thrower, hit);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide()) this.discard();
    }
}
