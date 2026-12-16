package com.frnc.misc.mixin.sentry;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

/**
 * 向 misc 暴露 {@link RecipeManager} 的私有 {@code recipes} 字段。
 *
 * <p>用途见 {@link DynamicRecipeManagerMixin}：该 Mixin 取代了
 * sentrymechanicalarm 里对 {@code RecipeManager} 字段的字面名反射，改用本接口
 * 在开发/生产环境都能由 Mixin refmap 解析到 {@code f_44007_} 的访问器。
 */
@Mixin(RecipeManager.class)
public interface RecipeManagerAccessor
{
    @Accessor("recipes")
    Map<RecipeType<?>, Map<ResourceLocation, Recipe<?>>> misc$getRecipes();

    @Accessor("recipes")
    void misc$setRecipes(Map<RecipeType<?>, Map<ResourceLocation, Recipe<?>>> recipes);
}
