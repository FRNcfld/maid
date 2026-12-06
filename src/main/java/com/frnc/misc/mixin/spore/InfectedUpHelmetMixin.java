package com.frnc.misc.mixin.spore;

import com.Harbinger.Spore.Sitems.UpgradedInfectedExoskeleton;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复「活体头盔[重构]」({@code spore:inf_up_helmet}) 给予的夜视/水下呼吸有时卡在 0 秒并持续频闪。
 *
 * <p>原版 {@code InfectedUpHelmet#onArmorTick} 每 10 tick 在玩家蹲下时给 600 tick 夜视
 * (每 20 tick 在水下给 200 tick 水下呼吸)。Forge 的 {@code Inventory#tick()} 在客户端与服务端
 * 都会执行, 因此客户端也会在本地 {@code addEffect}。
 *
 * <p>问题在于: 原版客户端<strong>不会自行移除到期效果</strong> —— {@code LivingEntity#tickEffects}
 * 只在服务端真正删除效果并下发移除包, 客户端只是在本地倒计时。当客户端与服务端对"是否蹲下"
 * 在 {@code tickCount % 10 == 0} 这个关键 tick 上短暂不一致 (短促蹲下、网络延迟, 服务端通过
 * 姿态/数据包判定, 客户端用即时输入) 时, 服务端可能从未施加该效果, 于是客户端留下一个
 * {@code duration == 0} 的孤立实例, 没有任何移除包会到达; 而 {@code GameRenderer#getNightVisionScale}
 * 在该效果 {@code endsWithin(200)} 时按正弦计算亮度, 会每帧变化 → 表现为"倒计时卡在 0:00、画面频闪"。
 *
 * <p>修复: 把 {@code onArmorTick} 里的两处 {@code Player#addEffect} 改为只在服务端执行。
 * 客户端不再自行创建效果, 一律通过服务端的同步包获得, 到期的移除包也就必然送达。
 *
 * <p>反射目标说明: {@code addEffect} 是 MC 方法, 由 refmap 自动映射 (与 spore 包下其他 Mixin 的
 * {@code getItemBySlot} 同一机制); {@code onArmorTick} 是 Forge {@code IForgeItem} 的方法,
 * 在生产环境不改名, 因此整体保持默认 remap。
 */
@Mixin(UpgradedInfectedExoskeleton.InfectedUpHelmet.class)
public abstract class InfectedUpHelmetMixin
{
    @Redirect(method = "onArmorTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z"))
    private boolean misc$serverOnlyEffects(Player player, MobEffectInstance effect)
    {
        if (player.level().isClientSide) return false;
        return player.addEffect(effect);
    }
}
