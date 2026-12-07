package com.frnc.misc.mixin.spore;

import com.Harbinger.Spore.Sentities.Projectile.SyringeProjectile;
import com.frnc.misc.mechanics.spore.ProjectileOwnerGuard;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 Spore 的注射器弹 ({@code spore:syringe}) 在 owner 不是生物时命中实体崩溃的问题。
 *
 * <p>注意 {@code SyringeProjectile} 的构造器用的 EntityType 是 {@code Sentities.STINGER}，
 * 与 {@link StingerProjectileGuardMixin} 是两个独立类，需要各自挂守卫。
 * 守卫逻辑见 {@link ProjectileOwnerGuard}。
 */
@Mixin(SyringeProjectile.class)
public abstract class SyringeProjectileGuardMixin
{
    @Inject(
            method = {"m_5790_", "onHitEntity"},
            remap = false,
            at = @At("HEAD"),
            cancellable = true
    )
    private void misc$guardBadOwner(EntityHitResult result, CallbackInfo ci)
    {
        if (ProjectileOwnerGuard.blockBadOwner((Projectile) (Object) this))
        {
            ci.cancel();
        }
    }
}
