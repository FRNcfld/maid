package com.frnc.misc.mixin.spore;

import com.Harbinger.Spore.Sitems.SporeHorseLivingArmor;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 让「活体马铠」的生命恢复效果只在服务端施加。
 * 与 {@link SporeHorseFleshArmorMixin} 同一原因: 避免客户端本地创建、永远不会被移除的 0 秒孤立效果。
 */
@Mixin(SporeHorseLivingArmor.class)
public abstract class SporeHorseLivingArmorMixin
{
    @Redirect(method = "onHorseArmorTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Mob;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z"))
    private boolean misc$serverOnlyRegeneration(Mob horse, MobEffectInstance effect)
    {
        if (horse.level().isClientSide) return false;
        return horse.addEffect(effect);
    }
}
