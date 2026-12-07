package com.frnc.misc.mixin.spore;

import com.Harbinger.Spore.Sentities.Projectile.HarpoonProjectile;
import com.frnc.misc.mechanics.spore.ProjectileOwnerGuard;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 Spore 的鱼叉 ({@code spore:harpoon}) 在 owner 不是生物时命中实体崩溃的问题。
 *
 * <p>{@code HarpoonProjectile#onHitEntity} 同样存在无保护的
 * {@code (LivingEntity) this.getOwner()}，守卫逻辑见 {@link ProjectileOwnerGuard}。
 */
@Mixin(HarpoonProjectile.class)
public abstract class HarpoonProjectileGuardMixin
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
