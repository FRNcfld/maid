package com.frnc.misc.mechanics.sweep;

import com.frnc.misc.Misc;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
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
 * 在 {@code Player.attack} 期间收集被玩家攻击命中的非主目标, 并在攻击结束时对它们补上
 * 主手武器附魔的 {@code doPostAttack} 效果。
 *
 * <p>主目标由原版 {@code EnchantmentHelper.doPostDamageEffects} 处理; 这里只处理
 * {@code Player.attack} 的横扫循环额外命中的目标。攻击上下文在 {@code Player.attack}
 * 的首尾注入中维护, 目标则从 {@code LivingHurtEvent} 中收集, 以避免与其它模组在
 * {@code Player.attack} 的 {@code LivingEntity.hurt} 调用点上的 {@code @Redirect} 冲突。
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
     * 在 {@code Player.attack} 返回时结束上下文, 对本次攻击中收集到的横扫目标补上武器附魔效果。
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
                || context.sweepTargets.isEmpty())
        {
            return;
        }

        for (LivingEntity target : context.sweepTargets)
        {
            for (Map.Entry<Enchantment, Integer> entry : context.weaponEnchantments.entrySet())
            {
                entry.getKey().doPostAttack(context.player, target, entry.getValue());
            }
        }
    }

    /**
     * 收集本次 {@code Player.attack} 中除主目标外的玩家攻击命中。
     * 使用 {@code receiveCanceled = true}, 保证即使伤害事件被其它模组取消(例如破咒效果接管伤害),
     * 横扫目标仍能获得附魔效果; 这与主目标在 hurt 返回后照常执行 post-attack 附魔的行为一致。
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
        if (!source.is(DamageTypes.PLAYER_ATTACK) || source.getEntity() != context.player)
        {
            return;
        }

        LivingEntity target = event.getEntity();
        if (target == context.primaryTarget || target == context.player)
        {
            return;
        }
        context.sweepTargets.add(target);
    }

    private static final class AttackContext
    {
        private final Player player;
        private final Entity primaryTarget;
        private final Map<Enchantment, Integer> weaponEnchantments;
        private final Set<LivingEntity> sweepTargets = new LinkedHashSet<>();

        private AttackContext(Player player, Entity primaryTarget, Map<Enchantment, Integer> weaponEnchantments)
        {
            this.player = player;
            this.primaryTarget = primaryTarget;
            this.weaponEnchantments = weaponEnchantments;
        }
    }
}
