package me.junioraww.valentines.listeners;

import me.junioraww.valentines.Main;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class EternalCandyListener implements Listener {
  @EventHandler
  public void onConsume(PlayerItemConsumeEvent event) {
    ItemStack item = event.getItem();

    ItemMeta meta = item.getItemMeta();
    if (meta == null) return;

    var identifiers = meta.getCustomModelDataComponent().getStrings();

    if (identifiers.size() < 2
    || !identifiers.getFirst().equals("candy")
    || !identifiers.get(1).equals("purple")) return;

    var candy = item.clone();
    candy.setAmount(1);

    Bukkit.getScheduler().runTask(Main.getPlugin(), () ->
            event.getPlayer().getInventory().addItem(candy)
    );
  }
}
