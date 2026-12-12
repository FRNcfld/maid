package com.frnc.misc.compat.jei;

import com.Harbinger.Spore.Compat.GraftingCraftingCategory;
import com.Harbinger.Spore.Compat.SurgeryCraftingCategory;
import com.Harbinger.Spore.Core.SMenu;
import com.Harbinger.Spore.Screens.GraftingMenu;
import com.Harbinger.Spore.Screens.SurgeryMenu;
import com.frnc.misc.Misc;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.resources.ResourceLocation;

/**
 * Spore 的 JEI 联动补丁：给手术台 / 移植台的配方页补上「+ 号配方转移」。
 *
 * <p>Spore 2.2.0j 自带的 {@code JeiSporePlugin} 只注册了分类、配方和 GUI 点击区域，
 * <strong>没有注册任何配方转移处理器</strong>；所以 JEI 配方页右下角的 + 按钮对
 * 手术/移植台一直是灰的，玩家得自己一格一格摆材料。这里用 JEI 的
 * {@code BasicRecipeTransferInfo} 把「配方输入槽」按顺序映射到机器库存槽位上。</p>
 *
 * <p>槽位映射来自反编译核对（Spore 2.2.0j）：</p>
 * <ul>
 *   <li>手术台 {@code SurgeryMenu}：玩家背包 0..35，机器库存 36..55（20 格）；
 *       {@code SurgeryRecipe.matches} 只比对容器 0..15，而 JEI 手术分类也只放 16 个输入槽，
 *       所以映射 36..51 共 16 格。</li>
 *   <li>移植台 {@code GraftingMenu}：玩家背包 0..35，机器库存 36..38（3 格）；
 *       {@code GraftingRecipe.matches} 只比对容器 21..23，JEI 分类也正好 3 个输入槽，
 *       对应菜单 36..38。</li>
 *   <li>注射台 {@code InjectionMenu}：这个菜单<strong>一个槽都没有</strong>，而且
 *       {@code InjectionRecipe} 也没有 ingredients（只有 entityId/type/result），
 *       没有任何可转移的材料，所以不注册。</li>
 * </ul>
 *
 * <p>配方里的「stitches 催化剂」槽是 {@code CATALYST} 角色，JEI 的转移逻辑不会带上它，
 * 玩家仍需手动补那一格——这与实际手术台的判定一致（催化剂不参与配方匹配）。</p>
 *
 * <p>本类只在 JEI 存在时才会被 JEI 的插件扫描加载；JEI 未安装时不会按类初始化，
 * 因此 build.gradle 里对 JEI 只用 compileOnly。</p>
 */
@JeiPlugin
public class SporeJeiTransferPlugin implements IModPlugin
{
    /** 玩家背包槽位数：0..35（27 背包 + 9 快捷栏）。 */
    private static final int PLAYER_SLOT_COUNT = 36;

    private static final ResourceLocation UID = new ResourceLocation(Misc.MOD_ID, "spore_transfer");

    @Override
    public ResourceLocation getPluginUid()
    {
        return UID;
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration)
    {
        // 手术台：机器库存从菜单槽 36 开始，配方最多 16 个输入
        registration.addRecipeTransferHandler(
                SurgeryMenu.class,
                SMenu.SURGERY_MENU.get(),
                SurgeryCraftingCategory.SURGERY_TYPE,
                PLAYER_SLOT_COUNT, 16,
                0, PLAYER_SLOT_COUNT);

        // 移植台：机器库存从菜单槽 36 开始，配方 3 个输入
        registration.addRecipeTransferHandler(
                GraftingMenu.class,
                SMenu.GRAFTING_MENU.get(),
                GraftingCraftingCategory.GRAFTING_TYPE,
                PLAYER_SLOT_COUNT, 3,
                0, PLAYER_SLOT_COUNT);
    }
}
