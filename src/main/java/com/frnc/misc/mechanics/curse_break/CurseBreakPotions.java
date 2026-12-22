package com.frnc.misc.mechanics.curse_break;

import com.frnc.misc.Misc;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 药水注册:
 * <ul>
 *   <li>misc:curse_break — 基础版破咒秘药, 持续时间 30 秒;</li>
 *   <li>misc:long_curse_break — 升级版破咒秘药 (永恒嗜魔弹酿制), 持续时间 3 分钟。</li>
 * </ul>
 *
 * <p>药水通过原版药水瓶 (minecraft:potion / splash_potion / lingering_potion) 携带,
 * 本类只注册 {@link Potion}, 不再注册自定义瓶子物品。
 */
public final class CurseBreakPotions
{
    /** 基础版持续时间: 30 秒 (20 tick = 1 秒)。 */
    public static final int BASE_DURATION_TICKS = 20 * 30;
    /** 升级版持续时间: 3 分钟。 */
    public static final int LONG_DURATION_TICKS = 20 * 60 * 3;

    public static final DeferredRegister<Potion> POTIONS =
            DeferredRegister.create(ForgeRegistries.POTIONS, Misc.MOD_ID);

    public static final RegistryObject<Potion> CURSE_BREAK = POTIONS.register(
            "curse_break",
            () -> new Potion(new MobEffectInstance(CurseBreakEffects.CURSE_BREAK.get(), BASE_DURATION_TICKS)));

    public static final RegistryObject<Potion> LONG_CURSE_BREAK = POTIONS.register(
            "long_curse_break",
            () -> new Potion(new MobEffectInstance(CurseBreakEffects.CURSE_BREAK.get(), LONG_DURATION_TICKS)));

    private CurseBreakPotions()
    {
    }

    /**
     * 解析破咒秘药堆叠对应的药水: 升级版返回 {@link #LONG_CURSE_BREAK}, 其余
     * (包括尚未写入 NBT 的默认堆叠)一律视为基础版 {@link #CURSE_BREAK}。
     */
    public static Potion potionOf(ItemStack stack)
    {
        return PotionUtils.getPotion(stack) == LONG_CURSE_BREAK.get()
                ? LONG_CURSE_BREAK.get()
                : CURSE_BREAK.get();
    }
}
