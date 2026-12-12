package com.frnc.misc.mixin;

import com.frnc.misc.mechanics.anvil.SporeAnvilMerge;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 铁砧合并 Spore 武器/护甲：保留原版铁砧的耐久修复与附魔合并，再叠加两件装备上的
 * Spore 突变强化数值，并按“左槽优先、右槽补缺”的规则继承突变变体。
 *
 * <p>费用按合并后的叠加数值换算经验等级（见 {@link SporeAnvilMerge#costOf}），
 * 取「原版费用」与「叠加数值费用」中的较大值。整合包中的 Apotheosis 已移除原版
 * 40 级“过于昂贵”上限并按总经验扣费，因此本模组不再封顶。
 *
 * <p>逻辑在 {@link SporeAnvilMerge} 里，通过反射访问 Spore 的
 * {@code SporeWeaponData}/{@code SporeArmorData} 接口，不引入 Spore 编译期依赖。
 */
@Mixin(AnvilMenu.class)
public abstract class AnvilMutationMergeMixin
{
    @Shadow
    @Final
    private DataSlot cost;

    @Inject(method = "createResult", at = @At("TAIL"), require = 0)
    private void misc$mergeSporeGearMutations(CallbackInfo ci)
    {
        // getSlot(int) 继承自 AbstractContainerMenu; Mixin 类不继承 AnvilMenu,
        // 需先强转回目标类型才能在编译期解析到该方法。
        AnvilMenu menu = (AnvilMenu) (Object) this;

        ItemStack left = menu.getSlot(0).getItem();
        ItemStack right = menu.getSlot(1).getItem();
        ItemStack base = menu.getSlot(2).getItem();

        ItemStack merged = SporeAnvilMerge.merge(left, right, base);
        if (merged == null)
        {
            return;
        }

        menu.getSlot(2).set(merged);

        int mutationCost = SporeAnvilMerge.costOf(left, right);
        if (mutationCost > 0)
        {
            // 费用不封顶：整合包里的 Apotheosis 已用 AnvilMenuMixin.apoth_removeLevelCap
            // 把原版 40 级上限改成了 Integer.MAX_VALUE，并改为按总经验扣费；
            // 这里取「原版费用」与「叠加数值费用」的较大值即可。
            int finalCost = Math.max(this.cost.get(), mutationCost);
            this.cost.set(finalCost);
        }
    }
}
