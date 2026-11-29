package com.frnc.misc.mixin.create;

import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.box.PackageStyles;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复 Create: Biotech 的纸箱被仓库管理员取出后出现物流 NBT 污染的问题。
 *
 * 背景: create_biotech:cardboard_box / large_cardboard_box 继承自 Create 的
 * {@link PackageItem}, 但 {@code CapturedEntityBoxItem} 构造时又把自己从
 * {@link PackageStyles#ALL_BOXES} 中移除 —— 作者只想借用包裹的模型与实体捕获行为,
 * 并不希望它们参与物流。
 *
 * 而 {@code PackagerBlockEntity.attemptToSend} 用 {@code extracted.getItem() instanceof PackageItem}
 * 判断取出的物品本身是否就是"要发出去的包裹" (extractedPackageItem), 是则直接复用它,
 * 随后把 Address / Fragment / OrderId / OrderContext 写到它身上。于是纸箱从保险库被
 * 仓库管理员 (Stock Ticker) 请求取出时, 会被当成包裹复用并写入这些标签, 造成 NBT 污染。
 *
 * 修复: 只有仍在 {@link PackageStyles#ALL_BOXES} 中注册的包裹 (Create 自带包裹以及
 * 正常注册的附属包裹) 才允许被复用; 未注册的 PackageItem 子类一律按普通货物处理,
 * 装进一个新生成的标准包裹里。
 *
 * 注入点说明: attemptToSend 内共两处 ItemStack#getItem 调用, 第 0 处是 bulky 判断
 * (canFitInsideContainerItems), 第 1 处才是 instanceof PackageItem。因此 ordinal = 1。
 * Create 升级若改动该方法结构, Mixin 会因找不到注入点而直接报错 (而不是静默失效),
 * 届时需重新确认序号。
 */
@Mixin(PackagerBlockEntity.class)
public abstract class PackagerBlockEntityMixin
{
    @Redirect(
            method = "attemptToSend",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;",
                    ordinal = 1))
    private Item misc$treatUnregisteredBoxAsCargo(ItemStack stack)
    {
        Item item = stack.getItem();
        if (item instanceof PackageItem && !PackageStyles.ALL_BOXES.contains(item))
            return Items.AIR;
        return item;
    }
}
