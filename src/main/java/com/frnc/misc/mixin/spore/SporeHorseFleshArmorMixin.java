package com.frnc.misc.mixin.spore;

import com.Harbinger.Spore.Sitems.SporeHorseFleshArmor;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 让「血肉马铠」的生命恢复效果只在服务端施加。
 *
 * <p>马铠 tick 由 Spore 的 {@code HandlerEvents#horseArmorTick} 驱动, 同样双端执行;
 * 客户端本地给马加的效果若服务端没有, 会以 0 秒状态永久残留。效果本身无屏幕表现,
 * 但道理与 {@link InfectedUpHelmetMixin} 相同, 统一改为服务端权威。
 */
@Mixin(SporeHorseFleshArmor.class)
public abstract class SporeHorseFleshArmorMixin
{
    @Redirect(method = "onHorseArmorTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Mob;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z"))
    private boolean misc$serverOnlyRegeneration(Mob horse, MobEffectInstance effect)
    {
        if (horse.level().isClientSide) return false;
        return horse.addEffect(effect);
    }
}
