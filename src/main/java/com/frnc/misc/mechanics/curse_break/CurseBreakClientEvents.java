package com.frnc.misc.mechanics.curse_break;

import com.frnc.misc.Misc;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 标准药水路线的破咒秘药(饮用型/喷溅型/滞留型)的客户端说明文字。
 * 名称、效果与颜色都由原版药水物品和药水注册表处理, 这里只补上额外说明行。
 */
@Mod.EventBusSubscriber(modid = Misc.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class CurseBreakClientEvents
{
    private CurseBreakClientEvents()
    {
    }

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event)
    {
        ItemStack stack = event.getItemStack();
        if (!stack.is(Items.POTION) && !stack.is(Items.SPLASH_POTION) && !stack.is(Items.LINGERING_POTION))
        {
            return;
        }
        Potion potion = PotionUtils.getPotion(stack);
        if (potion == CurseBreakPotions.CURSE_BREAK.get()
                || potion == CurseBreakPotions.LONG_CURSE_BREAK.get())
        {
            event.getToolTip().add(Component.translatable("tooltip.misc.curse_break_potion")
                    .withStyle(ChatFormatting.GOLD));
        }
    }
}
