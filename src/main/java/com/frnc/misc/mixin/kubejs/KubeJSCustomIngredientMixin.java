package com.frnc.misc.mixin.kubejs;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.CraftingHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Method;

/**
 * KubeJS 补丁：把带 {@code "type"} 字段的自定义原料交回 Forge 解析。
 *
 * <p>背景：KubeJS 在解析配方时会先把原料转成自己的 {@code InputItem}。对带
 * {@code "type"} 的自定义原料（例如 Create: Biotech 的
 * {@code create_biotech:captured_entity_box}），这条路径在部分版本里会得到空原料，
 * 于是配方被丢弃或 ingredient 变成空；日志里表现为
 * {@code Ingredient 'ingredient' can't be empty!}（悦灵快递员等需要“装有生物的纸箱”的配方）。
 *
 * <p>本 Mixin 直接拦在 {@code RecipeJS.readInputItem} 的入口：只要参数是带
 * {@code "type"} 的 JSON 对象，就先走 Forge 的
 * {@link CraftingHelper#getIngredient(JsonElement, boolean)}（即正常的
 * {@code IIngredientSerializer} 反序列化，会保留 create_biotech 的
 * “纸箱 + 生物实体”匹配逻辑），成功就构造对应的 KubeJS InputItem 返回；
 * 只有 Forge 解析失败或返回空原料时才放弃，交回 KubeJS 原逻辑处理。
 *
 * <p>目标类用字符串声明，且只用反射调用 KubeJS 的 {@code InputItem.of}，
 * 所以本项目不需要在编译期依赖 KubeJS。
 */
@Pseudo
@Mixin(targets = "dev.latvian.mods.kubejs.recipe.RecipeJS", remap = false)
public abstract class KubeJSCustomIngredientMixin
{
    /** create_biotech 纸箱原料的类型 ID（Forge 注册失败时的兜底，反射调用它的 serializer） */
    private static final String CREATE_BIOTECH_BOX_TYPE = "create_biotech:captured_entity_box";

    private static Method kubejsInputItemOf;
    private static boolean kubejsInputItemOfLooked;

    private static Method biotechSerializerParse;
    private static Object biotechSerializer;
    private static boolean biotechSerializerLooked;

    @Inject(method = "readInputItem", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void misc$forgeCustomIngredient(Object from, CallbackInfoReturnable<Object> cir)
    {
        JsonElement json;
        if (from instanceof JsonElement)
        {
            json = (JsonElement) from;
        }
        else if (from instanceof java.util.Map<?, ?>)
        {
            // 某些 KubeJS 版本会把 JSON 对象先转成 Map 再交给组件解析
            json = new com.google.gson.Gson().toJsonTree(from);
        }
        else
        {
            return;
        }

        if (!json.isJsonObject())
        {
            return;
        }

        JsonObject obj = json.getAsJsonObject();
        if (!obj.has("type") || !obj.get("type").isJsonPrimitive())
        {
            return;
        }

        int count = obj.has("count") && obj.get("count").isJsonPrimitive() ? obj.get("count").getAsInt() : 1;
        Ingredient ingredient = misc$parseCustomIngredient(obj);
        if (ingredient == null || ingredient.isEmpty())
        {
            return;
        }

        Object inputItem = misc$toInputItem(ingredient, count);
        if (inputItem != null)
        {
            cir.setReturnValue(inputItem);
        }
    }

    /** 先走 Forge 注册表，失败时对 create_biotech 纸箱做一次 serializer 反射兜底。 */
    private static Ingredient misc$parseCustomIngredient(JsonObject obj)
    {
        try
        {
            Ingredient parsed = CraftingHelper.getIngredient(obj, false);
            if (parsed != null && !parsed.isEmpty())
            {
                return parsed;
            }
        }
        catch (Throwable ignored)
        {
            // 未知/未注册类型：继续尝试下面的兼容兜底
        }

        if (CREATE_BIOTECH_BOX_TYPE.equals(obj.get("type").getAsString()))
        {
            try
            {
                if (!biotechSerializerLooked)
                {
                    biotechSerializerLooked = true;
                    Class<?> serializerClass = Class.forName(
                            "com.nobodiiiii.createbiotech.content.cardboardbox.CapturedEntityBoxIngredient$Serializer");
                    biotechSerializer = serializerClass.getField("INSTANCE").get(null);
                    biotechSerializerParse = serializerClass.getMethod("parse", JsonObject.class);
                }
                if (biotechSerializer != null && biotechSerializerParse != null)
                {
                    Object parsed = biotechSerializerParse.invoke(biotechSerializer, obj);
                    if (parsed instanceof Ingredient)
                    {
                        return (Ingredient) parsed;
                    }
                }
            }
            catch (Throwable ignored)
            {
                // 目标模组不存在或版本变化：交回 KubeJS 原逻辑
            }
        }

        return null;
    }

    /** 反射构造 KubeJS InputItem，避免编译期依赖 KubeJS。 */
    private static Object misc$toInputItem(Ingredient ingredient, int count)
    {
        try
        {
            if (!kubejsInputItemOfLooked)
            {
                kubejsInputItemOfLooked = true;
                kubejsInputItemOf = Class.forName("dev.latvian.mods.kubejs.item.InputItem")
                        .getMethod("of", Ingredient.class, int.class);
            }
            return kubejsInputItemOf == null ? null : kubejsInputItemOf.invoke(null, ingredient, count);
        }
        catch (Throwable ignored)
        {
            return null;
        }
    }
}
