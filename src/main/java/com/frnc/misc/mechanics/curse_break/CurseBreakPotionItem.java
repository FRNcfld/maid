package com.frnc.misc.mechanics.curse_break;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 「破咒秘药」饮用型药水物品。
 *
 * <p>自定义药水物品不同于原版 {@code minecraft:potion}, 默认堆叠上不一定带有 {@code Potion} NBT。
 * 这里在 {@link #getDefaultInstance()} / {@link #use} 时统一写入破咒药水标签,
 * 饮用耗时、饮用动画、返还玻璃瓶、创造模式不消耗等行为全部复用 {@link PotionItem}。
 */
public class CurseBreakPotionItem extends PotionItem
{
    public CurseBreakPotionItem(Properties properties)
    {
        super(properties);
    }

    @Override
    public ItemStack getDefaultInstance()
    {
        return PotionUtils.setPotion(new ItemStack(this), CurseBreakPotions.CURSE_BREAK.get());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
    {
        ItemStack stack = player.getItemInHand(hand);
        // 保留升级版(3 分钟)药水; 仅把未写入 NBT 的默认堆叠补成基础版
        PotionUtils.setPotion(stack, CurseBreakPotions.potionOf(stack));
        return super.use(level, player, hand);
    }

    /**
     * 名称固定使用物品自身的翻译键 (item.misc.curse_break_potion),
     * 不随 NBT 内药水变化; 避免未写入 NBT 的堆叠显示成"水瓶"。
     */
    @Override
    public String getDescriptionId(ItemStack stack)
    {
        return this.getDescriptionId();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag)
    {
        ItemStack tagged = stack.copy();
        PotionUtils.setPotion(tagged, CurseBreakPotions.potionOf(stack));
        PotionUtils.addPotionTooltip(tagged, tooltip, 1.0F);
        tooltip.add(Component.translatable("tooltip.misc.curse_break_potion").withStyle(ChatFormatting.GOLD));
    }
}
