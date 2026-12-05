package com.example.nuclearmod;

import net.minecraftforge.common.ForgeConfigSpec;

public class NukeConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue SMALL_RADIUS, RADIUS, TSAR_RADIUS, BLOCKS_PER_TICK, FUSE_SECONDS,
            RADIATION_DAYS, CLOUD_DAYS, DECAY_CHANCE;
    public static final ForgeConfigSpec.DoubleValue FALLOUT_DENSITY;
    public static final ForgeConfigSpec.BooleanValue SHOCKWAVE, AI_ENABLED, AI_BUILD_RESTRICT, AI_NEW_TOKEN_PARAM;
    public static final ForgeConfigSpec.ConfigValue<String> AI_ENDPOINT, AI_KEY, AI_MODEL;
    public static final ForgeConfigSpec.IntValue AI_TOKENS_CHAT, AI_TOKENS_BUILD, AI_COOLDOWN, AI_MAX_BLOCKS, AI_BLOCKS_PER_TICK;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        SMALL_RADIUS = b.comment("Crater radius of the small (tactical) bomb").defineInRange("smallRadius", 16, 6, 100);
        RADIUS = b.comment("Crater radius of the standard bomb").defineInRange("blastRadius", 36, 8, 100);
        TSAR_RADIUS = b.comment("Crater radius of the Tsar bomb (big = lag!)").defineInRange("tsarRadius", 70, 20, 100);
        BLOCKS_PER_TICK = b.comment("Blocks removed per tick (lower = slower shockwave, less lag)").defineInRange("blocksPerTick", 2500, 200, 20000);
        FUSE_SECONDS = b.comment("Seconds between ignition and detonation").defineInRange("fuseSeconds", 6, 1, 10);
        RADIATION_DAYS = b.comment("Game days until the radiation zone around a blast is gone").defineInRange("radiationDays", 20, 1, 60);
        CLOUD_DAYS = b.comment("Game days the radioactive cloud drifts before it dissipates").defineInRange("cloudDays", 6, 1, 30);
        FALLOUT_DENSITY = b.comment("How much of the area around the crater turns into radioactive soil (0..1)").defineInRange("falloutDensity", 0.5, 0.0, 1.0);
        DECAY_CHANCE = b.comment("Radioactive soil decays on a random tick with chance 1/N (100 = a few game days on average)").defineInRange("soilDecayChance", 100, 1, 5000);
        SHOCKWAVE = b.comment("Shockwave breaks glass, doors, leaves and flowers far away").define("shockwave", true);
        b.push("ai");
        AI_ENABLED = b.comment("Turn the AI on. Yuki then answers chat messages that start with 'Yuki,' / 'Юки,'").define("enabled", false);
        AI_ENDPOINT = b.comment("Any OpenAI-compatible chat completions URL").define("endpoint", "https://api.openai.com/v1/chat/completions");
        AI_KEY = b.comment("Your API key. Keep this file private!").define("apiKey", "");
        AI_MODEL = b.comment("Model name of your provider").define("model", "gpt-4o");
        AI_NEW_TOKEN_PARAM = b.comment("Send max_completion_tokens instead of max_tokens (needed by some newer models)").define("useMaxCompletionTokens", false);
        AI_TOKENS_CHAT = b.defineInRange("chatMaxTokens", 400, 50, 4000);
        AI_TOKENS_BUILD = b.defineInRange("buildMaxTokens", 6000, 500, 32000);
        AI_COOLDOWN = b.comment("Seconds between requests per player").defineInRange("cooldownSeconds", 4, 0, 600);
        AI_MAX_BLOCKS = b.comment("Max blocks in one AI build").defineInRange("buildMaxBlocks", 30000, 100, 500000);
        AI_BLOCKS_PER_TICK = b.defineInRange("buildBlocksPerTick", 400, 20, 5000);
        AI_BUILD_RESTRICT = b.comment("Only creative players and operators may order builds").define("buildCreativeOrOpOnly", true);
        b.pop();
        SPEC = b.build();
    }

    public static int radiusFor(int tier) {
        return tier == 0 ? SMALL_RADIUS.get() : tier == 2 ? TSAR_RADIUS.get() : RADIUS.get();
    }
}
