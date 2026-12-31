package com.eren.lobbymanager.service;

import com.eren.lobbymanager.util.ServerIdentity;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Logger;

public final class MetricsReporter {

    private static final String METRICS_URL = "https://panel.itsazstudio.xyz/api/metrics";
    private static final Duration TIMEOUT = Duration.ofSeconds(5);
    private static final long PERIOD_SECONDS = 6 * 3600L;

    private static final AtomicReference<ScheduledExecutorService> EXECUTOR = new AtomicReference<>();

    private MetricsReporter() {
    }

    public static void start(Plugin plugin, boolean enabled) {
        Logger log = plugin.getLogger();
        if (!enabled) {
            log.info("Metrics disabled by config.");
            return;
        }
        ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "LobbyManager-Metrics");
            t.setDaemon(true);
            return t;
        });
        if (!EXECUTOR.compareAndSet(null, executor)) {
            executor.shutdownNow();
            return;
        }
        executor.scheduleAtFixedRate(() -> send(plugin), 0L, PERIOD_SECONDS, TimeUnit.SECONDS);
        log.info("Metrics reporting started.");
    }

    public static void shutdown() {
        ScheduledExecutorService executor = EXECUTOR.getAndSet(null);
        if (executor != null) {
            executor.shutdownNow();
        }
    }

    private static void send(Plugin plugin) {
        Logger log = plugin.getLogger();
        try {
            String pluginName = plugin.getPluginMeta().getName();
            String pluginVersion = plugin.getPluginMeta().getVersion();
            String mcVersion = Bukkit.getBukkitVersion();
            String fingerprint = ServerIdentity.compute();
            int players = Bukkit.getOnlinePlayers().size();
            String payload = "{\"plugin\":\"" + json(pluginName)
                + "\",\"pluginVersion\":\"" + json(pluginVersion)
                + "\",\"mcVersion\":\"" + json(mcVersion)
                + "\",\"fingerprint\":\"" + json(fingerprint)
                + "\",\"players\":" + players + "}";

            HttpClient client = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(METRICS_URL))
                .timeout(TIMEOUT)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build();

            HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
            int code = response.statusCode();
            if (code < 200 || code >= 300) {
                log.warning("Metrics ping failed (HTTP " + code + ")");
            }
        } catch (Exception e) {
            log.warning("Metrics ping failed: " + e.getMessage());
        }
    }

    private static String json(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
