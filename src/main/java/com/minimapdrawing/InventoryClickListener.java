package com.minimapdrawing;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Locale;

public class InventoryClickListener implements Listener {
    private final MiniMapDrawing plugin;

    public InventoryClickListener(MiniMapDrawing plugin) { this.plugin = plugin; }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent e) {
        if (e.getView() == null) return;
        String title = e.getView().getTitle();
        if (!MapConversionGUI.TITLE.equals(title)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player)) return;
        Player p = (Player) e.getWhoClicked();

        ItemStack clicked = e.getCurrentItem();
        if (clicked == null) return;
        Material m = clicked.getType();

        // confirm conversion
        if (m == Material.GOLD_INGOT) {
            if (!e.isShiftClick()) {
                p.sendMessage(ChatColor.RED + "请按住 Shift 点击以确认转换");
                p.closeInventory();
                return;
            }
            ItemStack hand = p.getInventory().getItemInMainHand();
            if (hand == null || hand.getType() != Material.FILLED_MAP) {
                p.sendMessage(ChatColor.RED + "请主手拿着要转换的普通地图");
                p.closeInventory();
                return;
            }
            double cost = plugin.getConfig().getDouble("economy.conversion-cost", 500);
            if (!checkBalance(p, cost)) {
                p.sendMessage(ChatColor.RED + "您的原晶不足");
                p.closeInventory();
                return;
            }
            if (!withdrawEconomy(p, cost)) {
                p.sendMessage(ChatColor.RED + "扣款失败");
                p.closeInventory();
                return;
            }
            // store map
            try {
                long id = plugin.getMapDAO().saveMap(p.getUniqueId().toString(), hand);
                // build new map item
                ItemStack newMap = new ItemStack(Material.FILLED_MAP);
                ItemMeta im = newMap.getItemMeta();
                im.setDisplayName(ChatColor.GOLD + "地图画 " + Utils.formatId(id));
                im.setLore(java.util.List.of(
                        "创作者: " + p.getName(),
                        "创建时间: " + Utils.formatTime(LocalDateTime.now()),
                        "提示:",
                        "拿在手中 双击Shift 复制该地图画",
                        "(只能复制自己的地图画)"
                ));
                newMap.setItemMeta(im);
                p.getInventory().setItemInMainHand(newMap);
                p.sendMessage(ChatColor.GREEN + "转换成功: " + Utils.formatId(id));
            } catch (SQLException | IOException ex) {
                p.sendMessage(ChatColor.RED + "保存地图失败: " + ex.getMessage());
            }
            p.closeInventory();
            return;
        }

        // cancel conversion
        if (m == Material.TNT) {
            p.closeInventory();
            return;
        }
    }

    @EventHandler
    public void onInventoryClickCopy(InventoryClickEvent e) {
        if (e.getView() == null) return;
        String title = e.getView().getTitle();
        if (!MapCopyGUI.TITLE.equals(title)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player)) return;
        Player p = (Player) e.getWhoClicked();
        ItemStack clicked = e.getCurrentItem();
        if (clicked == null) return;
        Material m = clicked.getType();

        // confirm copy
        if (m == Material.GOLD_INGOT) {
            if (!e.isShiftClick()) { p.sendMessage(ChatColor.RED+"请按住 Shift 点击以确认"); p.closeInventory(); return; }
            // determine map id from slot 13 item display name
            ItemStack mapShow = e.getInventory().getItem(13);
            if (mapShow == null || mapShow.getType() != Material.FILLED_MAP || !mapShow.hasItemMeta()) { p.closeInventory(); return; }
            String name = mapShow.getItemMeta().getDisplayName();
            String idStr = name.replaceAll(".*#", "").replaceAll("[^0-9]", "");
            try {
                long id = Long.parseLong(idStr);
                MapDAO.MapRecord rec = plugin.getMapDAO().getMap(id);
                if (rec == null) { p.sendMessage(ChatColor.RED+"地图记录不存在"); p.closeInventory(); return; }
                // only owner can copy
                if (!rec.ownerUuid.equalsIgnoreCase(p.getUniqueId().toString())) { p.sendMessage(ChatColor.RED+"只能复制自己的地图画"); p.closeInventory(); return; }
                int amount = MapCopyGUI.amountMap.getOrDefault(p.getUniqueId(), 1);
                amount = Math.max(1, Math.min(64, amount));
                double cost = plugin.getConfig().getDouble("economy.copy-cost",50) * amount;
                if (!checkBalance(p, cost)) { p.sendMessage(ChatColor.RED+"原晶不足"); p.closeInventory(); return; }
                if (!withdrawEconomy(p, cost)) { p.sendMessage(ChatColor.RED+"扣款失败"); p.closeInventory(); return; }
                // give copies
                ItemStack giveItem = rec.item.clone();
                giveItem.setAmount(1);
                for (int i = 0; i < amount; i++) {
                    java.util.HashMap<Integer, ItemStack> leftover = p.getInventory().addItem(giveItem);
                    if (!leftover.isEmpty()) {
                        // drop if no space
                        p.getWorld().dropItemNaturally(p.getLocation(), giveItem);
                    }
                }
                p.sendMessage(ChatColor.GREEN+"复制成功: " + amount + " 个");
            } catch (Exception ex) {
                p.sendMessage(ChatColor.RED+"复制失败: " + ex.getMessage());
            }
            p.closeInventory();
            return;
        }

        // decrease
        if (m == Material.RED_STAINED_GLASS_PANE) {
            int cur = MapCopyGUI.amountMap.getOrDefault(p.getUniqueId(),1);
            if (e.isShiftClick()) cur -= 10; else cur -= 1;
            cur = Math.max(1, Math.min(64, cur));
            MapCopyGUI.amountMap.put(p.getUniqueId(), cur);
            // reopen GUI with updated amount
            ItemStack mapShow = e.getInventory().getItem(13);
            if (mapShow == null || !mapShow.hasItemMeta()) { p.closeInventory(); return; }
            String name = mapShow.getItemMeta().getDisplayName();
            String idStr = name.replaceAll(".*#", "").replaceAll("[^0-9]", "");
            try {
                long id = Long.parseLong(idStr);
                java.util.List<String> lore = mapShow.getItemMeta().getLore();
                String creator = lore.size() > 0 ? lore.get(0).replaceFirst("创作者: ", "") : p.getName();
                String createdAt = lore.size() > 1 ? lore.get(1).replaceFirst("创建时间: ", "") : "0000-00-00 00:00:00";
                p.openInventory(MapCopyGUI.create(id, creator, createdAt, mapShow.clone(), cur));
            } catch (NumberFormatException ex) {
                p.closeInventory();
            }
            return;
        }

        // increase
        if (m == Material.GREEN_STAINED_GLASS_PANE) {
            int cur = MapCopyGUI.amountMap.getOrDefault(p.getUniqueId(),1);
            if (e.isShiftClick()) cur += 10; else cur += 10;
            cur = Math.max(1, Math.min(64, cur));
            MapCopyGUI.amountMap.put(p.getUniqueId(), cur);
            ItemStack mapShow = e.getInventory().getItem(13);
            if (mapShow == null || !mapShow.hasItemMeta()) { p.closeInventory(); return; }
            String name = mapShow.getItemMeta().getDisplayName();
            String idStr = name.replaceAll(".*#", "").replaceAll("[^0-9]", "");
            try {
                long id = Long.parseLong(idStr);
                java.util.List<String> lore = mapShow.getItemMeta().getLore();
                String creator = lore.size() > 0 ? lore.get(0).replaceFirst("创作者: ", "") : p.getName();
                String createdAt = lore.size() > 1 ? lore.get(1).replaceFirst("创建时间: ", "") : "0000-00-00 00:00:00";
                p.openInventory(MapCopyGUI.create(id, creator, createdAt, mapShow.clone(), cur));
            } catch (NumberFormatException ex) {
                p.closeInventory();
            }
            return;
        }

        // cancel
        if (m == Material.TNT) { p.closeInventory(); return; }
    }

    private boolean checkBalance(org.bukkit.entity.Player p, double cost) {
        try {
            Object eco = plugin.getEconomy();
            if (eco == null) return false;
            java.lang.reflect.Method getBalance = eco.getClass().getMethod("getBalance", org.bukkit.entity.Player.class);
            double balance = ((Number) getBalance.invoke(eco, p)).doubleValue();
            return balance >= cost;
        } catch (Exception ex) {
            return false;
        }
    }

    private boolean withdrawEconomy(org.bukkit.entity.Player p, double cost) {
        try {
            Object eco = plugin.getEconomy();
            if (eco == null) return false;
            java.lang.reflect.Method withdraw = eco.getClass().getMethod("withdrawPlayer", org.bukkit.entity.Player.class, double.class);
            Object result = withdraw.invoke(eco, p, cost);
            java.lang.reflect.Method success = result.getClass().getMethod("transactionSuccess");
            return (Boolean) success.invoke(result);
        } catch (Exception ex) {
            return false;
        }
    }
}
