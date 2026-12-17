package com.frnc.misc;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;

/**
 * 模组配置。走 Forge 标准配置系统，生成在 {@code config/misc-common.toml}。
 *
 * <p>二段跳 / 鞘翅飞行开关 / 掉落物清理 / 附魔金苹果强化已拆分为独立模组
 * {@code better_experience}，对应配置项一并迁出；这里只剩神化 × L2Hostility 的总开关
 * 与 Spore 幻影实体数量上限。
 */
@Mod.EventBusSubscriber(modid = Misc.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class Config
{
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    private static final ForgeConfigSpec.BooleanValue APOTHESIS_L2HOSTILITY_FIX_ENABLED = BUILDER
            .comment("Master switch for the Apotheosis + L2Hostility integration: makes mobs spawned by Apotheosis spawners (including chorus-fruit No-AI spawners) receive L2Hostility levels and affixes")
            .define("apotheosisL2HostilityFixEnabled", true);

    private static final ForgeConfigSpec.DoubleValue SPORE_ANVIL_MERGE_STAT_MULTIPLIER = BUILDER
            .comment("Spore 铁砧合并时，附加伤害/保护/韧性/幸运/额外耐久的上限 = Spore 配置值 × 该倍数（默认 5）")
            .defineInRange("sporeAnvilMergeStatMultiplier", 5.0D, 1.0D, 100.0D);

    private static final ForgeConfigSpec.IntValue MAX_SPORE_ILLUSIONS_PER_LEVEL = BUILDER
            .comment("每个维度最多保留的 spore:illusion 实体数。由 Spore 的消失管理系统（HandlerEvents.cleanUpMobs，约每 1200 tick）作为额外类别执行：遵守 Spore 的禁用开关、despawn_blacklist、命名实体豁免，并按离玩家最远优先移除。设为 0 关闭。")
            .defineInRange("maxSporeIllusionsPerLevel", 64, 0, 4096);

    static final ForgeConfigSpec SPEC = BUILDER.build();

    public static boolean apotheosisL2HostilityFixEnabled;

    public static double sporeAnvilMergeStatMultiplier = 5.0D;

    public static int maxSporeIllusionsPerLevel = 64;

    @SubscribeEvent
    static void onLoad(final ModConfigEvent event)
    {
        apotheosisL2HostilityFixEnabled = APOTHESIS_L2HOSTILITY_FIX_ENABLED.get();
        sporeAnvilMergeStatMultiplier = SPORE_ANVIL_MERGE_STAT_MULTIPLIER.get();
        maxSporeIllusionsPerLevel = MAX_SPORE_ILLUSIONS_PER_LEVEL.get();
    }
}
