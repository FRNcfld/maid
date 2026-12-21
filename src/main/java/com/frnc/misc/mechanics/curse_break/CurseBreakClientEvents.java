package com.frnc.misc.mechanics.curse_break;

import com.frnc.misc.Misc;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 破咒秘药(饮用型 / 喷溅型)的客户端物品着色:
 * 药水模型复用了原版的液体覆盖层贴图 (item/potion_overlay),
 * 这里把第 0 层染成破咒效果色, 第 1 层(瓶身)保持原色。
 */
@Mod.EventBusSubscriber(modid = Misc.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CurseBreakClientEvents
{
    private CurseBreakClientEvents()
    {
    }

    @SubscribeEvent
    public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event)
    {
        event.register((stack, tintIndex) -> tintIndex == 0 ? CurseBreakEffects.CURSE_BREAK_COLOR : -1,
                CurseBreakItems.CURSE_BREAK_POTION.get(),
                CurseBreakItems.SPLASH_CURSE_BREAK_POTION.get());
    }
}
