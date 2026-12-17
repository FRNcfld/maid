package com.frnc.misc.mixin.spore;

import com.Harbinger.Spore.sEvents.HandlerEvents;
import com.frnc.misc.mechanics.spore.SporeIllusionLimiter;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 把幻术体接入 Spore 的消失管理系统。
 *
 * <p>Spore 自己的 {@code cleanUpMobs} 每 1200 tick 按类别削减超过上限的实体；幻术体原本不在任何
 * 类别里。这里在 {@code cleanUpMobs} 的末尾补上幻术体一类，实际的数量削减仍调用 Spore 的
 * {@code despawnExcess}，所以距离排序、玩家存在时的处理、上限削减和“关闭消失系统”的开关语义
 * 都与其它 Spore 生物保持一致。{@code cleanUpMobs} 只在 Spore 的消失系统未禁用时才会被调用。
 */
@Mixin(value = HandlerEvents.class, remap = false)
public abstract class SporeDespawnMixin
{
    @Inject(method = "cleanUpMobs", at = @At("TAIL"), remap = false)
    private static void misc$despawnExcessIllusions(ServerLevel level, CallbackInfo ci)
    {
        SporeIllusionLimiter.despawnExcess(level);
    }
}
