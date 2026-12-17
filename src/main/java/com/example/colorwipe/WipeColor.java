package com.example.colorwipe;

import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;

public enum WipeColor {
    WHITE("White", 0xFFFFFF, "pale_oak", "snow snow_block powder_snow calcite diorite polished_diorite quartz_block smooth_quartz quartz_pillar iron_block bone_block"),
    ORANGE("Orange", 0xFF9A1F, "acacia", "pumpkin carved_pumpkin jack_o_lantern lava copper_ore deepslate_copper_ore copper_block red_sand"),
    MAGENTA("Magenta", 0xFF00FF, "", "allium lilac"),
    LIGHT_BLUE("Light Blue", 0x7FCBFF, "", "diamond_ore deepslate_diamond_ore diamond_block water ice packed_ice"),
    YELLOW("Yellow", 0xFFFF33, "birch", "sand sandstone hay_block gold_ore deepslate_gold_ore gold_block raw_gold_block glowstone sponge dandelion sunflower bee_nest"),
    LIME("Lime", 0x80FF20, "", "melon slime_block"),
    PINK("Pink", 0xFF8FB8, "cherry", "cherry_leaves pink_petals peony brain_coral_block"),
    GRAY("Gray", 0x808080, "", "stone cobblestone deepslate cobbled_deepslate tuff gravel"),
    LIGHT_GRAY("Light Gray", 0xC0C0C0, "", "andesite polished_andesite clay"),
    CYAN("Cyan", 0x1FC8C8, "warped", "prismarine prismarine_bricks dark_prismarine warped_wart_block sculk"),
    PURPLE("Purple", 0xA040E0, "", "amethyst_block budding_amethyst amethyst_cluster mycelium purpur_block obsidian"),
    BLUE("Blue", 0x4466FF, "", "lapis_ore deepslate_lapis_ore lapis_block water cornflower"),
    BROWN("Brown", 0x9A6A3A, "oak spruce jungle dark_oak", "dirt coarse_dirt rooted_dirt farmland dirt_path mud podzol"),
    GREEN("Green", 0x35B020, "", "grass_block short_grass tall_grass fern large_fern bush vine moss_block moss_carpet cactus sugar_cane lily_pad seagrass tall_seagrass emerald_ore deepslate_emerald_ore emerald_block"),
    RED("Red", 0xFF3030, "mangrove crimson", "redstone_ore deepslate_redstone_ore redstone_block netherrack poppy rose_bush tnt nether_wart_block"),
    BLACK("Black", 0x333333, "", "coal_ore deepslate_coal_ore coal_block blackstone basalt smooth_basalt obsidian");

    public final String label;
    public final int rgb;
    private final String[] woods;
    private final Set<String> extras;

    WipeColor(String label, int rgb, String woods, String extras) {
        this.label = label;
        this.rgb = rgb;
        this.woods = woods.isEmpty() ? new String[0] : woods.split(" ");
        this.extras = Set.of(extras.split(" "));
    }

    public boolean matches(BlockState state) {
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        if (extras.contains(id)) return true;
        if (this == GREEN && id.endsWith("_leaves")) return true;

        // Dyed blocks: wool, concrete, terracotta, glass, etc.
        String dye = name().toLowerCase(java.util.Locale.ROOT) + "_";
        if (id.startsWith(dye)) return true;

        String base = id.replace("stripped_", "");
        for (String wood : woods) {
            if (base.startsWith(wood + "_")
                    && base.matches(".*_(log|wood|stem|hyphae|planks|slab|stairs|fence|fence_gate|door|trapdoor)")) {
                return true;
            }
        }
        return false;
    }
}
