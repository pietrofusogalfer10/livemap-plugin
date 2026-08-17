package it.livemap.plugin;

import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;

/**
 * Marca una tile come "sporca" solo quando un blocco viene modificato vicino
 * alla superficie attuale (non conta se il giocatore scava in profondita').
 */
public class BlockChangeListener implements Listener {

    private final TileManager tileManager;

    public BlockChangeListener(TileManager tileManager) {
        this.tileManager = tileManager;
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        handle(event.getBlock());
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        handle(event.getBlock());
    }

    private void handle(Block block) {
        if (!block.getWorld().getName().equals(tileManager.getWorldName())) {
            return;
        }
        if (tileManager.isNearSurface(block)) {
            tileManager.markDirty(block.getX(), block.getZ());
        }
    }
}
