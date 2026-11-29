package com.frnc.misc.mixin.client;

import com.tacz.guns.client.gui.GunSmithTableScreen;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

/**
 * 修复 TaCZ 枪械工坊 (GunSmithTableScreen) 材料 tooltip 与 Obscure Tooltips 叠加的问题。
 *
 * TaCZ 自己构造材料 tooltip (物品 tooltip + 创造模式标签页名), 然后调用
 * {@code GuiGraphics#renderComponentTooltip(Font, List, int, int, ItemStack)}。
 * 这个重载会把 ItemStack 传给渲染器以取 {@code ItemStack#getTooltipImage()}。
 * Obscure Tooltips 恰好 Mixin 了 {@code ItemStack#getTooltipImage()}, 给同一个 ItemStack
 * 塞入 StackBuffer 组件; 其 TooltipRenderer 找到 StackBuffer 后按物品再渲染一套
 * 物品名 / ID / 模组名, 与 TaCZ 自己拼好的列表叠在一起, 于是出现两层 tooltip。
 *
 * 修复: 装上 Obscure Tooltips 时改用不带 ItemStack 的
 * {@code renderComponentTooltip(Font, List, int, int)} 重载, 从源头阻止 StackBuffer 注入。
 * 未装 Obscure Tooltips 时保持原调用, 避免丢失物品自带的 tooltip 预览图。
 *
 * 注入点说明: 直接 Redirect 该次 GuiGraphics 调用, 不依赖行号; TaCZ 升级若删除/改动此调用,
 * Mixin 会因找不到注入点而直接报错。
 *
 * <p>必须 {@code remap = false}: 目标类是 mod 类 (TaCZ 自身的方法名不会被混淆), 而
 * {@code renderComponentTooltip(Font, List, int, int, ItemStack)} 是 Forge 在 GuiGraphics 上
 * 追加的方法 —— 它不在 srg 映射里, 运行时也保持原名。让 Mixin AP 去查映射只会查不到并报错。
 */
@Mixin(value = GunSmithTableScreen.class, remap = false)
public abstract class GunSmithTableScreenMixin
{
    @Redirect(
            method = "renderIngredientTooltip",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphics;renderComponentTooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/world/item/ItemStack;)V"))
    private void misc$renderIngredientTooltipWithoutStack(GuiGraphics graphics, Font font, List<Component> tooltip,
                                                          int mouseX, int mouseY, ItemStack stack)
    {
        if (ModList.get().isLoaded("obscure_tooltips"))
        {
            graphics.renderComponentTooltip(font, tooltip, mouseX, mouseY);
            return;
        }
        graphics.renderComponentTooltip(font, tooltip, mouseX, mouseY, stack);
    }
}
