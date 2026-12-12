package com.frnc.misc.mechanics.anvil;

import com.frnc.misc.Config;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;

/**
 * 铁砧合并：把两件同款 Spore 武器/护甲的突变与强化数值合并到铁砧产物上。
 *
 * <p>规则（按玩家确认）：
 * <ul>
 *     <li>仅同物品 ID 可合并；</li>
 *     <li>强化数值直接相加（附加伤害/保护/韧性/幸运/额外耐久）；</li>
 *     <li>突变变体左槽优先：左槽非默认就保留左槽，左槽是默认才继承右槽。</li>
 * </ul>
 *
 * <p>不依赖 Spore 编译期类：物品是否属于 Spore 装备、以及各字段读写，
 * 全部通过反射调用 {@code SporeWeaponData}/{@code SporeArmorData} 的接口方法完成。
 * 注意这些接口方法定义在 Item 上（default 方法），所以反射调用的 receiver 是
 * {@code stack.getItem()}，ItemStack 只作为参数传入。
 */
public final class SporeAnvilMerge
{
    private static final String WEAPON_DATA = "com.Harbinger.Spore.Sitems.BaseWeapons.SporeWeaponData";
    private static final String ARMOR_DATA = "com.Harbinger.Spore.Sitems.BaseWeapons.SporeArmorData";
    private static final String TOOL_MUTATIONS = "com.Harbinger.Spore.Sitems.BaseWeapons.SporeToolsMutations";
    private static final String ARMOR_MUTATIONS = "com.Harbinger.Spore.Sitems.BaseWeapons.SporeArmorMutations";

    private static Class<?> weaponClass;
    private static Class<?> armorClass;
    private static Method wGetDamage, wSetDamage, wGetMaxDur, wSetMaxDur, wGetDur, wSetDur;
    private static Method wGetLuck, wSetLuck, wGetVariant, wSetVariant;
    private static Method aGetProt, aSetProt, aGetTough, aSetTough, aGetMaxDur, aSetMaxDur, aGetDur, aSetDur;
    private static Method aGetLuck, aSetLuck, aGetVariant, aSetVariant;
    private static Method toolById, armorById;
    private static boolean loaded;

    private SporeAnvilMerge()
    {
    }

    /**
     * 合并产物。返回 null 表示不处理（交给铁砧原逻辑）。
     *
     * @param left  第一格物品
     * @param right 第二格物品
     * @param base  铁砧已经算好的产物（含耐久/附魔合并），会在此基础上追加突变数值
     */
    public static ItemStack merge(ItemStack left, ItemStack right, ItemStack base)
    {
        if (left.isEmpty() || right.isEmpty())
        {
            return null;
        }
        if (left.getItem() != right.getItem())
        {
            return null;
        }
        if (base.isEmpty())
        {
            // 两件都是完好且无附魔时原版铁砧不会产出结果；这里自己生成一份左槽副本，
            // 让突变合并仍然可用（耐久保持左槽原值，不做原版修复加成）。
            base = left.copy();
            base.setCount(1);
        }
        else if (base.getItem() != left.getItem())
        {
            return null;
        }

        load();
        try
        {
            if (weaponClass != null && weaponClass.isInstance(left.getItem()) && weaponClass.isInstance(right.getItem()))
            {
                mergeWeapon(left, right, base);
                return base;
            }
            if (armorClass != null && armorClass.isInstance(left.getItem()) && armorClass.isInstance(right.getItem()))
            {
                mergeArmor(left, right, base);
                return base;
            }
        }
        catch (Throwable ignored)
        {
            // 目标模组不存在或字段变化：保持铁砧原行为
        }
        return null;
    }

    private static void mergeWeapon(ItemStack left, ItemStack right, ItemStack base) throws Exception
    {
        double damage = cap(number(wGetDamage, left) + number(wGetDamage, right), sporeBase("agent_damage", 40));
        int maxDur = (int) cap((int) number(wGetMaxDur, left) + (int) number(wGetMaxDur, right), sporeBase("agent_durability", 60));
        int dur = (int) cap((int) number(wGetDur, left) + (int) number(wGetDur, right), sporeBase("agent_durability", 60));
        int luck = (int) cap((int) number(wGetLuck, left) + (int) number(wGetLuck, right), sporeBase("agent_enchantability", 6));

        wSetDamage.invoke(base.getItem(), damage, base);
        wSetMaxDur.invoke(base.getItem(), maxDur, base);
        wSetDur.invoke(base.getItem(), Math.min(dur, maxDur), base);
        wSetLuck.invoke(base.getItem(), luck, base);

        int variant = variant(wGetVariant, left);
        if (variant == 0)
        {
            variant = variant(wGetVariant, right);
        }
        if (variant != 0 && toolById != null)
        {
            Object mutation = toolById.invoke(null, variant);
            if (mutation != null)
            {
                wSetVariant.invoke(base.getItem(), mutation, base);
            }
        }
    }

    private static void mergeArmor(ItemStack left, ItemStack right, ItemStack base) throws Exception
    {
        double protection = cap(number(aGetProt, left) + number(aGetProt, right), sporeBase("agent_protection", 30));
        double toughness = cap(number(aGetTough, left) + number(aGetTough, right), sporeBase("agent_toughness", 3));
        int maxDur = (int) cap((int) number(aGetMaxDur, left) + (int) number(aGetMaxDur, right), sporeBase("agent_durability", 60));
        int dur = (int) cap((int) number(aGetDur, left) + (int) number(aGetDur, right), sporeBase("agent_durability", 60));
        int luck = (int) cap((int) number(aGetLuck, left) + (int) number(aGetLuck, right), sporeBase("agent_enchantability", 6));

        aSetProt.invoke(base.getItem(), protection, base);
        aSetTough.invoke(base.getItem(), toughness, base);
        aSetMaxDur.invoke(base.getItem(), maxDur, base);
        aSetDur.invoke(base.getItem(), Math.min(dur, maxDur), base);
        aSetLuck.invoke(base.getItem(), luck, base);

        int variant = variant(aGetVariant, left);
        if (variant == 0)
        {
            variant = variant(aGetVariant, right);
        }
        if (variant != 0 && armorById != null)
        {
            Object mutation = armorById.invoke(null, variant);
            if (mutation != null)
            {
                aSetVariant.invoke(base.getItem(), mutation, base);
            }
        }
    }

    private static double number(Method getter, ItemStack stack) throws Exception
    {
        Object value = getter.invoke(stack.getItem(), stack);
        return value instanceof Number ? ((Number) value).doubleValue() : 0.0D;
    }

    /**
     * 按合并后的叠加数值换算铁砧经验等级：
     * 附加伤害/保护/最大耐久/当前额外耐久 每 10% = 1 级；韧性每 1 点 = 2 级；幸运每 2 点 = 1 级。
     * 最低 1 级，最高 39 级（原版铁砧“过于昂贵”上限）。
     */
    public static int costOf(ItemStack left, ItemStack right)
    {
        load();
        try
        {
            if (weaponClass != null && weaponClass.isInstance(left.getItem()) && weaponClass.isInstance(right.getItem()))
            {
                double damage = cap(number(wGetDamage, left) + number(wGetDamage, right), sporeBase("agent_damage", 40));
                int maxDur = (int) cap((int) number(wGetMaxDur, left) + (int) number(wGetMaxDur, right), sporeBase("agent_durability", 60));
                int dur = (int) cap((int) number(wGetDur, left) + (int) number(wGetDur, right), sporeBase("agent_durability", 60));
                int luck = (int) cap((int) number(wGetLuck, left) + (int) number(wGetLuck, right), sporeBase("agent_enchantability", 6));
                return levelCost(damage + maxDur + dur, 0.0D, luck);
            }
            if (armorClass != null && armorClass.isInstance(left.getItem()) && armorClass.isInstance(right.getItem()))
            {
                double protection = cap(number(aGetProt, left) + number(aGetProt, right), sporeBase("agent_protection", 30));
                double toughness = cap(number(aGetTough, left) + number(aGetTough, right), sporeBase("agent_toughness", 3));
                int maxDur = (int) cap((int) number(aGetMaxDur, left) + (int) number(aGetMaxDur, right), sporeBase("agent_durability", 60));
                int dur = (int) cap((int) number(aGetDur, left) + (int) number(aGetDur, right), sporeBase("agent_durability", 60));
                int luck = (int) cap((int) number(aGetLuck, left) + (int) number(aGetLuck, right), sporeBase("agent_enchantability", 6));
                return levelCost(protection + maxDur + dur, toughness, luck);
            }
        }
        catch (Throwable ignored)
        {
            // 目标模组不存在或字段变化：返回 0，由调用方保持原版费用
        }
        return 0;
    }

    private static int levelCost(double percents, double toughness, int luck)
    {
        int cost = (int) Math.ceil(percents / 10.0D)
                + (int) Math.ceil(toughness * 2.0D)
                + (int) Math.ceil(luck / 2.0D);
        // 不设上限：整合包里的 Apotheosis 已移除原版 40 级“过于昂贵”上限并按总经验扣费
        return Math.max(1, cost);
    }

    /** 合并数值上限：Spore 配置值 × 可配置倍数（默认 5 倍）。 */
    private static double cap(double value, int base)
    {
        return Math.min(value, base * Math.max(1.0D, Config.sporeAnvilMergeStatMultiplier));
    }

    private static Object sporeServer;
    private static Class<?> sporeServerClass;
    private static boolean sporeConfigLooked;

    /** 反射读取 Spore 的 agent_damage / agent_durability 等配置值，失败则用默认值。 */
    private static int sporeBase(String fieldName, int fallback)
    {
        try
        {
            if (!sporeConfigLooked)
            {
                sporeConfigLooked = true;
                Class<?> configClass = Class.forName("com.Harbinger.Spore.Core.SConfig");
                sporeServer = configClass.getField("SERVER").get(null);
                sporeServerClass = Class.forName("com.Harbinger.Spore.Core.SConfig$Server");
            }
            if (sporeServer == null || sporeServerClass == null)
            {
                return fallback;
            }
            Object value = sporeServerClass.getField(fieldName).get(sporeServer);
            Method getter = value.getClass().getMethod("get");
            Object result = getter.invoke(value);
            return result instanceof Number ? ((Number) result).intValue() : fallback;
        }
        catch (Throwable ignored)
        {
            return fallback;
        }
    }

    private static int variant(Method getter, ItemStack stack) throws Exception
    {
        Object value = getter.invoke(stack.getItem(), stack);
        return value instanceof Number ? ((Number) value).intValue() : 0;
    }

    private static void load()
    {
        if (loaded)
        {
            return;
        }
        loaded = true;
        try
        {
            weaponClass = Class.forName(WEAPON_DATA);
            wGetDamage = weaponClass.getMethod("getAdditionalDamage", ItemStack.class);
            wSetDamage = weaponClass.getMethod("setAdditionalDamage", double.class, ItemStack.class);
            wGetMaxDur = weaponClass.getMethod("getMaxAdditionalDurability", ItemStack.class);
            wSetMaxDur = weaponClass.getMethod("setMaxAdditionalDurability", int.class, ItemStack.class);
            wGetDur = weaponClass.getMethod("getAdditionalDurability", ItemStack.class);
            wSetDur = weaponClass.getMethod("setAdditionalDurability", int.class, ItemStack.class);
            wGetLuck = weaponClass.getMethod("getLuck", ItemStack.class);
            wSetLuck = weaponClass.getMethod("setLuck", int.class, ItemStack.class);
            wGetVariant = weaponClass.getMethod("getTypeVariant", ItemStack.class);
            Class<?> toolEnum = Class.forName(TOOL_MUTATIONS);
            toolById = toolEnum.getMethod("byId", int.class);
            wSetVariant = weaponClass.getMethod("setVariant", toolEnum, ItemStack.class);
        }
        catch (Throwable ignored)
        {
            weaponClass = null;
        }
        try
        {
            armorClass = Class.forName(ARMOR_DATA);
            aGetProt = armorClass.getMethod("getAdditionalProtection", ItemStack.class);
            aSetProt = armorClass.getMethod("setAdditionalProtection", double.class, ItemStack.class);
            aGetTough = armorClass.getMethod("getAdditionalToughness", ItemStack.class);
            aSetTough = armorClass.getMethod("setAdditionalToughness", double.class, ItemStack.class);
            aGetMaxDur = armorClass.getMethod("getMaxAdditionalDurability", ItemStack.class);
            aSetMaxDur = armorClass.getMethod("setMaxAdditionalDurability", int.class, ItemStack.class);
            aGetDur = armorClass.getMethod("getAdditionalDurability", ItemStack.class);
            aSetDur = armorClass.getMethod("setAdditionalDurability", int.class, ItemStack.class);
            aGetLuck = armorClass.getMethod("getLuck", ItemStack.class);
            aSetLuck = armorClass.getMethod("setLuck", int.class, ItemStack.class);
            aGetVariant = armorClass.getMethod("getTypeVariant", ItemStack.class);
            Class<?> armorEnum = Class.forName(ARMOR_MUTATIONS);
            armorById = armorEnum.getMethod("byId", int.class);
            aSetVariant = armorClass.getMethod("setVariant", armorEnum, ItemStack.class);
        }
        catch (Throwable ignored)
        {
            armorClass = null;
        }
    }
}
