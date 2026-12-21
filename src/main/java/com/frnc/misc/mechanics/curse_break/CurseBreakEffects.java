package com.frnc.misc.mechanics.curse_break;

import com.frnc.misc.Misc;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 「破咒」(Curse Break) 药水效果。
 *
 * <p>效果本身没有逐 tick 逻辑, 实际结算由 {@link CurseBreakHandler} 在伤害事件里完成:
 * 带有该效果的生物造成的所有伤害都是真实伤害, 无视护甲、抗性与其它加减伤/免伤,
 * 直接作用于目标生命值。
 *
 * <p>效果图标: {@code assets/misc/textures/mob_effect/curse_break.png}
 * (取自 L2Hostility 的「破咒遗骨」贴图)。
 */
public final class CurseBreakEffects
{
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, Misc.MOD_ID);

    /** 效果颜色: 用于药水液体着色与粒子颜色。 */
    public static final int CURSE_BREAK_COLOR = 0x7B2CBF;

    public static final RegistryObject<MobEffect> CURSE_BREAK = EFFECTS.register(
            "curse_break",
            CurseBreakEffect::new);

    private CurseBreakEffects()
    {
    }

    /** MobEffect 构造函数是 protected, 需通过子类实例化。效果逻辑全部在 {@link CurseBreakHandler}。 */
    public static class CurseBreakEffect extends MobEffect
    {
        public CurseBreakEffect()
        {
            super(MobEffectCategory.BENEFICIAL, CURSE_BREAK_COLOR);
        }
    }

    /** 判断一次伤害是否由带有「破咒」效果的生物造成。 */
    public static boolean isCurseBreakAttacker(DamageSource source)
    {
        return hasCurseBreak(source.getEntity()) || hasCurseBreak(source.getDirectEntity());
    }

    private static boolean hasCurseBreak(Entity entity)
    {
        return entity instanceof LivingEntity living && living.hasEffect(CURSE_BREAK.get());
    }
}
