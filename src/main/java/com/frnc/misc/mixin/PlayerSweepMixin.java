package com.frnc.misc.mixin;

import com.frnc.misc.mechanics.sweep.SweepEnchantmentTracker;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 横扫之刃 + 剑风 (l2complements:wind_sweep) 的联动:
 * 两者同时存在于主手武器时, 本次攻击额外命中的其他目标也会执行主手武器附魔的
 * {@code doPostAttack} 效果, 与主目标受到的武器附魔命中效果一致。
 *
 * <p>原版 {@code Player.attack} 只在主目标上调用 {@code EnchantmentHelper.doPostDamageEffects},
 * 横扫循环里的额外目标只执行 {@code hurt}, 因此默认不会吃到诅咒之刃/撕裂之刃等命中效果。
 * Apotheosis 武器词条 (例如 Thunderstruck) 的额外周围伤害使用 {@code MOB_ATTACK},
 * 同样不会继承主目标附魔的命中效果。
 *
 * <p>不能在横扫循环的 {@code LivingEntity.hurt} 调用处再挂一个 {@code @Redirect}:
 * ApothicAttributes 的 {@code PlayerMixin} 已在该调用点重定向以处理辅助伤害击杀。
 * 因此这里只在 {@code Player.attack} 的首尾维护攻击上下文, 由
 * {@link SweepEnchantmentTracker} 从 {@code LivingHurtEvent} 收集额外目标, 攻击结束时补上
 * 主手武器附魔的 {@code doPostAttack}。
 */
@Mixin(Player.class)
public abstract class PlayerSweepMixin
{
    @Inject(method = "attack", at = @At("HEAD"))
    private void misc$beginSweepEnchantTracking(Entity target, CallbackInfo ci)
    {
        SweepEnchantmentTracker.beginAttack((Player) (Object) this, target);
    }

    @Inject(method = "attack", at = @At("RETURN"))
    private void misc$finishSweepEnchantTracking(CallbackInfo ci)
    {
        SweepEnchantmentTracker.endAttack();
    }
}
