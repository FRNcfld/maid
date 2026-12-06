package com.frnc.misc.mixin.spore;

import com.Harbinger.Spore.Sitems.UpgradedInfectedExoskeleton;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 让「活体护腿[重构]」({@code spore:inf_up_pants}) 的跳跃提升只在服务端施加。
 *
 * <p>与 {@link InfectedUpHelmetMixin} 同一原因: 盔甲 tick 双端执行, 客户端本地创建的效果
 * 在服务端没有对应实例时不会收到移除包, 会以 0 秒状态永久残留。
 * 跳跃提升虽然没有屏幕频闪, 但同样不应在客户端产生孤立实例。
 */
@Mixin(UpgradedInfectedExoskeleton.InfectedUpPants.class)
public abstract class InfectedUpPantsMixin
{
    @Redirect(method = "onArmorTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z"))
    private boolean misc$serverOnlyJump(Player player, MobEffectInstance effect)
    {
        if (player.level().isClientSide) return false;
        return player.addEffect(effect);
    }
}
