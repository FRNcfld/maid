package com.frnc.misc.mechanics.curse_break;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.brewing.BrewingRecipe;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.common.brewing.IBrewingRecipe;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * 破咒秘药的炼药台配方 (通过 Forge {@link BrewingRecipeRegistry} 注册):
 * <ul>
 *   <li>恶意净化药水 (l2hostility:bottle_of_sanity) + 破咒遗骨 (l2hostility:imagine_breaker)
 *       → 基础版破咒秘药 (30 秒);</li>
 *   <li>基础版破咒秘药 + 永恒嗜魔弹 (l2hostility:eternal_witch_charge)
 *       → 升级版破咒秘药 (3 分钟);</li>
 *   <li>基础版 / 升级版破咒秘药 + 火药 → 对应的喷溅型破咒秘药。</li>
 * </ul>
 *
 * <p>基础版与升级版共用同一个物品, 通过堆叠上的 {@code Potion} NBT 区分,
 * 因此升级与喷溅配方必须按 NBT 匹配输入, 使用自定义 {@link IBrewingRecipe}。
 */
public final class CurseBreakBrewing
{
    private static final ResourceLocation BOTTLE_OF_SANITY_ID =
            ResourceLocation.fromNamespaceAndPath("l2hostility", "bottle_of_sanity");
    private static final ResourceLocation IMAGINE_BREAKER_ID =
            ResourceLocation.fromNamespaceAndPath("l2hostility", "imagine_breaker");
    private static final ResourceLocation ETERNAL_WITCH_CHARGE_ID =
            ResourceLocation.fromNamespaceAndPath("l2hostility", "eternal_witch_charge");

    private CurseBreakBrewing()
    {
    }

    /** 在 FMLCommonSetupEvent 中调用 (主线程), 此时所有物品已注册。 */
    public static void register()
    {
        Item bottleOfSanity = ForgeRegistries.ITEMS.getValue(BOTTLE_OF_SANITY_ID);
        Item imagineBreaker = ForgeRegistries.ITEMS.getValue(IMAGINE_BREAKER_ID);
        Item eternalWitchCharge = ForgeRegistries.ITEMS.getValue(ETERNAL_WITCH_CHARGE_ID);
        if (bottleOfSanity == null || imagineBreaker == null || eternalWitchCharge == null)
        {
            return;
        }

        Item baseItem = CurseBreakItems.CURSE_BREAK_POTION.get();
        Item splashItem = CurseBreakItems.SPLASH_CURSE_BREAK_POTION.get();

        // 恶意净化药水 + 破咒遗骨 → 基础版破咒秘药 (30 秒)
        BrewingRecipeRegistry.addRecipe(new BrewingRecipe(
                Ingredient.of(bottleOfSanity),
                Ingredient.of(imagineBreaker),
                potionStack(baseItem, CurseBreakPotions.CURSE_BREAK.get())));

        // 基础版破咒秘药 + 永恒嗜魔弹 → 升级版破咒秘药 (3 分钟)
        BrewingRecipeRegistry.addRecipe(new PotionMixRecipe(
                stack -> isBasePotion(stack, baseItem),
                stack -> stack.is(eternalWitchCharge),
                () -> potionStack(baseItem, CurseBreakPotions.LONG_CURSE_BREAK.get())));

        // 基础版破咒秘药 + 火药 → 喷溅型破咒秘药
        BrewingRecipeRegistry.addRecipe(new PotionMixRecipe(
                stack -> isBasePotion(stack, baseItem),
                stack -> stack.is(Items.GUNPOWDER),
                () -> potionStack(splashItem, CurseBreakPotions.CURSE_BREAK.get())));

        // 升级版破咒秘药 + 火药 → 喷溅型升级版破咒秘药
        BrewingRecipeRegistry.addRecipe(new PotionMixRecipe(
                stack -> isLongPotion(stack, baseItem),
                stack -> stack.is(Items.GUNPOWDER),
                () -> potionStack(splashItem, CurseBreakPotions.LONG_CURSE_BREAK.get())));
    }

    private static boolean isBasePotion(ItemStack stack, Item baseItem)
    {
        return stack.is(baseItem) && CurseBreakPotions.potionOf(stack) == CurseBreakPotions.CURSE_BREAK.get();
    }

    private static boolean isLongPotion(ItemStack stack, Item baseItem)
    {
        return stack.is(baseItem) && CurseBreakPotions.potionOf(stack) == CurseBreakPotions.LONG_CURSE_BREAK.get();
    }

    private static ItemStack potionStack(Item item, Potion potion)
    {
        return PotionUtils.setPotion(new ItemStack(item), potion);
    }

    /** 按谓词匹配输入/材料并输出带药水 NBT 的药水堆叠的自定义炼药配方。 */
    private static final class PotionMixRecipe implements IBrewingRecipe
    {
        private final Predicate<ItemStack> input;
        private final Predicate<ItemStack> ingredient;
        private final Supplier<ItemStack> output;

        private PotionMixRecipe(Predicate<ItemStack> input, Predicate<ItemStack> ingredient, Supplier<ItemStack> output)
        {
            this.input = input;
            this.ingredient = ingredient;
            this.output = output;
        }

        @Override
        public boolean isInput(ItemStack stack)
        {
            return this.input.test(stack);
        }

        @Override
        public boolean isIngredient(ItemStack stack)
        {
            return this.ingredient.test(stack);
        }

        @Override
        public ItemStack getOutput(ItemStack input, ItemStack ingredient)
        {
            return this.input.test(input) && this.ingredient.test(ingredient)
                    ? this.output.get()
                    : ItemStack.EMPTY;
        }
    }
}
