package com.frnc.misc.mixin.spore;

import com.Harbinger.Spore.Sentities.Projectile.StingerProjectile;
import com.frnc.misc.mechanics.spore.ProjectileOwnerGuard;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 Spore 的刺 ({@code spore:stinger}) 在 owner 不是生物时命中实体崩溃的问题。
 *
 * <p>2026-12-07 11:07 的实际崩溃：
 * {@code ClassCastException: StingerProjectile cannot be cast to LivingEntity}，
 * 抛出点是 {@code StingerProjectile.java:68} 的
 * {@code damageSources().thrown(this, (LivingEntity) this.getOwner())}。
 * 崩点在客户端 Render thread 的 {@code ClientLevel.tickEntities} 里 —— 即玩家还在世界里正常游玩时，
 * 崩溃后 MC 的紧急保存才把各维度落盘，所以日志里"Stopping server / All chunks are saved"在崩溃之后。
 *
 * <p>守卫逻辑见 {@link ProjectileOwnerGuard}。方法名同时列出 SRG 与 named：
 * 目标是模组类里覆写 MC 的方法，生产环境名为 {@code m_5790_}，开发环境为 {@code onHitEntity}，
 * 故用 {@code remap = false} 直接按字面名匹配，不依赖 refmap。
 */
@Mixin(StingerProjectile.class)
public abstract class StingerProjectileGuardMixin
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
