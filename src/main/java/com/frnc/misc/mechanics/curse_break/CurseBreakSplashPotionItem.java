package com.frnc.misc.mechanics.curse_break;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SplashPotionItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 「喷溅型破咒秘药」投掷型药水物品。
 *
 * <p>与饮用型一样, 在使用前把破咒药水标签写入手中堆叠,
 * 之后投掷、落地溅射、范围效果结算全部复用原版 {@link SplashPotionItem} 逻辑。
 */
public class CurseBreakSplashPotionItem extends SplashPotionItem
{
    public CurseBreakSplashPotionItem(Properties properties)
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
