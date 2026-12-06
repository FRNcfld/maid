package com.frnc.misc.mechanics.spore_symbiosis;

import com.Harbinger.Spore.Core.Seffects;
import com.Harbinger.Spore.Core.Sitems;
import com.frnc.misc.Misc;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 修复 spore「真菌盔甲」给予的菌群共生 (symbiosis) 到期后出现空窗、导致最大生命值等属性频闪的问题。
 *
 * <p>spore 的盔甲逻辑 ({@code InfectedExoskeleton} / {@code UpgradedInfectedExoskeleton} /
 * {@code LivingExoskeleton} 的 {@code geteffect}) 每 20 tick 检查一次, 且只在玩家
 * <strong>完全没有</strong>菌群共生时才补一个 200 tick 的效果。200 tick 到期后到下一次检查之间
 * 最多有 19 tick 的空窗; 而菌群共生注册时带有属性修饰符 (MAX_HEALTH +6、ATTACK_DAMAGE +4、
 * 移速/攻速 +20%), 效果到期会先移除、下次检查再重新加回, 表现为最大生命值等数值频闪。
 *
 * <p>本处理在服务端每 20 tick 检查一次: 玩家仍穿齐整套真菌盔甲、且菌群共生剩余时间低于阈值时,
 * 用 {@link Player#addEffect} 续期。效果始终不会真正过期, 属性修饰符也就不会被移除。
 * 延续 spore"穿齐整套才生效"的语义: 少穿一件就不再续期, 让现有效果按原样自然结束。
 *
 * <p>不采用 Mixin 的理由: 三套盔甲的 {@code geteffect} 各自独立实现, 改动点多, 且都涉及
 * MC 覆写方法 ({@code onArmorTick}) 的重映射问题; 用 Forge 事件只需读取玩家状态, 频率与
 * spore 的检查保持一致即可。
 */
@Mod.EventBusSubscriber(modid = Misc.MOD_ID)
public final class SymbiosisRefreshHandler
{
    /** 与 spore 自身检查频率一致: 每 20 tick 一次 */
    private static final int CHECK_INTERVAL = 20;

    /** 剩余时间低于该值时续期; 6 秒缓冲远大于检查间隔, 不会漏掉 */
    private static final int REFRESH_THRESHOLD = 6 * 20;

    /** 续期后的持续时间, 与 spore 原值一致 */
    private static final int REFRESH_DURATION = 200;

    private SymbiosisRefreshHandler() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event)
    {
        if (event.phase != TickEvent.Phase.END) return;
        Player player = event.player;
        if (player.level().isClientSide) return; // 只处理服务端玩家
        if (player.tickCount % CHECK_INTERVAL != 0) return;

        MobEffect symbiosis = Seffects.SYMBIOSIS.get();
        MobEffectInstance current = player.getEffect(symbiosis);
        if (current == null) return;
        // 永久效果 (命令、其他模组给的) 不干预
        if (current.isInfiniteDuration()) return;
        if (current.getDuration() > REFRESH_THRESHOLD) return;

        int amplifier = fullSetAmplifier(player);
        if (amplifier < 0) return; // 未穿齐整套: 不再续期, 让效果自然结束

        // 对已有效果 addEffect 只会更新持续时间/等级, 不会先移除再加, 因此无属性频闪
        player.addEffect(new MobEffectInstance(symbiosis, REFRESH_DURATION, amplifier, false, false));
    }

    /**
     * 判断四个护甲槽是否构成三套真菌盔甲之一的完整套装。
     *
     * <p>对应 spore 的三处 {@code geteffect}:
     * <ul>
     *   <li>外骨骼 ({@code INF_*} 与 {@code INF_UP_*}) 可混穿, 四件齐全即可; 全部为强化件时
     *       spore 计算出的等级为 1, 其余为 0;</li>
     *   <li>生命外骨骼 ({@code LIVING_*}) 必须四件齐全, 等级固定 0。</li>
     * </ul>
     *
     * @return 套装的菌群共生等级; 未穿齐返回 -1
     */
    private static int fullSetAmplifier(Player player)
    {
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        ItemStack legs = player.getItemBySlot(EquipmentSlot.LEGS);
        ItemStack feet = player.getItemBySlot(EquipmentSlot.FEET);

        if (isAny(head, Sitems.INF_HELMET.get(), Sitems.INF_UP_HELMET.get())
                && isAny(chest, Sitems.INF_CHEST.get(), Sitems.INF_UP_CHESTPLATE.get())
                && isAny(legs, Sitems.INF_PANTS.get(), Sitems.INF_UP_PANTS.get())
                && isAny(feet, Sitems.INF_BOOTS.get(), Sitems.INF_UP_BOOTS.get()))
        {
            // spore 的 getEffectMod: 每件强化 +2、普通 +1, 合计 > 7 才是 1 级;
            // 满四件时只有"全部强化"能达到 8。
            return head.is(Sitems.INF_UP_HELMET.get())
                    && chest.is(Sitems.INF_UP_CHESTPLATE.get())
                    && legs.is(Sitems.INF_UP_PANTS.get())
                    && feet.is(Sitems.INF_UP_BOOTS.get()) ? 1 : 0;
        }

        if (head.is(Sitems.LIVING_HELMET.get())
                && chest.is(Sitems.LIVING_CHEST.get())
                && legs.is(Sitems.LIVING_PANTS.get())
                && feet.is(Sitems.LIVING_BOOTS.get()))
        {
            return 0;
        }

        return -1;
    }

    private static boolean isAny(ItemStack stack, Item first, Item second)
    {
        return stack.is(first) || stack.is(second);
    }
}
