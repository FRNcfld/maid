package com.frnc.misc.mixin.l2hostility;

import dev.xkmc.l2hostility.content.item.curio.misc.DivinityCross;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修改 L2Hostility「神圣十字」({@code l2hostility:divinity_cross}) 的净化豁免范围:
 * 原版只保留 <strong>1 级</strong>正面效果 ({@code isBeneficial() && amplifier == 0}),
 * 这里改为<strong>所有等级的正面效果都不被净化清除</strong>。
 *
 * <p>调用链: l2complements 的 {@code CleanseEffect.clearOnEntity} 逐个移除效果, 但对
 * {@code MagicEventHandler.isSkill(effect, entity)} 为 true 的效果跳过; {@code isSkill}
 * 最后会通过 {@code CurioCompat.testEffect} 询问佩戴的 {@code EffectValidItem} 饰品
 * (即本类目标 {@link DivinityCross#isEffectValid})。因此在 HEAD 处对所有正面效果返回 true,
 * 等价于"不会清除正面效果"; 负面/中性效果仍走原逻辑 (返回 false), 照常被净化。
 *
 * <p>注意同一判定还用于 {@code MobEffectEvent.Applicable/Added} 与 {@code ForceAddEffectEvent}:
 * 净化生效期间, 新施加的正面效果同样会被放行, 语义与"不清除正面效果"一致。
 *
 * <p>{@code DivinityCross} 是第三方模组类, 运行时不做混淆重映射, 故 {@code remap = false}。
 * 该类同时承接 tooltip、{@code appendHoverText} 等, 均不在本 Mixin 范围内。
 */
@Mixin(value = DivinityCross.class, remap = false)
public abstract class DivinityCrossMixin
{
    @Inject(method = "isEffectValid", at = @At("HEAD"), cancellable = true, remap = false)
    private void misc$keepAllBeneficialEffects(MobEffectInstance effect, ItemStack stack,
            LivingEntity entity, CallbackInfoReturnable<Boolean> cir)
    {
        if (effect.getEffect().isBeneficial())
        {
            cir.setReturnValue(true);
        }
    }
}
