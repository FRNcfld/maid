package com.frnc.misc.mechanics.sweep;

import com.frnc.misc.Misc;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * 在 {@code Player.attack} 期间收集被玩家造成的额外命中, 并在攻击结束时对它们补上
 * 主手武器附魔的 {@code doPostAttack} 效果。
 *
 * <p>主目标由原版 {@code EnchantmentHelper.doPostDamageEffects} 处理; 这里处理额外的目标命中:
 * 原版横扫是 {@code PLAYER_ATTACK}, 而武器攻击词条/能力造成的额外伤害可能是
 * {@code MOB_ATTACK} 等其它类型 (例如 Apotheosis 的 Thunderstruck)。因此这里按伤害来源实体筛选,
 * 不限定伤害类型。攻击上下文在 {@code Player.attack} 的首尾注入中维护, 目标则从
 * {@code LivingHurtEvent} 中收集, 以避免与其它模组在 {@code Player.attack} 的
 * {@code LivingEntity.hurt} 调用点上的 {@code @Redirect} 冲突。
 */
@Mod.EventBusSubscriber(modid = Misc.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SweepEnchantmentTracker
{
    private static final ResourceLocation WIND_SWEEP_ID =
            ResourceLocation.fromNamespaceAndPath("l2complements", "wind_sweep");
    private static final ThreadLocal<Deque<AttackContext>> CONTEXTS =
            ThreadLocal.withInitial(() -> new ArrayDeque<AttackContext>());

    private SweepEnchantmentTracker()
    {
    }

    /**
     * 在 {@code Player.attack} 开头记录主目标, 并在主手同时有横扫之刃与剑风时快照武器附魔。
     */
    public static void beginAttack(Player player, Entity primaryTarget)
    {
        ItemStack weapon = player.getMainHandItem();
        Enchantment windSweep = ForgeRegistries.ENCHANTMENTS.getValue(WIND_SWEEP_ID);
        Map<Enchantment, Integer> weaponEnchantments = null;
        if (windSweep != null
                && EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SWEEPING_EDGE, weapon) > 0
                && EnchantmentHelper.getItemEnchantmentLevel(windSweep, weapon) > 0)
        {
            weaponEnchantments = new HashMap<>(EnchantmentHelper.getEnchantments(weapon));
        }
        CONTEXTS.get().push(new AttackContext(player, primaryTarget, weaponEnchantments));
    }

    /**
     * 在 {@code Player.attack} 返回时结束上下文, 对本次攻击中收集到的额外目标补上武器附魔效果。
     */
    public static void endAttack()
    {
        Deque<AttackContext> contexts = CONTEXTS.get();
        if (contexts.isEmpty())
        {
            return;
        }

        AttackContext context = contexts.pop();
        if (context.weaponEnchantments == null
                || context.weaponEnchantments.isEmpty()
                || context.extraTargets.isEmpty())
        {
            return;
        }

        for (LivingEntity target : context.extraTargets)
        {
            for (Map.Entry<Enchantment, Integer> entry : context.weaponEnchantments.entrySet())
            {
                entry.getKey().doPostAttack(context.player, target, entry.getValue());
            }
        }
    }

    /**
     * 收集本次 {@code Player.attack} 中除主目标外的、由玩家造成的额外命中。
     * 不限制伤害类型, 以便同时覆盖原版横扫 (PLAYER_ATTACK) 和攻击词条 (例如 Thunderstruck, MOB_ATTACK)。
     * 使用 {@code receiveCanceled = true}, 保证即使伤害事件被其它模组取消(例如破咒效果接管伤害),
     * 额外目标仍能获得附魔效果; 这与主目标在 hurt 返回后照常执行 post-attack 附魔的行为一致。
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void onLivingHurt(LivingHurtEvent event)
    {
        Deque<AttackContext> contexts = CONTEXTS.get();
        if (contexts.isEmpty())
        {
            return;
        }

        AttackContext context = contexts.peek();
        if (context.weaponEnchantments == null)
        {
            return;
        }

        DamageSource source = event.getSource();
        if (source.getEntity() != context.player)
        {
            return;
        }

        LivingEntity target = event.getEntity();
        if (target == context.primaryTarget || target == context.player)
        {
            return;
        }
        context.extraTargets.add(target);
    }

    private static final class AttackContext
    {
        private final Player player;
        private final Entity primaryTarget;
        private final Map<Enchantment, Integer> weaponEnchantments;
        private final Set<LivingEntity> extraTargets = new LinkedHashSet<>();

        private AttackContext(Player player, Entity primaryTarget, Map<Enchantment, Integer> weaponEnchantments)
        {
            this.player = player;
            this.primaryTarget = primaryTarget;
            this.weaponEnchantments = weaponEnchantments;
        }
    }
}
