package com.frnc.misc.mixin.fxntstorage;

import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 修复 FXNT Storage 的背包喂食升级（{@code fxntstorage:backpack_feeder_upgrade}）
 * 自动喂食后，玩家背包、快捷栏、合成栏、装备栏出现“幽灵食物”的问题。
 *
 * <p>{@code FeederUpgrade.tickActive} 在喂食完成后会手动发送一个
 * {@code ClientboundContainerSetSlotPacket}：容器 id 取玩家当前打开的菜单，槽位却使用背包内部
 * 槽位序号。玩家没有打开背包界面时，当前菜单通常是玩家背包菜单（其槽位 1-4 是合成栏、
 * 5-8 是装备栏、9-44 是背包/快捷栏），于是这个包把食物写到了完全错误的界面槽位。点击该槽位时
 * 服务端会按真实物品纠正，所以表现为“幽灵食物，点击就消失”。
 *
 * <p>这里直接取消这个包：未打开背包界面时不需要同步；若当前打开的确是 FXNT 的背包菜单，
 * 则改为发送一次完整菜单同步，既刷新背包槽位，又不会写错槽位。
 *
 * <p>目标模组不在编译期依赖中，因此用字符串目标和 {@code @Pseudo}。{@code tickActive} 的外部
 * 类调用在正式环境是 SRG 名、开发环境是官方名，所以两种目标各放一个 {@code @Redirect}，
 * 两边都设 {@code require = 0}，只会命中适用的那个。
 */
@Pseudo
@Mixin(targets = "net.fxnt.fxntstorage.backpack.upgrade.feeder.FeederUpgrade", remap = false)
public abstract class FeederUpgradeMixin
{
    private static final String BACKPACK_MENU = "net.fxnt.fxntstorage.backpack.client.menu.BackpackMenu";

    @Redirect(method = "tickActive", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;m_9829_(Lnet/minecraft/network/protocol/Packet;)V"),
            remap = false, require = 0)
    private void misc$guardFeederSlotPacketSrg(ServerGamePacketListenerImpl connection, Packet<?> packet)
    {
        misc$syncBackpackMenuIfOpen(connection);
    }

    @Redirect(method = "tickActive", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;send(Lnet/minecraft/network/protocol/Packet;)V"),
            remap = false, require = 0)
    private void misc$guardFeederSlotPacketNamed(ServerGamePacketListenerImpl connection, Packet<?> packet)
    {
        misc$syncBackpackMenuIfOpen(connection);
    }

    private static void misc$syncBackpackMenuIfOpen(ServerGamePacketListenerImpl connection)
    {
        ServerPlayer player = connection.player;
        if (player == null)
        {
            return;
        }

        AbstractContainerMenu menu = player.containerMenu;
        if (menu != null && BACKPACK_MENU.equals(menu.getClass().getName()))
        {
            menu.sendAllDataToRemote();
        }
    }
}
