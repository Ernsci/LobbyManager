package com.eren.lobbymanager.util;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public final class SchedulerCompat {

    private static final boolean FOLIA;

    static {
        boolean folia;
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            folia = true;
        } catch (Throwable t) {
            folia = false;
        }
        FOLIA = folia;
    }

    private SchedulerCompat() {
    }

    public static boolean isFolia() {
        return FOLIA;
    }

    public static void runGlobal(Plugin plugin, Runnable task) {
        if (FOLIA) {
            try {
                Object scheduler = Bukkit.class.getMethod("getGlobalRegionScheduler").invoke(null);
                scheduler.getClass().getMethod("execute", Plugin.class, Runnable.class).invoke(scheduler, plugin, task);
                return;
            } catch (Throwable ignored) {
            }
        }
        Bukkit.getScheduler().runTask(plugin, task);
    }

    public static void runAsync(Plugin plugin, Runnable task) {
        if (FOLIA) {
            try {
                Object scheduler = Bukkit.class.getMethod("getAsyncScheduler").invoke(null);
                Consumer<Object> consumer = scheduledTask -> task.run();
                scheduler.getClass().getMethod("runNow", Plugin.class, Consumer.class).invoke(scheduler, plugin, consumer);
                return;
            } catch (Throwable ignored) {
            }
        }
        Bukkit.getScheduler().runTaskAsynchronously(plugin, task);
    }

    public static Object runGlobalLater(Plugin plugin, Runnable task, long delayTicks) {
        if (FOLIA) {
            try {
                Object scheduler = Bukkit.class.getMethod("getGlobalRegionScheduler").invoke(null);
                return scheduler.getClass().getMethod("runDelayed", Plugin.class, Consumer.class, long.class)
                    .invoke(scheduler, plugin, (Consumer<Object>) scheduledTask -> task.run(), delayTicks);
            } catch (Throwable ignored) {
            }
        }
        return Bukkit.getScheduler().runTaskLater(plugin, task, delayTicks);
    }

    public static void runLater(Plugin plugin, Runnable task, long delayTicks) {
        runGlobalLater(plugin, task, delayTicks);
    }

    public static void runTimerAsync(Plugin plugin, Runnable task, long delayTicks, long periodTicks) {
        if (FOLIA) {
            try {
                Object scheduler = Bukkit.class.getMethod("getAsyncScheduler").invoke(null);
                Consumer<Object> consumer = scheduledTask -> task.run();
                long delayMs = delayTicks * 50L;
                long periodMs = periodTicks * 50L;
                scheduler.getClass().getMethod("runAtFixedRate", Plugin.class, Consumer.class, long.class, long.class, TimeUnit.class)
                    .invoke(scheduler, plugin, consumer, delayMs, periodMs, TimeUnit.MILLISECONDS);
                return;
            } catch (Throwable ignored) {
            }
        }
        Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, task, delayTicks, periodTicks);
    }

    public static void runAtEntity(Plugin plugin, Entity entity, Runnable task) {
        if (FOLIA) {
            try {
                Object scheduler = entity.getClass().getMethod("getScheduler").invoke(entity);
                scheduler.getClass().getMethod("run", Plugin.class, Consumer.class, Runnable.class)
                    .invoke(scheduler, plugin, (Consumer<Object>) scheduledTask -> task.run(), null);
                return;
            } catch (Throwable ignored) {
            }
        }
        Bukkit.getScheduler().runTask(plugin, task);
    }

    public static Object runAtEntityTimer(Plugin plugin, Entity entity, Runnable task, long delayTicks, long periodTicks) {
        if (FOLIA) {
            try {
                Object scheduler = entity.getClass().getMethod("getScheduler").invoke(entity);
                return scheduler.getClass().getMethod("runAtFixedRate", Plugin.class, Consumer.class, Runnable.class, long.class, long.class)
                    .invoke(scheduler, plugin, (Consumer<Object>) scheduledTask -> task.run(), null, delayTicks, periodTicks);
            } catch (Throwable ignored) {
            }
        }
        return Bukkit.getScheduler().runTaskTimer(plugin, task, delayTicks, periodTicks);
    }

    public static void runAtLocation(Plugin plugin, Location location, Runnable task) {
        if (FOLIA && location.getWorld() != null) {
            try {
                Object scheduler = Bukkit.class.getMethod("getRegionScheduler").invoke(null);
                scheduler.getClass().getMethod("execute", Plugin.class, Location.class, Runnable.class)
                    .invoke(scheduler, plugin, location, task);
                return;
            } catch (Throwable ignored) {
            }
        }
        Bukkit.getScheduler().runTask(plugin, task);
    }

    public static void cancelTask(Object taskHandle) {
        if (taskHandle == null) {
            return;
        }
        if (taskHandle instanceof BukkitTask bukkitTask) {
            bukkitTask.cancel();
            return;
        }
        try {
            taskHandle.getClass().getMethod("cancel").invoke(taskHandle);
        } catch (Throwable ignored) {
        }
    }

    public static void cancelTasks(Plugin plugin) {
        if (FOLIA) {
            try {
                Object global = Bukkit.class.getMethod("getGlobalRegionScheduler").invoke(null);
                global.getClass().getMethod("cancelTasks", Plugin.class).invoke(global, plugin);
            } catch (Throwable ignored) {
            }
            try {
                Object async = Bukkit.class.getMethod("getAsyncScheduler").invoke(null);
                async.getClass().getMethod("cancelTasks", Plugin.class).invoke(async, plugin);
            } catch (Throwable ignored) {
            }
            return;
        }
        Bukkit.getScheduler().cancelTasks(plugin);
    }
}
