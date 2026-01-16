package com.minimapdrawing;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MapCopyGUI {
    public static final String TITLE = "地图画转换";
    // track amount per player when opening
    public static final Map<java.util.UUID, Integer> amountMap = new HashMap<>();

    public static Inventory create(long mapId, String creator, String createdAt, ItemStack mapItem, int amount) {
        amount = Math.max(1, Math.min(64, amount));
        Inventory inv = Bukkit.createInventory(null, 27, TITLE);
        ItemStack black = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);
        ItemMeta bm = black.getItemMeta(); bm.setDisplayName(" "); black.setItemMeta(bm);
        int[] blackSlots = {0,1,2,3,4,5,6,7,8,9,11,15,17,18,19,20,21,22,23,24,25,26};
        for (int s : blackSlots) inv.setItem(s, black);

        ItemStack confirm = new ItemStack(Material.GOLD_INGOT);
        ItemMeta cm = confirm.getItemMeta();
        cm.setDisplayName(ChatColor.YELLOW + "确认复制");
        double unitCost = 50.0;
        try {
            unitCost = MiniMapDrawing.getInstance().getConfig().getDouble("economy.copy-cost", 50.0);
        } catch (Exception ignored) {}
        double totalCost = unitCost * amount;
        cm.setLore(List.of(
            "在此您可以对 主手 拿着的地图画",
            "进行 复制 操作",
            "在选择需要复制的 数量 后确认即可",
            "请确保背包有 足够空间 容纳地图画",
            "否则 多余 的地图画将会 掉落 在地面",
            "",
                "复制数量：" + amount + " 个",
                "复制花费：" + ((long) totalCost) + " 原晶",
            "",
            "按住 Shift键 点击确认"
        ));
        confirm.setItemMeta(cm);
        inv.setItem(10, confirm);

        ItemStack dec = new ItemStack(Material.RED_STAINED_GLASS_PANE);
        ItemMeta dm = dec.getItemMeta(); dm.setDisplayName(ChatColor.RED+"减少复制数量"); dm.setLore(List.of("","点击: -1","","按住 Shift键 点击: -10")); dec.setItemMeta(dm);
        inv.setItem(12, dec);

        // map item display (slot 13)
        ItemStack show = new ItemStack(Material.FILLED_MAP);
        ItemMeta sm = mapItem.getItemMeta();
        sm.setDisplayName(ChatColor.GREEN + "地图画 " + Utils.formatId(mapId));
        sm.setLore(List.of("创作者: " + creator, "创建时间: " + createdAt, "提示:", "拿在手中 双击Shift 复制该地图画", "(只能复制自己的地图画)"));
        show.setItemMeta(sm);
        inv.setItem(13, show);

        ItemStack inc = new ItemStack(Material.GREEN_STAINED_GLASS_PANE);
        ItemMeta im = inc.getItemMeta(); im.setDisplayName(ChatColor.GREEN+"增加复制数量"); im.setLore(List.of("","点击: +10","","按住 Shift键 点击: +10")); inc.setItemMeta(im);
        inv.setItem(14, inc);

        ItemStack cancel = new ItemStack(Material.TNT);
        ItemMeta xm = cancel.getItemMeta(); xm.setDisplayName(ChatColor.RED+"取消转换"); xm.setLore(List.of("","点击 取消 转换")); cancel.setItemMeta(xm);
        inv.setItem(16, cancel);

        return inv;
    }

    public static void open(Player p, long mapId, String creator, String createdAt, ItemStack mapItem) {
        int amount = amountMap.getOrDefault(p.getUniqueId(), 1);
        amount = Math.max(1, Math.min(64, amount));
        amountMap.put(p.getUniqueId(), amount);
        p.openInventory(create(mapId, creator, createdAt, mapItem, amount));
    }
}
