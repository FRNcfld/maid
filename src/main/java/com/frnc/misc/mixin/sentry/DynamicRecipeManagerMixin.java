package com.frnc.misc.mixin.sentry;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.Map;

/**
 * 修复哨戒动力臂 (sentrymechanicalarm 0.3.7) 的动态弹药切割配方注入失败。
 *
 * <p>根因：{@code DynamicRecipeManager.addRecipeToManager} 用
 * {@code RecipeManager.class.getDeclaredField("recipes")} 反射写入配方表，但
 * Forge 1.20.1 生产环境的字段名是 SRG 名 {@code f_44007_}，于是每次服务器启动都对
 * 每条弹药抛一次 {@code NoSuchFieldException: recipes}（日志 70 条栈），动态配方
 * 一条也注入不进去。
 *
 * <p>修复：在 {@code addRecipeToManager} 的 HEAD 取消原反射实现，改用
 * {@link RecipeManagerAccessor} 把新配方按 {RecipeType -> (id -> Recipe)} 写回
 * {@code recipes} 字段，语义与原实现一致。目标类是第三方模组类，用字符串声明并加
 * {@link Pseudo}，因此支持 sentrymechanicalarm 缺失时静默跳过，misc 也不需要编译期
 * 依赖它。
 */
@Pseudo
@Mixin(targets = "euphy.upo.sentrymechanicalarm.recipe.DynamicRecipeManager", remap = false)
public abstract class DynamicRecipeManagerMixin
{
    @Inject(method = "addRecipeToManager", at = @At("HEAD"), cancellable = true, remap = false)
    private static void misc$addRecipeToManager(RecipeManager recipeManager, Recipe<?> recipe, CallbackInfo ci)
    {
        RecipeManagerAccessor accessor = (RecipeManagerAccessor) (Object) recipeManager;

        Map<RecipeType<?>, Map<ResourceLocation, Recipe<?>>> recipes =
                new HashMap<>(accessor.misc$getRecipes());
        Map<ResourceLocation, Recipe<?>> byType = new HashMap<>();
        Map<ResourceLocation, Recipe<?>> old = recipes.get(recipe.getType());
        if (old != null)
        {
            byType.putAll(old);
        }
        byType.put(recipe.getId(), recipe);
        recipes.put(recipe.getType(), byType);
        accessor.misc$setRecipes(recipes);

        ci.cancel();
    }
}
