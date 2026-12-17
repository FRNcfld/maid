package com.frnc.misc.mechanics.spore;

import com.Harbinger.Spore.Core.SConfig;
import com.Harbinger.Spore.Core.Sentities;
import com.Harbinger.Spore.sEvents.HandlerEvents;
import com.frnc.misc.Config;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * 将 {@code spore:illusion} 接入 Spore 的消失管理系统。
 *
 * <p>{@code SporeDespawnMixin} 在 Spore 的 {@code HandlerEvents.cleanUpMobs} 末尾调用本类，
 * 因此幻术体现在由 Spore 自己的 1200 tick 清理周期管理；Spore 的
 * {@code dissableDespawnSystem}（关闭开关）、{@code despawn_blacklist} 和命名实体豁免都会生效，
 * 且最终调用 Spore 自己的 {@code despawnExcess}：按离玩家最远优先削减到上限。
 *
 * <p>上限使用 misc 的 {@code maxSporeIllusionsPerLevel}（默认 64/维度）：Spore 的配置里没有
 * 单独的 illusion 类别，硬塞进普通感染体/蠕染体会造成不同类别的上限互相挤占。
 */
public final class SporeIllusionLimiter
{
    private static final Logger LOGGER = LogUtils.getLogger();

    private SporeIllusionLimiter()
    {
    }

    /** 由 Spore 的 cleanUpMobs 清理流程调用。 */
    public static void despawnExcess(ServerLevel level)
    {
        int cap = Config.maxSporeIllusionsPerLevel;
        if (cap <= 0)
        {
            return;
        }

        List<? extends String> blacklist = SConfig.SERVER.despawn_blacklist.get();
        List<Entity> illusions = new ArrayList<>();
        for (Entity entity : level.getAllEntities())
        {
            if (entity.getType() != Sentities.ILLUSION.get())
            {
                continue;
            }
            if (entity.hasCustomName())
            {
                continue;
            }
            ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
            if (id != null && blacklist.contains(id.toString()))
            {
                continue;
            }
            illusions.add(entity);
        }

        if (illusions.size() <= cap)
        {
            return;
        }

        try
        {
            Method method = HandlerEvents.class.getDeclaredMethod("despawnExcess",
                    ServerLevel.class, List.class, int.class);
            method.setAccessible(true);
            method.invoke(null, level, illusions, cap);
        }
        catch (ReflectiveOperationException | RuntimeException exception)
        {
            LOGGER.error("[misc] 调用 Spore 消失系统处理幻术体失败", exception);
        }
    }
}
