package it.livemap.plugin;

import org.bukkit.Bukkit;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Gestisce la piramide di tile stile Dynmap: renderizza tile native 256x256
 * (1 blocco = 1 pixel) e le carica verso il backend, che si occupa di generare
 * i livelli di zoom "genitori" comprimendo le tile figlie.
 *
 * Per non bloccare il server, ogni tile viene renderizzata a piccoli lotti
 * (poche righe per tick) invece che tutta in una volta: leggere 256x256 blocchi
 * (e potenzialmente generare chunk mai esplorati) in un colpo solo causerebbe
 * un blocco percepibile del server (l'avviso "Can't keep up").
 */
public class TileManager {

    public static final int TILE_SIZE = 256;
    public static final int NATIVE_ZOOM = 4;

    /** Quante righe di blocchi renderizzare ad ogni tick: valore basso = meno lag, ma piu' lenta la scansione. */
    private static final int ROWS_PER_TICK = 4;
    private static final int SURFACE_THRESHOLD = 4;

    private final LiveMapPlugin plugin;
    private final String worldName;
    private final int initialScanRadius;

    private final Queue<TileKey> renderQueue = new LinkedList<>();
    private final Set<TileKey> queuedTiles = ConcurrentHashMap.newKeySet();

    // Stato della tile attualmente in corso di rendering (a lotti, tra un tick e l'altro)
    private TileKey currentTile;
    private BufferedImage currentImage;
    private int currentRow;

    public TileManager(LiveMapPlugin plugin) {
        this.plugin = plugin;
        this.worldName = plugin.getConfig().getString("tiles.world", "world");
        this.initialScanRadius = plugin.getConfig().getInt("tiles.initial-scan-radius", 2000);
    }

    /** Accoda tutte le tile necessarie a coprire il raggio configurato intorno allo spawn. */
    public void startInitialScan() {
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            plugin.getLogger().warning("Mondo '" + worldName + "' non trovato: scansione iniziale annullata.");
            return;
        }
        Location spawn = world.getSpawnLocation();
        int minTileX = Math.floorDiv(spawn.getBlockX() - initialScanRadius, TILE_SIZE);
        int maxTileX = Math.floorDiv(spawn.getBlockX() + initialScanRadius, TILE_SIZE);
        int minTileZ = Math.floorDiv(spawn.getBlockZ() - initialScanRadius, TILE_SIZE);
        int maxTileZ = Math.floorDiv(spawn.getBlockZ() + initialScanRadius, TILE_SIZE);

        int queued = 0;
        for (int tx = minTileX; tx <= maxTileX; tx++) {
            for (int tz = minTileZ; tz <= maxTileZ; tz++) {
                if (enqueue(new TileKey(NATIVE_ZOOM, tx, tz))) {
                    queued++;
                }
            }
        }
        plugin.getLogger().info("Scansione iniziale accodata: " + queued + " tile (verranno renderizzate gradualmente).");
    }

    /** Marca come "sporca" la tile che contiene il blocco modificato, solo se vicino alla superficie. */
    public void markDirty(int blockX, int blockZ) {
        int tx = Math.floorDiv(blockX, TILE_SIZE);
        int tz = Math.floorDiv(blockZ, TILE_SIZE);
        enqueue(new TileKey(NATIVE_ZOOM, tx, tz));
    }

    private boolean enqueue(TileKey key) {
        if (queuedTiles.add(key)) {
            renderQueue.add(key);
            return true;
        }
        return false;
    }

    public boolean isNearSurface(Block block) {
        int highestY = block.getWorld().getHighestBlockYAt(block.getX(), block.getZ());
        return Math.abs(block.getY() - highestY) <= SURFACE_THRESHOLD;
    }

    public String getWorldName() {
        return worldName;
    }

    /**
     * Da chiamare periodicamente sul thread principale (ogni tick va bene).
     * Renderizza un piccolo lotto di righe della tile corrente; quando una tile
     * e' completa la carica verso il backend e passa alla successiva in coda.
     */
    public void tick() {
        World world = Bukkit.getWorld(worldName);
        if (world == null) return;

        if (currentTile == null) {
            TileKey next = renderQueue.poll();
            if (next == null) return;
            currentTile = next;
            currentImage = new BufferedImage(TILE_SIZE, TILE_SIZE, BufferedImage.TYPE_INT_ARGB);
            currentRow = 0;
        }

        int baseX = currentTile.x() * TILE_SIZE;
        int baseZ = currentTile.y() * TILE_SIZE;
        int endRow = Math.min(currentRow + ROWS_PER_TICK, TILE_SIZE);

        for (int dx = currentRow; dx < endRow; dx++) {
            for (int dz = 0; dz < TILE_SIZE; dz++) {
                int worldX = baseX + dx;
                int worldZ = baseZ + dz;
                Block highest = world.getHighestBlockAt(worldX, worldZ, HeightMap.MOTION_BLOCKING_NO_LEAVES);
                Color color = BlockColorPalette.colorFor(highest.getType());
                currentImage.setRGB(dx, dz, color.getRGB());
            }
        }

        currentRow = endRow;

        if (currentRow >= TILE_SIZE) {
            finishCurrentTile();
        }
    }

    private void finishCurrentTile() {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(currentImage, "png", baos);
            String base64 = Base64.getEncoder().encodeToString(baos.toByteArray());

            String json = "{\"zoom\":" + currentTile.zoom() + ",\"x\":" + currentTile.x() + ",\"y\":" + currentTile.y()
                    + ",\"image\":\"" + base64 + "\"}";

            plugin.postJson("/api/tiles", json, plugin.getApiToken(), "x-api-key");
        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "Errore rendering tile " + currentTile + ": " + e.getMessage());
        } finally {
            queuedTiles.remove(currentTile);
            currentTile = null;
            currentImage = null;
            currentRow = 0;
        }
    }

    public record TileKey(int zoom, int x, int y) {
    }
}
