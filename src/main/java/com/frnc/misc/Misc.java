package com.frnc.misc;

import com.frnc.misc.mechanics.CreateModification.CreateConfigHandler;
import com.frnc.misc.mechanics.apotheotic_l2hostility.ApotheoticL2HostilityConfigHandler;
import com.frnc.misc.mechanics.curse_break.CurseBreakBrewing;
import com.frnc.misc.mechanics.curse_break.CurseBreakEffects;
import com.frnc.misc.mechanics.curse_break.CurseBreakPotions;
import com.frnc.misc.mechanics.recall_potion.RecallPotionItems;
import com.frnc.misc.mechanics.timid_curse.TimidCurseItems;
import com.mojang.logging.LogUtils;
import dev.xkmc.l2hostility.init.registrate.LHBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.MissingMappingsEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * 杂项修改（misc）主入口。
 *
 * <p>当前内容：Create 过滤器识别神化属性、神化刷怪笼 × L2Hostility 联动、Create 锁链传动带
 * 长度、主菜单精简、怯懦诅咒、回归药水、击杀掉落。
 *
 * <p>二段跳 / 鞘翅飞行开关 / 掉落物清理 / 附魔金苹果强化（含对应 mixin 与数据包）
 * 已拆分到独立模组 {@code better_experience}，液体燃料已拆分到 {@code create_better_liquid_fuel}。
 */
@Mod(Misc.MOD_ID)
public class Misc
{
    // Define mod id in a common place for everything to reference
    public static final String MOD_ID = "misc";
    // Directly reference a slf4j logger
    private static final Logger LOGGER = LogUtils.getLogger();

    public Misc(FMLJavaModLoadingContext context)
    {
        IEventBus modEventBus = context.getModEventBus();

        // Register the commonSetup method for modloading
        modEventBus.addListener(this::commonSetup);

        // Register ourselves for server and other game events we are interested in
        MinecraftForge.EVENT_BUS.register(this);

        // Register the item to a creative tab
        modEventBus.addListener(this::addCreative);

        // Register 「怯懦诅咒」(Curse of Timid) Curio 饰品
        TimidCurseItems.ITEMS.register(modEventBus);

        // Register 「回归药水」(Recall Potion) 消耗品
        RecallPotionItems.ITEMS.register(modEventBus);

        // Register 「破咒秘药」: 效果 / 药水 (瓶子使用原版药水物品)
        CurseBreakEffects.EFFECTS.register(modEventBus);
        CurseBreakPotions.POTIONS.register(modEventBus);

        // Register our mod's ForgeConfigSpec so that Forge can create and load the config file for us
        context.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void commonSetup(final FMLCommonSetupEvent event)
    {
        // Some common setup code
        LOGGER.info("HELLO FROM COMMON SETUP");

        // Allow L2Hostility to level No-AI mobs (Apotheosis chorus-fruit spawners)
        ApotheoticL2HostilityConfigHandler.applyOverrides();

        // 炼药台配方: 破咒秘药基础版 / 升级版
        event.enqueueWork(CurseBreakBrewing::register);
    }

    // Add the frnc block item to the building blocks tab
    private void addCreative(BuildCreativeModeTabContentsEvent event)
    {
        // 将「怯懦诅咒」与「回归药水」挂靠到莱特兰·恶意(L2 Hostility)的创造标签页
        if (event.getTab() == LHBlocks.TAB.get())
        {
            event.accept(TimidCurseItems.CURSE_OF_TIMID.get());
            event.accept(RecallPotionItems.RECALL_POTION.get());
            event.accept(PotionUtils.setPotion(new ItemStack(Items.POTION), CurseBreakPotions.CURSE_BREAK.get()));
            event.accept(PotionUtils.setPotion(new ItemStack(Items.POTION), CurseBreakPotions.LONG_CURSE_BREAK.get()));
            event.accept(PotionUtils.setPotion(new ItemStack(Items.SPLASH_POTION), CurseBreakPotions.CURSE_BREAK.get()));
            event.accept(PotionUtils.setPotion(new ItemStack(Items.SPLASH_POTION), CurseBreakPotions.LONG_CURSE_BREAK.get()));
            event.accept(PotionUtils.setPotion(new ItemStack(Items.LINGERING_POTION), CurseBreakPotions.CURSE_BREAK.get()));
            event.accept(PotionUtils.setPotion(new ItemStack(Items.LINGERING_POTION), CurseBreakPotions.LONG_CURSE_BREAK.get()));
        }
    }

    // You can use SubscribeEvent and let the Event Bus discover methods to call
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event)
    {
        // Do something when the server starts
        LOGGER.info("HELLO from server starting");

        // 覆写 Create 锁链传送带最大连接长度 (32 -> 512):
        // 该值位于 SERVER 配置, 进服时才加载, 故不能在 commonSetup 调用; ServerStarting 晚于配置加载
        CreateConfigHandler.applyOverrides();
    }

    /**
     * 旧版破咒秘药使用自定义瓶物品 (misc:curse_break_potion / misc:splash_curse_break_potion)。
     * 改为标准药水路线后, 在读取旧存档时把它们直接重映射为原版药水物品;
     * ItemStack 上的 Potion NBT 会原样保留, 因此旧物品不会丢失。
     */
    @SubscribeEvent
    public void onMissingMappings(MissingMappingsEvent event)
    {
        for (var mapping : event.getAllMappings(ForgeRegistries.Keys.ITEMS))
        {
            if (!Misc.MOD_ID.equals(mapping.getKey().getNamespace()))
            {
                continue;
            }
            switch (mapping.getKey().getPath())
            {
                case "curse_break_potion" -> mapping.remap(Items.POTION);
                case "splash_curse_break_potion" -> mapping.remap(Items.SPLASH_POTION);
                default ->
                {
                }
            }
        }
    }

    // You can use EventBusSubscriber to automatically register all static methods in the class annotated with @SubscribeEvent
    @Mod.EventBusSubscriber(modid = MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents
    {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event)
        {
            // Some client setup code
            LOGGER.info("HELLO FROM CLIENT SETUP");
            LOGGER.info("MINECRAFT NAME >> {}", Minecraft.getInstance().getUser().getName());
        }
    }
}
