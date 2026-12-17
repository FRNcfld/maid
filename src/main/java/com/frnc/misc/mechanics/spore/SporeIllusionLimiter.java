package com.frnc.misc.mechanics.spore;

import com.Harbinger.Spore.Core.Sentities;
import com.frnc.misc.Config;
import com.frnc.misc.Misc;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * 限制每个维度中 {@code spore:illusion} 的数量，防止幻影无限累积拖垮服务端。
 *
 * <p>Spore 配置里的消散上限没有覆盖 Delusionare 通过法术召唤的幻影实体；
 * 只要 Delusionare（或 Howler、Madness 效果等召唤源）持续存在，
 * {@code spore:illusion} 就会只增不减。实测一个存档里有 2116 只，单这一种实体就占了
 * 服务端活跃 tick 采样时间的约 84%。
 *
 * <p>超过 {@code maxSporeIllusionsPerLevel} 时，每 32 tick 清理最多 512 只，只删除多余的、
 * 不打断正常战斗。配置设为 0 可完全关闭此限制。
 */
@Mod.EventBusSubscriber(modid = Misc.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SporeIllusionLimiter
{
    private static final int SWEEP_INTERVAL_TICKS = 32;
    private static final int MAX_REMOVALS_PER_SWEEP = 512;

    private SporeIllusionLimiter()
    {
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event)
    {
        if (event.phase != TickEvent.Phase.END)
        {
            return;
        }

        int cap = Config.maxSporeIllusionsPerLevel;
        if (cap <= 0)
        {
            return;
        }

        MinecraftServer server = event.getServer();
        if (server.getTickCount() % SWEEP_INTERVAL_TICKS != 0)
        {
            return;
        }

        for (ServerLevel level : server.getAllLevels())
        {
            List<Entity> illusions = new ArrayList<>();
            for (Entity entity : level.getAllEntities())
            {
                if (entity.getType() == Sentities.ILLUSION.get())
                {
                    illusions.add(entity);
                }
            }

            int excess = illusions.size() - cap;
            if (excess <= 0)
            {
                continue;
            }

            int toRemove = Math.min(excess, MAX_REMOVALS_PER_SWEEP);
            for (int i = 0; i < toRemove; i++)
            {
                illusions.get(illusions.size() - 1 - i).discard();
            }
        }
    }
}
