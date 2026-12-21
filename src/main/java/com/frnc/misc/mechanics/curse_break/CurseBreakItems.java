package com.frnc.misc.mechanics.curse_break;

import com.frnc.misc.Misc;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 物品注册: 破咒秘药 (misc:curse_break_potion) 与喷溅型破咒秘药 (misc:splash_curse_break_potion)。
 */
public final class CurseBreakItems
{
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, Misc.MOD_ID);

    public static final RegistryObject<CurseBreakPotionItem> CURSE_BREAK_POTION = ITEMS.register(
            "curse_break_potion",
            () -> new CurseBreakPotionItem(new Item.Properties()
                    .stacksTo(1)
                    .craftRemainder(Items.GLASS_BOTTLE)));

    public static final RegistryObject<CurseBreakSplashPotionItem> SPLASH_CURSE_BREAK_POTION = ITEMS.register(
            "splash_curse_break_potion",
            () -> new CurseBreakSplashPotionItem(new Item.Properties().stacksTo(1)));

    private CurseBreakItems()
    {
    }
}
