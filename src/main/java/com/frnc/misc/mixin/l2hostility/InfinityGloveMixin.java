package com.frnc.misc.mixin.l2hostility;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import dev.xkmc.l2hostility.content.item.curio.misc.InfinityGlove;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;

import java.util.UUID;

/**
 * 改写 L2Hostility「宝石手套」({@code l2hostility:infinity_glove}) 提供的 Curios 栏位加成。
 *
 * <p>原版 {@code InfinityGlove#getAttributeModifiers} 自己 new 一个空 multimap, 写入
 * {@code ring +5.0} 与 {@code charm +1.0}。这里在 HEAD 直接取消并返回全新的 multimap,
 * 因此<strong>替换</strong>原值, 改为: 戒指(ring) +3、护符(charm) +3。
 *
 * <p>工具提示不需要额外写: Curios 会把这里的每个修饰符渲染成
 * "佩戴戒指时: +3 戒指 栏位 ..." 一类的行。
 *
 * <p>{@code InfinityGlove} 是第三方模组类, 运行时不做混淆重映射, 故 {@code remap = false}。
 */
@Mixin(value = InfinityGlove.class, remap = false)
public abstract class InfinityGloveMixin
{
    private static final int RING_SLOTS = 3;
    private static final int CHARM_SLOTS = 3;

    @Inject(method = "getAttributeModifiers", at = @At("HEAD"), cancellable = true, remap = false)
    private void misc$slotModifiers(SlotContext slotContext, UUID uuid, ItemStack stack,
            CallbackInfoReturnable<Multimap<Attribute, AttributeModifier>> cir)
    {
        Multimap<Attribute, AttributeModifier> map = HashMultimap.create();
        // 槽位标识符来自 Curios 内置槽位: ring 戒指 / charm 护符
        CuriosApi.addSlotModifier(map, "ring", uuid, RING_SLOTS, AttributeModifier.Operation.ADDITION);
        CuriosApi.addSlotModifier(map, "charm", uuid, CHARM_SLOTS, AttributeModifier.Operation.ADDITION);
        cir.setReturnValue(map);
    }
}
