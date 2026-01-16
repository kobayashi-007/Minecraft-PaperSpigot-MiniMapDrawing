package com.minimapdrawing;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public class MapConversionGUI {
    public static final String TITLE = "地图画转换";

    public static Inventory create() {
        Inventory inv = Bukkit.createInventory(null, 27, TITLE);
        // fill with black stained glass panes in specified slots
        ItemStack black = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);
        ItemMeta bm = black.getItemMeta();
        bm.setDisplayName(" ");
        black.setItemMeta(bm);
        int[] blackSlots = {0,1,2,3,4,5,6,7,8,9,11,12,13,14,15,17,18,19,20,21,22,23,24,25,26};
        for (int s : blackSlots) inv.setItem(s, black);

        ItemStack confirm = new ItemStack(Material.GOLD_INGOT);
        ItemMeta cm = confirm.getItemMeta();
        cm.setDisplayName(ChatColor.YELLOW + "确认转换");
        cm.setLore(List.of(
                "再此您可以把 主手 拿着的普通地图",
                "转换为可以 跨区 使用的地图画",
                "并记录创作者信息,防止被其他冒险家复制",
                "转换后将直接 替换 您手中的普通地图",
                "",
                "转换花费: 500 原晶",
                "",
                "按住 Shift键 点击确认"
        ));
        confirm.setItemMeta(cm);
        inv.setItem(10, confirm);

        ItemStack cancel = new ItemStack(Material.TNT);
        ItemMeta xm = cancel.getItemMeta();
        xm.setDisplayName(ChatColor.RED + "取消转换");
        xm.setLore(List.of("","点击 取消 转换"));
        cancel.setItemMeta(xm);
        inv.setItem(16, cancel);

        return inv;
    }

    public static void open(Player p) {
        p.openInventory(create());
    }
}
