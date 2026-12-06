package com.frnc.misc.mixin.spore;

import com.Harbinger.Spore.Sitems.InfectedExoskeleton;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 让 {@link InfectedExoskeleton#geteffect} 施加的菌群共生只在服务端执行。
 *
 * <p>原因与 {@link InfectedUpHelmetMixin} 相同: 盔甲 tick 在客户端与服务端都会运行,
 * 而原版客户端不会自行移除到期效果; 客户端本地创建的效果一旦服务端没有对应实例,
 * 就会永久停留在 {@code duration == 0}。菌群共生带有 MAX_HEALTH +6 等属性修饰符,
 * 虽然属性由服务端同步, 但客户端残留的 0 秒实例没有意义且会污染效果列表。
 *
 * <p>{@code addEffect} 是 MC 方法, 交给 refmap 自动映射; {@code geteffect} 是 Spore 自己的方法,
 * 生产环境不改名, 故保持默认 remap。
 */
@Mixin(InfectedExoskeleton.class)
public abstract class InfectedExoskeletonMixin
{
    @Redirect(method = "geteffect", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z"))
    private boolean misc$serverOnlySymbiosis(LivingEntity entity, MobEffectInstance effect)
    {
        if (entity.level().isClientSide) return false;
        return entity.addEffect(effect);
    }
}
