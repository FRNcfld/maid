package com.frnc.misc.mixin.spore;

import com.Harbinger.Spore.Sentities.Projectile.AdaptableProjectile;
import com.frnc.misc.mechanics.spore.ProjectileOwnerGuard;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 Spore 的可适应投射物 ({@code spore:spit} / 酸液等) 在 owner 不是生物时命中实体崩溃的问题。
 *
 * <p>原版 {@code AdaptableProjectile#onHitEntity} 在服务端分支里直接执行
 * {@code level().damageSources().mobProjectile(this, (LivingEntity) this.getOwner())}；
 * 一旦投射物是由非生物实体（或第三方模组用非生物 owner 生成）发出的，这里就会抛
 * {@code ClassCastException}，把 tick 线程打崩。
 *
 * <p>守卫逻辑统一收敛到 {@link ProjectileOwnerGuard}：
 * <ul>
 *   <li>owner 为 {@code null} 时**放行**（客户端本来就不同步 owner；
 *       旧实现在服务端会把 owner 已注销的合法投射物一起 {@code discard()}，属误伤）；</li>
 *   <li>owner 是生物时放行；</li>
 *   <li>owner 存在但不是生物时取消本次命中；服务端额外 {@code discard()} 该投射物，
 *       客户端只取消不清除实体，避免客户端与服务端的存活状态不一致。</li>
 * </ul>
 *
 * <p>2026-12-07 起客户端也会执行本守卫：当天的 {@code StingerProjectile} 同类崩溃
 * 就发生在客户端 Render thread 的 {@code ClientLevel.tickEntities} 里，
 * 旧的 {@code if (level().isClientSide) return;} 让客户端完全没被保护。
 *
 * <p>方法名同时列出 named 与 SRG：目标方法是覆写 MC {@code Projectile#onHitEntity} 的方法，
 * 生产环境名称为 {@code m_5790_}（见崩溃栈），开发环境为 {@code onHitEntity}；
 * 这里用 {@code remap = false} 直接按字面名匹配，不依赖 refmap。
 */
@Mixin(AdaptableProjectile.class)
public abstract class AdaptableProjectileGuardMixin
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
