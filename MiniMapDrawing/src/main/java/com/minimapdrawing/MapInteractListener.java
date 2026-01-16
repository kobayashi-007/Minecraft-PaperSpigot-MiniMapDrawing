package com.minimapdrawing;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.ItemStack;

import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

public class MapInteractListener implements Listener {
    private final MiniMapDrawing plugin;
    private final Map<java.util.UUID, Long> lastSneak = new HashMap<>();

    public MapInteractListener(MiniMapDrawing plugin) { this.plugin = plugin; }

    @EventHandler
    public void onSneak(PlayerToggleSneakEvent e) {
        if (!e.isSneaking()) return; // only count when starting to sneak
        Player p = e.getPlayer();
        long now = System.currentTimeMillis();
        Long last = lastSneak.get(p.getUniqueId());
        lastSneak.put(p.getUniqueId(), now);
        if (last != null && now - last < 500) {
            // double-shift detected
            ItemStack inHand = p.getInventory().getItemInMainHand();
            if (inHand != null && inHand.getType() == Material.FILLED_MAP) {
                if (inHand.hasItemMeta() && inHand.getItemMeta().hasLore()) {
                    // determine if already converted (contains 创建时间 or 名称 starting with 地图画)
                    String name = inHand.getItemMeta().getDisplayName();
                    if (name != null && name.contains("地图画")) {
                        // open copy GUI by parsing id from name
                        String idStr = name.replaceAll(".*#", "").replaceAll("[^0-9]", "");
                        try {
                            long id = Long.parseLong(idStr);
                            MapDAO.MapRecord rec = plugin.getMapDAO().getMap(id);
                            if (rec != null) {
                                plugin.getServer().getScheduler().runTask(plugin, () -> {
                                    MapCopyGUI.open(p, id, p.getName(), Utils.formatTime(rec.createdAt), rec.item);
                                });
                            }
                        } catch (Exception ex) {
                            // fallback: open conversion if not parsed
                            plugin.getServer().getScheduler().runTask(plugin, () -> MapConversionGUI.open(p));
                        }
                    } else {
                        // open conversion GUI
                        plugin.getServer().getScheduler().runTask(plugin, () -> MapConversionGUI.open(p));
                    }
                } else {
                    // no meta: treat as conversion candidate
                    plugin.getServer().getScheduler().runTask(plugin, () -> MapConversionGUI.open(p));
                }
            }
        }
    }
}
