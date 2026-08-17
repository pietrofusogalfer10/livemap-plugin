package it.livemap.plugin;

import org.bukkit.Material;

import java.awt.Color;
import java.util.EnumMap;
import java.util.Map;

/**
 * Associa ogni Material di Minecraft a un colore RGB approssimato, visto dall'alto.
 * Non pixel-perfect rispetto alla texture reale, ma sufficiente per una mappa stile Dynmap.
 */
public final class BlockColorPalette {

    private static final Map<Material, Color> COLORS = new EnumMap<>(Material.class);
    private static final Color FALLBACK = new Color(120, 120, 120);
    private static final Color VOID_COLOR = new Color(25, 25, 35);

    private static void set(Color color, Material... materials) {
        for (Material m : materials) {
            if (m != null) {
                COLORS.put(m, color);
            }
        }
    }

    static {
        // Erba e piante basse
        set(new Color(86, 174, 76),
                Material.GRASS_BLOCK, Material.SHORT_GRASS, Material.TALL_GRASS,
                Material.FERN, Material.LARGE_FERN, Material.VINE);

        // Foglie
        set(new Color(60, 130, 60),
                Material.OAK_LEAVES, Material.BIRCH_LEAVES, Material.SPRUCE_LEAVES,
                Material.JUNGLE_LEAVES, Material.ACACIA_LEAVES, Material.DARK_OAK_LEAVES,
                Material.MANGROVE_LEAVES, Material.CHERRY_LEAVES, Material.AZALEA_LEAVES);

        // Terra e strade
        set(new Color(134, 96, 67),
                Material.DIRT, Material.COARSE_DIRT, Material.ROOTED_DIRT, Material.DIRT_PATH,
                Material.FARMLAND, Material.MUD);

        // Pietra e derivati
        set(new Color(125, 125, 125),
                Material.STONE, Material.COBBLESTONE, Material.ANDESITE, Material.DIORITE,
                Material.GRANITE, Material.STONE_BRICKS, Material.MOSSY_COBBLESTONE,
                Material.MOSSY_STONE_BRICKS, Material.GRAVEL, Material.DEEPSLATE,
                Material.COBBLED_DEEPSLATE, Material.TUFF, Material.CALCITE);

        // Sabbia
        set(new Color(219, 208, 149),
                Material.SAND, Material.SANDSTONE, Material.SMOOTH_SANDSTONE, Material.CHISELED_SANDSTONE);
        set(new Color(150, 75, 40),
                Material.RED_SAND, Material.RED_SANDSTONE);

        // Acqua e lava
        set(new Color(64, 120, 200), Material.WATER, Material.BUBBLE_COLUMN);
        set(new Color(214, 101, 15), Material.LAVA);

        // Neve e ghiaccio
        set(new Color(240, 240, 250), Material.SNOW, Material.SNOW_BLOCK, Material.POWDER_SNOW);
        set(new Color(150, 200, 230), Material.ICE, Material.PACKED_ICE, Material.BLUE_ICE, Material.FROSTED_ICE);

        // Legno / tronchi / assi
        set(new Color(103, 78, 47),
                Material.OAK_LOG, Material.OAK_WOOD, Material.OAK_PLANKS,
                Material.SPRUCE_LOG, Material.SPRUCE_PLANKS,
                Material.DARK_OAK_LOG, Material.DARK_OAK_PLANKS,
                Material.JUNGLE_LOG, Material.JUNGLE_PLANKS,
                Material.ACACIA_LOG, Material.ACACIA_PLANKS,
                Material.BIRCH_LOG, Material.BIRCH_PLANKS,
                Material.MANGROVE_LOG, Material.MANGROVE_PLANKS,
                Material.CHERRY_LOG, Material.CHERRY_PLANKS);

        // Minerali e blocchi scuri
        set(new Color(90, 90, 100), Material.IRON_ORE, Material.DEEPSLATE_IRON_ORE, Material.IRON_BLOCK);
        set(new Color(40, 40, 45),
                Material.COAL_ORE, Material.DEEPSLATE_COAL_ORE, Material.OBSIDIAN, Material.BLACKSTONE);
        set(new Color(70, 70, 80), Material.BASALT, Material.SMOOTH_BASALT);

        // Nether
        set(new Color(110, 50, 45), Material.NETHERRACK);
        set(new Color(200, 90, 60), Material.NETHER_BRICKS);
        set(new Color(230, 210, 90), Material.GLOWSTONE);

        // End
        set(new Color(210, 220, 190), Material.END_STONE);
    }

    public static Color colorFor(Material material) {
        if (material == null || material == Material.AIR
                || material == Material.CAVE_AIR || material == Material.VOID_AIR) {
            return VOID_COLOR;
        }
        return COLORS.getOrDefault(material, FALLBACK);
    }

    private BlockColorPalette() {
    }
}
