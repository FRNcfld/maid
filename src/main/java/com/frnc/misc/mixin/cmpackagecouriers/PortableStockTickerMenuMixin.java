package com.frnc.misc.mixin.cmpackagecouriers;

import java.lang.reflect.Field;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复 Create: Connected / Create Package Couriers 的便携仓储终端（{@code PortableStockTicker}）
 * 重进存档后，第一次用快捷键打开仓库管理员界面时分类不显示的问题。
 *
 * <p>该模组把地址、分类列表和隐藏分类缓存在物品单例的字段里。右键使用物品时会从
 * {@code ItemStack} 的 NBT 调 {@code loadAddressFromStack / loadCategoriesFromStack /
 * getHiddenCategoriesByPlayerFromStack} 并把<strong>返回值</strong>写回对应字段；但快捷键路径只打开菜单，
 * 两个端都直接 {@code new PortableStockTickerMenu}，没有做这一步。重启游戏后物品单例字段为空，
 * 界面自然就没有分类；右键一次后字段被装填，所以又能显示。
 *
 * <p>在菜单构造器 RETURN 处统一补一次装填，客户端和服务端都会执行，两条打开路径共用。
 * 注意三个 load/get 方法本身只返回数据，不会修改物品单例字段，因此这里必须把返回值反射写回字段。
 * 目标类不在编译期依赖中，因此用字符串目标 + 反射调用；{@code PortableStockTicker.find}
 * 和三个装填方法在 2.2.2 中都是 public。
 */
@Pseudo
@Mixin(targets = "com.kreidev.cmpackagecouriers.stock_ticker.PortableStockTickerMenu", remap = false)
public abstract class PortableStockTickerMenuMixin
{
    @Inject(method = "<init>", at = @At("RETURN"), remap = false, require = 0)
    private void misc$loadPortableStockTickerData(int containerId, Inventory inventory, CallbackInfo ci)
    {
        if (inventory == null)
        {
            return;
        }

        try
        {
            Class<?> tickerClass = Class.forName("com.kreidev.cmpackagecouriers.stock_ticker.PortableStockTicker");
            Object found = tickerClass.getMethod("find", Inventory.class).invoke(null, inventory);
            if (!(found instanceof ItemStack))
            {
                return;
            }

            ItemStack stack = (ItemStack) found;
            if (!tickerClass.isInstance(stack.getItem()))
            {
                return;
            }

            Object ticker = stack.getItem();
            Object address = tickerClass.getMethod("loadAddressFromStack", ItemStack.class).invoke(ticker, stack);
            Object categories = tickerClass.getMethod("loadCategoriesFromStack", ItemStack.class).invoke(ticker, stack);
            Object hiddenCategories = tickerClass.getMethod("getHiddenCategoriesByPlayerFromStack", ItemStack.class).invoke(ticker, stack);

            setField(tickerClass, ticker, "previouslyUsedAddress", address);
            setField(tickerClass, ticker, "categories", categories);
            setField(tickerClass, ticker, "hiddenCategoriesByPlayer", hiddenCategories);
        }
        catch (ReflectiveOperationException | RuntimeException ignored)
        {
            // 便携终端模组不存在或版本改动时，不影响菜单原有构造逻辑
        }
    }

    private static void setField(Class<?> tickerClass, Object ticker, String fieldName, Object value)
            throws ReflectiveOperationException
    {
        Field field = tickerClass.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(ticker, value);
    }
}
