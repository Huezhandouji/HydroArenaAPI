package com.hydroarena;

import com.hydroarena.core.ArenaManager;
import com.hydroarena.api.ArenaService;
import org.bukkit.Bukkit;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

public final class HydroArenaPlugin extends JavaPlugin {

    private ArenaManager arenaManager;

    @Override
    public void onEnable() {
        arenaManager = new ArenaManager(this, Bukkit.getWorldContainer().toPath());
        getServer().getServicesManager()
                .register(ArenaService.class, arenaManager, this, ServicePriority.Normal);

        arenaManager.cleanupOrphansOnBoot();
    }

    @Override
    public void onDisable() {
        getServer().getServicesManager().unregisterAll(this);
    }
}
