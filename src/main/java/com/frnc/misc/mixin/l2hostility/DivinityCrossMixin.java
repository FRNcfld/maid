package com.frnc.misc.mixin.l2hostility;

import dev.xkmc.l2hostility.content.item.curio.misc.DivinityCross;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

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
 * <p>同时替换 {@code appendHoverText} 里追加的说明行: 原版读取 l2hostility 的
 * {@code l2hostility.item.equipment.divinity_cross} 语言键, 文案仍写着"1级"。跨模组覆盖语言文件
 * 依赖资源包(模组加载)顺序、不可靠, 这里直接在 tooltip 追加处换成 {@code misc} 自己的键。
 *
 * <p>{@code DivinityCross} 是第三方模组类, 运行时不做混淆重映射, 故 {@code remap = false}。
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

    /**
     * 把原版工具提示里"净化效果不会清除1级的正面效果"这一行替换为本模组的文案。
     *
     * <p>目标方法里只有一处 {@code List#add} (追加说明行), 且该方法签名在 l2hostility 内不会被混淆。
     * 直接忽略传入的原组件, 换成 {@code tooltip.misc.divinity_cross}, 与 {@link #misc$keepAllBeneficialEffects}
     * 的新行为保持一致。
     */
    @Redirect(method = "appendHoverText", at = @At(value = "INVOKE",
            target = "Ljava/util/List;add(Ljava/lang/Object;)Z"), remap = false)
    private boolean misc$replaceTooltip(List<Component> tooltip, Object ignored)
    {
        return tooltip.add(Component.translatable("tooltip.misc.divinity_cross").withStyle(ChatFormatting.GOLD));
    }
}
