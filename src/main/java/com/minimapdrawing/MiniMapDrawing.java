package com.minimapdrawing;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Level;

public class MiniMapDrawing extends JavaPlugin {

    private static MiniMapDrawing instance;
    private Object economy; // Vault economy (reflective, runtime-only)
    private DBManager dbManager;
    private MapDAO mapDAO;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        saveResource("menu/conversion.yml", false);
        saveResource("menu/copy.yml", false);

        if (!setupEconomy()) {
            getLogger().log(Level.SEVERE, "Vault economy not found! This plugin requires Vault.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        dbManager = new DBManager(this);
        mapDAO = new MapDAO(dbManager);

        getServer().getPluginManager().registerEvents(new MapInteractListener(this), this);
        getServer().getPluginManager().registerEvents(new InventoryClickListener(this), this);

        getLogger().info("MiniMapDrawing enabled");
    }

    @Override
    public void onDisable() {
        if (dbManager != null) dbManager.close();
        getLogger().info("MiniMapDrawing disabled");
    }

    private boolean setupEconomy() {
        try {
            Class<?> economyClass = Class.forName("net.milkbowl.vault.economy.Economy");
            Class<?> rspClass = Class.forName("org.bukkit.plugin.RegisteredServiceProvider");
            java.lang.reflect.Method getRegistration = getServer().getServicesManager().getClass()
                .getMethod("getRegistration", Class.class);
            Object rsp = getRegistration.invoke(getServer().getServicesManager(), economyClass);
            if (rsp == null) return false;
            java.lang.reflect.Method getProvider = rspClass.getMethod("getProvider");
            economy = getProvider.invoke(rsp);
            return economy != null;
        } catch (Exception ex) {
            getLogger().warning("Vault 未找到或加载失败，部分功能可能不可用");
            return false;
        }
    }

    public static MiniMapDrawing getInstance() {
        return instance;
    }

    public Object getEconomy() {
        return economy;
    }

    public MapDAO getMapDAO() { return mapDAO; }
}
