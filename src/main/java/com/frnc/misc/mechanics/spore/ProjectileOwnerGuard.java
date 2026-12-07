package com.frnc.misc.mechanics.spore;

import com.mojang.logging.LogUtils;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import org.slf4j.Logger;

/**
 * Spore 投射物 owner 守卫。
 *
 * <p>Spore 的多个投射物在 {@code onHitEntity} 里直接执行
 * {@code (LivingEntity) this.getOwner()} 并把它塞进 {@code DamageSource}，不做任何类型判断。
 * 只要 owner 不是生物（历史上出现过 owner 指向投射物自身、owner 被写成另一种投射物等情况），
 * 命中实体时就会抛
 * {@code ClassCastException: XxxProjectile cannot be cast to LivingEntity}，
 * 把当前线程（服务端 tick 或客户端 Render thread）直接打崩。
 *
 * <p>已确认存在该裸强转的类：{@code AdaptableProjectile}、{@code StingerProjectile}、
 * {@code BileProjectile}、{@code HarpoonProjectile}、{@code SyringeProjectile}。
 * 每个类各有一个 mixin 在 {@code onHitEntity} 的 HEAD 调用这里。
 */
public final class ProjectileOwnerGuard
{
    private static final Logger LOGGER = LogUtils.getLogger();

    private ProjectileOwnerGuard()
    {
    }

    /**
     * 判断本次命中是否必须被取消。
     *
     * <p>owner 为 {@code null} 属于正常情况（客户端不同步 owner；服务端的 owner 已注销），
     * 原逻辑对 {@code null} 的强转不会抛异常，因此放行。
     *
     * <p>只有 owner 存在且**不是** {@link LivingEntity} 时才拦截：
     * 服务端直接丢弃该投射物（它是脏数据，留着还会继续命中），客户端只取消这次命中，
     * 不 {@code discard()}，避免出现"客户端投射物凭空消失、服务端仍在飞"的观感差异。
     *
     * @return {@code true} 表示调用方应 {@code ci.cancel()}
     */
    public static boolean blockBadOwner(Projectile projectile)
    {
        Entity owner = projectile.getOwner();
        if (owner == null || owner instanceof LivingEntity)
        {
            return false;
        }

        LOGGER.debug("[misc] 拦截 owner 非生物的 Spore 投射物: {} (owner={})",
                projectile.getClass().getSimpleName(), owner.getClass().getSimpleName());

        if (!projectile.level().isClientSide)
        {
            projectile.discard();
        }
        return true;
    }
}
