package com.frnc.misc.mixin.spore;

import com.Harbinger.Spore.Sitems.UpgradedInfectedExoskeleton;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 让 {@link UpgradedInfectedExoskeleton#geteffect} 施加的菌群共生只在服务端执行。
 * 与 {@link InfectedExoskeletonMixin} 同一原因: 避免客户端本地创建、永远不会被移除的 0 秒孤立效果。
 */
@Mixin(UpgradedInfectedExoskeleton.class)
public abstract class UpgradedInfectedExoskeletonMixin
{
    @Redirect(method = "geteffect", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z"))
    private boolean misc$serverOnlySymbiosis(LivingEntity entity, MobEffectInstance effect)
    {
        if (entity.level().isClientSide) return false;
        return entity.addEffect(effect);
    }
}
