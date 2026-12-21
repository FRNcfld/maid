package com.frnc.misc.mechanics.curse_break;

import com.frnc.misc.Misc;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 「破咒」效果的真实伤害结算。
 *
 * <p>原版伤害在 {@code LivingEntity.hurt -> actuallyHurt} 中依次经过:
 * LivingHurtEvent → 护甲 → 抗性/附魔保护 → 伤害吸收 → LivingDamageEvent → 扣血;
 * 各种减伤/免伤/闪避/免疫常见于这三个事件以及护甲、抗性、吸收等环节。
 *
 * <p>为了满足"所有伤害为真实伤害, 无视防御直接作用于血量":
 * <ul>
 *   <li>{@link LivingAttackEvent} (最后优先级, 可接收已取消事件): 取消其它模组(闪避、免疫、免伤词条等)
 *       对攻击事件的取消; 并把无敌帧清零, 使连续命中都按全额结算;</li>
 *   <li>{@link ShieldBlockEvent}: 直接取消盾牌格挡;</li>
 *   <li>{@link LivingHurtEvent} (最后优先级, 可接收已取消事件): 保留攻方加成所在的最终伤害值,
 *       随后把事件金额置 0 并取消, 终止原版的护甲/抗性/附魔/吸收/LivingDamageEvent 减伤流程,
 *       直接用 {@code setHealth(health - amount)} 扣血;</li>
 *   <li>手动调用一次 {@link ForgeHooks#onLivingDamage} 以保留其它模组需要的受击副作用,
 *       但忽略其返回值(即忽略一切减伤结果)。</li>
 * </ul>
 *
 * <p>伤害来源保持不变, 因此死亡消息、击杀归属、掉落、击退与受击音效等原版逻辑正常生效。
 * 创造/旁观模式玩家仍受原版无敌保护, 不受本结算影响。
 */
@Mod.EventBusSubscriber(modid = Misc.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CurseBreakHandler
{
    private CurseBreakHandler()
    {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onLivingAttack(LivingAttackEvent event)
    {
        if (!CurseBreakEffects.isCurseBreakAttacker(event.getSource())) return;
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide) return;

        // 无视闪避、魔法免疫、词条免伤等对攻击事件的取消
        if (event.isCanceled())
        {
            event.setCanceled(false);
        }
        // 无视受击无敌帧/伤害冷却: 每次命中都按完整真实伤害结算
        target.invulnerableTime = 0;
    }

    @SubscribeEvent
    public static void onShieldBlock(ShieldBlockEvent event)
    {
        if (!event.getEntity().level().isClientSide
                && CurseBreakEffects.isCurseBreakAttacker(event.getDamageSource()))
        {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onLivingHurt(LivingHurtEvent event)
    {
        if (!CurseBreakEffects.isCurseBreakAttacker(event.getSource())) return;
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide) return;

        float amount = event.getAmount();
        // 终止原版后续结算(护甲/抗性/附魔/吸收/LivingDamageEvent), 避免二次扣血
        event.setAmount(0.0F);
        event.setCanceled(true);
        if (amount <= 0.0F) return;

        DamageSource source = event.getSource();

        // 触发 LivingDamageEvent 的受击副作用, 但忽略其减伤后的返回值
        ForgeHooks.onLivingDamage(target, source, amount);

        // 直接作用于生命值, 不经过伤害吸收
        target.getCombatTracker().recordDamage(source, amount);
        target.setHealth(target.getHealth() - amount);
        target.gameEvent(GameEvent.ENTITY_DAMAGE);
    }
}
