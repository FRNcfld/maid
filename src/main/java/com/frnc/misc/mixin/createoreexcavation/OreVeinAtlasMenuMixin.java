package com.frnc.misc.mixin.createoreexcavation;

import java.lang.reflect.Field;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修复 Create Ore Excavation 的矿脉图册（Vein Atlas）在副手右键时界面一闪而过的问题。
 *
 * <p>该模组的 {@code OreVeinAtlasMenu} 在打开菜单时调用 {@code player.getMainHandItem()} 取图册，
 * 并且其 {@code stillValid} 也要求主手拿着图册。把图册放在副手右键时：
 * 客户端、服务端都把主手物品（通常是探矿杖或空手）存进菜单的 {@code heldItem}；
 * 服务端下一 tick 执行 {@code ServerPlayer.tick()} 检查菜单是否仍然有效，发现主手不是图册，
 * 立即关闭菜单，所以界面看起来只是闪了一下。
 *
 * <p>修复方式：
 * <ul>
 *   <li>在菜单四参数构造器 RETURN 处，如果传入的不是图册、而副手是图册，就把 {@code heldItem}
 *       换成副手图册。客户端三参数构造器和服务端的菜单提供者都会调用这个四参数构造器，
 *       因此两端拿到的都是同一份副手图册数据。</li>
 *   <li>让 {@code stillValid} 接受副手图册，避免服务端下一 tick 把界面关掉。</li>
 * </ul>
 *
 * <p>目标类不在本模组的编译期依赖中，因此只使用字符串目标 + 反射访问私有字段，并加
 * {@link Pseudo} 让未安装 Create Ore Excavation 时整个 mixin 自动跳过。
 */
@Pseudo
@Mixin(targets = "com.tom.createores.menu.OreVeinAtlasMenu", remap = false)
public abstract class OreVeinAtlasMenuMixin
{
    private static final String VEIN_ATLAS_ID = "createoreexcavation:vein_atlas";

    @Inject(
            method = "<init>(Lnet/minecraft/world/inventory/MenuType;ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At("RETURN"),
            remap = false,
            require = 0)
    private void misc$useOffhandAtlas(MenuType<?> menuType, int containerId, Inventory inventory,
                                      ItemStack mainHandStack, CallbackInfo ci)
    {
        if (inventory == null || inventory.player == null)
        {
            return;
        }

        ItemStack offhandStack = inventory.player.getOffhandItem();
        if (!misc$isVeinAtlas(mainHandStack) && misc$isVeinAtlas(offhandStack))
        {
            misc$setHeldItem(this, offhandStack);
        }
    }

    @Inject(
            method = "m_6875_",
            at = @At("HEAD"),
            cancellable = true,
            remap = false,
            require = 0)
    private void misc$allowOffhandAtlas(Player player, CallbackInfoReturnable<Boolean> cir)
    {
        if (player != null && misc$isVeinAtlas(player.getOffhandItem()))
        {
            cir.setReturnValue(true);
        }
    }

    private static boolean misc$isVeinAtlas(ItemStack stack)
    {
        if (stack == null || stack.isEmpty())
        {
            return false;
        }

        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id != null && VEIN_ATLAS_ID.equals(id.toString());
    }

    private static void misc$setHeldItem(Object menu, ItemStack stack)
    {
        try
        {
            Field field = menu.getClass().getDeclaredField("heldItem");
            field.setAccessible(true);
            field.set(menu, stack);
        }
        catch (ReflectiveOperationException | RuntimeException ignored)
        {
            // 版本变化时保持原版行为，不让 mixin 异常影响游戏
        }
    }
}
