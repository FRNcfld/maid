package com.frnc.misc.mixin.spore;

import com.Harbinger.Spore.Sentities.Projectile.BileProjectile;
import com.frnc.misc.mechanics.spore.ProjectileOwnerGuard;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 Spore 的胆汁弹 ({@code spore:bile}) 在 owner 不是生物时命中实体崩溃的问题。
 *
 * <p>与 {@link StingerProjectileGuardMixin} 同源：{@code BileProjectile#onHitEntity}
 * 同样直接 {@code (LivingEntity) this.getOwner()}，无类型判断。
 * 守卫逻辑见 {@link ProjectileOwnerGuard}。
 */
@Mixin(BileProjectile.class)
public abstract class BileProjectileGuardMixin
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
