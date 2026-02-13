package me.junioraww.valentines.listeners;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public class CandyboxCraft implements Listener {

  private final JavaPlugin plugin;

  public CandyboxCraft(JavaPlugin plugin) {
    this.plugin = plugin;
    registerRecipe();
  }

  private void registerRecipe() {
    NamespacedKey key = new NamespacedKey(plugin, "candybox_craft");
    if (Bukkit.getRecipe(key) != null) Bukkit.removeRecipe(key);

    ShapelessRecipe recipe = new ShapelessRecipe(key, createGiftBoxTemplate());
    recipe.addIngredient(Material.RED_BUNDLE);

    Bukkit.addRecipe(recipe);
  }

  private ItemStack createGiftBoxTemplate() {
    ItemStack box = new ItemStack(Material.RED_BUNDLE);
    ItemMeta meta = box.getItemMeta();

    if (meta != null) {
      var data = meta.getCustomModelDataComponent();
      data.setStrings(List.of("candybox"));
      meta.setCustomModelDataComponent(data);

      meta.setHideTooltip(true);

      meta.customName(Component.text("Подарочная коробка").decoration(TextDecoration.ITALIC, false));
      box.setItemMeta(meta);
    }
    return box;
  }

  @EventHandler
  public void onOpenGift(PlayerInteractEvent event) {
    if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

    ItemStack item = event.getItem();
    if (item == null || item.getType() != Material.RED_BUNDLE) return;

    ItemMeta meta = item.getItemMeta();
    if (meta == null) return;

    var data = meta.getCustomModelDataComponent();
    if (!data.getStrings().contains("candybox")) return;

    event.setCancelled(true);

    Player player = event.getPlayer();
    BundleMeta bundleMeta = (BundleMeta) meta;
    List<ItemStack> contents = bundleMeta.getItems();

    if (contents.isEmpty()) {
      player.sendRichMessage("<red>Коробка пуста!");
      return;
    }

    item.setAmount(item.getAmount() - 1);

    int tnt = 0;

    for (ItemStack content : contents) {
      if (content.getType().equals(Material.TNT)) {
        tnt += 4;
      } else {
        player.getInventory().addItem(content).values().forEach(
                remaining -> player.getWorld().dropItemNaturally(player.getLocation(), remaining)
        );
      }
    }

    if (tnt > 0) {
      Location loc = player.getLocation().clone().add(0, 1, 0);
      player.getWorld().createExplosion(loc, tnt, false, false);
    }

    player.getWorld().playSound(player.getLocation(), Sound.ENTITY_CHICKEN_EGG, 1.0f, 0.5f);
    player.getWorld().playSound(player.getLocation(), Sound.BLOCK_WOOL_BREAK, 1.0f, 1.5f);
  }
}