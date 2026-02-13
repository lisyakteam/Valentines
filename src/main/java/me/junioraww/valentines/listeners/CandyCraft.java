package me.junioraww.valentines.listeners;

import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Consumable;
import io.papermc.paper.datacomponent.item.consumable.ConsumeEffect;
import io.papermc.paper.datacomponent.item.consumable.ItemUseAnimation;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.FoodComponent;

import java.util.*;

public class CandyCraft implements Listener {

  private record Ingredient(Material material, String modelId, int amount) {
    public boolean matches(ItemStack item) {
      if (item.getType() != material) return false;
      if (modelId == null) return true;

      ItemMeta meta = item.getItemMeta();

      if (meta == null || !meta.hasItemModel()) return false;

      String currentModel = meta.getItemModel().toString(); // например "cnk:chocolate_bar"
      return currentModel.equals(modelId) || currentModel.equals("minecraft:" + modelId);
    }
  }

  private record Recipe(List<Ingredient> ingredients, String colorName) {}
  private record Candy(int hunger, int saturation) {}

  private final List<Recipe> recipes = new ArrayList<>();
  private final Map<String, Candy> candies = Map.of(
          "pink", new Candy(6, 14),
          "orange", new Candy(5, 16),
          "brown", new Candy(7, 8),
          "purple", new Candy(3, 10)
  );

  public CandyCraft() {
    recipes.add(new Recipe(List.of(
            new Ingredient(Material.SUGAR, null, 4),
            new Ingredient(Material.PAPER, null, 1),
            new Ingredient(Material.HONEYCOMB, null, 1)
    ), "orange"));

    recipes.add(new Recipe(List.of(
            new Ingredient(Material.SUGAR, null, 4),
            new Ingredient(Material.PAPER, null, 1),
            new Ingredient(Material.POISONOUS_POTATO, "cnk:chocolate_bar", 1) // Шоколад
    ), "brown"));

    recipes.add(new Recipe(List.of(
            new Ingredient(Material.SUGAR, null, 4),
            new Ingredient(Material.PAPER, null, 1),
            new Ingredient(Material.CHORUS_FRUIT, null, 1)
    ), "pink"));

    recipes.add(new Recipe(List.of(
            new Ingredient(Material.SUGAR, null, 4),
            new Ingredient(Material.PAPER, null, 1),
            new Ingredient(Material.NETHER_STAR, null, 1)
    ), "purple"));
  }

  @EventHandler
  public void onPistonExtend(BlockPistonExtendEvent event) {
    var dir = event.getDirection();
    Block targetBlock = event.getBlock().getRelative(dir);

    if (targetBlock.getType().isAir() && targetBlock.getRelative(dir).getType().isSolid()) {
      processCrafting(targetBlock);
    }
  }

  private void processCrafting(Block block) {
    List<Item> entities = (List<Item>) block.getLocation().getNearbyEntitiesByType(Item.class, 0.8);
    if (entities.isEmpty()) return;

    for (Recipe recipe : recipes) {
      int possibleCrafts = calculatePossibleCrafts(recipe, entities);

      if (possibleCrafts > 0) {
        executeCraft(block, recipe, possibleCrafts, entities);
        return;
      }
    }
  }

  private int calculatePossibleCrafts(Recipe recipe, List<Item> entities) {
    Map<Item, Integer> virtualInventory = new HashMap<>();
    for (Item e : entities) virtualInventory.put(e, e.getItemStack().getAmount());

    int crafts = 0;
    while (true) {
      for (Ingredient ing : recipe.ingredients()) {
        int needed = ing.amount();

        for (var entry : virtualInventory.entrySet()) {
          if (needed <= 0) break;
          if (ing.matches(entry.getKey().getItemStack())) {
            int take = Math.min(needed, entry.getValue());
            entry.setValue(entry.getValue() - take);
            needed -= take;
          }
        }

        if (needed > 0) return crafts;
      }
      crafts++;
      if (crafts >= 64) break;
    }
    return crafts;
  }

  private void executeCraft(Block block, Recipe recipe, int amount, List<Item> entities) {
    List<Ingredient> sortedIngs = new ArrayList<>(recipe.ingredients());
    sortedIngs.sort((a, b) -> (b.modelId() != null ? 1 : 0) - (a.modelId() != null ? 1 : 0));

    for (Ingredient ing : sortedIngs) {
      consumeItems(entities, ing, ing.amount() * amount);
    }

    ItemStack result = createCandy(recipe.colorName());
    result.setAmount(amount);

    var loc = block.getLocation().add(0.5, 0.5, 0.5);
    block.getWorld().dropItem(loc, result);

    block.getWorld().playSound(loc, Sound.BLOCK_BREWING_STAND_BREW, 1.0f, 1.2f);
    block.getWorld().playSound(loc, Sound.ENTITY_ITEM_PICKUP, 0.5f, 0.5f);
    block.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, loc, 15, 0.3, 0.3, 0.3, 0.1);
  }

  private void consumeItems(List<Item> entities, Ingredient ing, int toRemove) {
    for (Item itemEntity : entities) {
      if (toRemove <= 0 || !itemEntity.isValid()) continue;

      ItemStack stack = itemEntity.getItemStack();
      if (ing.matches(stack)) {
        int current = stack.getAmount();
        if (current <= toRemove) {
          toRemove -= current;
          itemEntity.remove();
        } else {
          stack.setAmount(current - toRemove);
          itemEntity.setItemStack(stack);
          toRemove = 0;
        }
      }
    }
  }

  private ItemStack createCandy(String color) {
    ItemStack candy = new ItemStack(Material.COOKIE);
    ItemMeta meta = candy.getItemMeta();

    if (meta != null) {
      var data = meta.getCustomModelDataComponent();
      data.setStrings(List.of("candy", color));
      meta.setCustomModelDataComponent(data);

      FoodComponent food = meta.getFood();
      Candy candyInfo = candies.getOrDefault(color, new Candy(1, 1));

      food.setNutrition(candyInfo.hunger);
      food.setSaturation(candyInfo.saturation);
      food.setCanAlwaysEat(true);
      meta.setFood(food);

      boolean isEternal = Objects.equals(color, "purple");

      var consumable = Consumable
              .consumable()
              .consumeSeconds(isEternal ? 2f : 0.8f);

      if (Objects.equals(color, "pink"))
        consumable = consumable.addEffect(ConsumeEffect.teleportRandomlyEffect(4));

      else if (Objects.equals(color, "purple")) {
        consumable = consumable.hasConsumeParticles(false)
                .animation(ItemUseAnimation.DRINK)
                .sound(Key.key("minecraft:item.bottle.empty"));
      }

      String name = isEternal ? "Вечный леденец" : "Конфета";

      meta.customName(Component.text(name).decoration(TextDecoration.ITALIC, false));
      if (isEternal) {
        var c1 = MiniMessage.miniMessage()
                .deserialize("<gradient:orange:yellow>Соси хоть круглый год, все равно не станет меньше!");
        meta.lore(List.of(c1));
      }

      candy.setItemMeta(meta);
      candy.setData(DataComponentTypes.CONSUMABLE, consumable);
    }
    return candy;
  }
}