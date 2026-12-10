/*
 * EpicPluginLib - Library with basic utilities for Minecraft plugins.
 * Copyright (C) 2024-2026 Christiano Rangel
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.epicnicity322.epicpluginlib.bukkit;

import com.epicnicity322.epicpluginlib.bukkit.logger.Logger;
import com.epicnicity322.epicpluginlib.bukkit.scheduler.BukkitTaskFactory;
import com.epicnicity322.epicpluginlib.bukkit.scheduler.FoliaTaskFactory;
import com.epicnicity322.epicpluginlib.common.BukkitVersion;
import com.epicnicity322.epicpluginlib.core.EpicPluginLib;
import com.epicnicity322.epicpluginlib.core.config.ConfigurationHolder;
import com.epicnicity322.epicpluginlib.core.config.ConfigurationManager;
import com.epicnicity322.epicpluginlib.core.logger.ConsoleLogger;
import com.epicnicity322.epicpluginlib.core.scheduler.TaskFactory;
import com.epicnicity322.epicpluginlib.core.updater.GitHubUpdateChecker;
import com.epicnicity322.yamlhandler.loaders.YamlConfigurationLoader;
import org.bstats.bukkit.Metrics;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.InputStreamReader;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class EpicPluginLibBukkit extends JavaPlugin
{
    private static final @NotNull Logger logger = new Logger("[EpicPluginLib] ");
    private static final @NotNull ArrayList<Runnable> onDisable = new ArrayList<>(2);
    private static @Nullable EpicPluginLibBukkit instance;

    public EpicPluginLibBukkit()
    {
        instance = this;
        logger.setLogger(getLogger());
    }

    @ApiStatus.Internal
    public static @Nullable EpicPluginLibBukkit getInstance()
    {
        return instance;
    }

    /**
     * @return EpicPluginLib's logger.
     */
    public static @NotNull Logger logger()
    {
        return logger;
    }

    @ApiStatus.Internal
    public static void runOnDisable(@NotNull Runnable runnable)
    {
        onDisable.add(runnable);
    }

    @Override
    public void onEnable()
    {
        try {
            if (YamlConfiguration.loadConfiguration(new InputStreamReader(Objects.requireNonNull(getResource("plugin.yml")))).getString("api-version", "1.13").equals("1.19")) {
                // Spigot (and forks) did not support minor versions in 'api-version' until 1.20.5.
                // EpicPluginLib-Bukkit supports only 1.19.2+, so we must check manually for 1.19 and 1.19.1.
                String[] version = BukkitVersion.getVersion().split("\\.");
                if (version[0].equals("1")) {
                    if (Integer.parseInt(version[1]) < 19 || (version[1].equals("19") && (version.length == 2 || version[2].equals("1")))) {
                        logger.log("The current server version is not supported by EpicPluginLib-Bukkit.", ConsoleLogger.Level.ERROR);
                        logger.log("Use EpicPluginLib-Bukkit-Legacy instead!", ConsoleLogger.Level.ERROR);
                        logger.log("Download it at: https://github.com/chrisrnj/EpicPluginLib/releases/latest", ConsoleLogger.Level.ERROR);
                        getServer().getPluginManager().disablePlugin(this);
                        return;
                    }
                }
            }
        } catch (Exception ignored) {
        }

        int dependingPlugins = 0;

        for (Plugin plugin : getServer().getPluginManager().getPlugins()) {
            PluginDescriptionFile desc = plugin.getDescription();
            List<String> depend = desc.getDepend();
            List<String> softDepend = desc.getSoftDepend();

            //noinspection ConstantValue - On older versions of bukkit PluginDescriptionFile#getDepend and PluginDescriptionFile#getSoftDepend could be null if empty.
            if (depend == null ? softDepend != null && softDepend.contains("EpicPluginLib") : depend.contains("EpicPluginLib")) {
                logger.log("Dependency found: " + plugin.getName() + ".");
                ++dependingPlugins;
            }
        }

        ConfigurationHolder mainConfig = new ConfigurationHolder(getDataFolder().toPath().resolve("config.yml"), "Check for updates: true");
        ConfigurationManager configLoader = new ConfigurationManager();

        configLoader.registerConfiguration(mainConfig);

        if (!configLoader.loadConfigurations().isEmpty()) {
            logger.log("Something went wrong while loading main config, using default values.", ConsoleLogger.Level.WARN);
        }

        if (dependingPlugins == 0) {
            logger.log("Lib enabled but no dependencies found.", ConsoleLogger.Level.WARN);
        } else {
            logger.log("Lib enabled successfully.");
        }

        // Checking for updates:
        if (mainConfig.config().getBoolean("Check for updates").orElse(true)) {
            TaskFactory.Async taskFactory = EpicPluginLib.Platform.hasThreadedRegions() ? new FoliaTaskFactory(this).async() : new BukkitTaskFactory(this).async();
            GitHubUpdateChecker updateChecker = new GitHubUpdateChecker("chrisrnj/EpicPluginLib", EpicPluginLib.VERSION, taskFactory);

            updateChecker.check((available, version) -> {
                if (!available) return;

                // Update available alerting task.
                taskFactory.repeating(0, 36000, task -> logger.log("EpicPluginLib v" + version + " is available. Please update."));
            });
        }

        new Metrics(this, 8337);
        boolean bStats = false;

        try {
            bStats = new YamlConfigurationLoader().load(Paths.get("plugins/bStats/config.yml")).getBoolean("enabled").orElse(false);
        } catch (Exception ignored) {
        }

        if (bStats) logger.log("EpicPluginLib is using bStats as metrics collector.");
    }

    @Override
    public void onDisable()
    {
        instance = null;

        for (Runnable r : onDisable) {
            try {
                r.run();
            } catch (Throwable t) {
                logger.log("Something went wrong while disabling EpicPluginLib:", ConsoleLogger.Level.ERROR);
                t.printStackTrace();
            }
        }
    }
}