package it.livemap.plugin;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.logging.Level;

public class LiveMapPlugin extends JavaPlugin {

    private static LiveMapPlugin instance;

    private String backendUrl;
    private String apiToken;
    private String websiteUrl;
    private String serverId;
    private int updateIntervalSeconds;

    private TileManager tileManager;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        loadConfigValues();

        getCommand("map").setExecutor(new MapCommand(this));

        tileManager = new TileManager(this);
        getServer().getPluginManager().registerEvents(new BlockChangeListener(tileManager), this);

        // Invio periodico posizione/stato giocatori (asincrono, solo rete)
        long ticks = Math.max(1, updateIntervalSeconds) * 20L;
        Bukkit.getScheduler().runTaskTimerAsynchronously(this, this::sendPlayerUpdate, ticks, ticks);

        // Scansione iniziale del terreno + aggiornamenti incrementali (poche righe di blocchi per tick,
        // cosi' non si blocca mai il server anche quando si generano chunk nuovi)
        tileManager.startInitialScan();
        Bukkit.getScheduler().runTaskTimer(this, tileManager::tick, 20L, 1L);

        getLogger().info("LiveMap abilitato. Mappa: " + websiteUrl);
    }

    @Override
    public void onDisable() {
        getLogger().info("LiveMap disabilitato.");
    }

    private void loadConfigValues() {
        FileConfiguration cfg = getConfig();
        backendUrl = trimTrailingSlash(cfg.getString("backend-url", ""));
        apiToken = cfg.getString("api-token", "");
        websiteUrl = cfg.getString("website-url", backendUrl);
        serverId = cfg.getString("server-id", "server1");
        updateIntervalSeconds = cfg.getInt("update-interval-seconds", 2);
    }

    private String trimTrailingSlash(String s) {
        if (s == null) return "";
        return s.endsWith("/") ? s.substring(0, s.length() - 1) : s;
    }

    private void sendPlayerUpdate() {
        if (backendUrl.isEmpty()) return;

        StringBuilder json = new StringBuilder();
        json.append("{\"serverId\":\"").append(escape(serverId)).append("\",\"players\":[");

        boolean first = true;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!first) json.append(",");
            first = false;
            json.append("{")
                    .append("\"uuid\":\"").append(p.getUniqueId()).append("\",")
                    .append("\"name\":\"").append(escape(p.getName())).append("\",")
                    .append("\"world\":\"").append(escape(p.getWorld().getName())).append("\",")
                    .append("\"x\":").append(p.getLocation().getX()).append(",")
                    .append("\"y\":").append(p.getLocation().getY()).append(",")
                    .append("\"z\":").append(p.getLocation().getZ()).append(",")
                    .append("\"health\":").append(p.getHealth()).append(",")
                    .append("\"maxHealth\":").append(p.getMaxHealth()).append(",")
                    .append("\"food\":").append(p.getFoodLevel()).append(",")
                    .append("\"armor\":").append(computeArmorPoints(p))
                    .append("}");
        }
        json.append("]}");

        postJson("/api/update", json.toString(), apiToken, "x-api-key");
    }

    private int computeArmorPoints(Player p) {
        int points = 0;
        if (p.getInventory().getHelmet() != null) points++;
        if (p.getInventory().getChestplate() != null) points++;
        if (p.getInventory().getLeggings() != null) points++;
        if (p.getInventory().getBoots() != null) points++;
        return points;
    }

    /**
     * Invia una richiesta POST asincrona (non blocca il thread chiamante) verso il backend.
     */
    void postJson(String path, String jsonBody, String key, String headerName) {
        if (backendUrl.isEmpty()) return;
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(backendUrl + path))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json; charset=utf-8")
                    .header(headerName, key == null ? "" : key)
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
                    .build();
            httpClient.sendAsync(request, HttpResponse.BodyHandlers.discarding())
                    .exceptionally(ex -> {
                        getLogger().log(Level.WARNING, "Errore invio dati a " + path + ": " + ex.getMessage());
                        return null;
                    });
        } catch (Exception e) {
            getLogger().log(Level.WARNING, "Errore costruzione richiesta " + path + ": " + e.getMessage());
        }
    }

    static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    public static LiveMapPlugin getInstance() {
        return instance;
    }

    public String getBackendUrl() {
        return backendUrl;
    }

    public String getApiToken() {
        return apiToken;
    }

    public String getWebsiteUrl() {
        return websiteUrl;
    }
}
