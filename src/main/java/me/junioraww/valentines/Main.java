package me.junioraww.valentines;

import me.junioraww.valentines.listeners.CandyCraft;
import me.junioraww.valentines.listeners.CandyboxCraft;
import me.junioraww.valentines.listeners.EternalCandyListener;
import me.junioraww.valentines.listeners.PlayerInteractions;
import org.bukkit.plugin.java.JavaPlugin;

public final class Main extends JavaPlugin {
  private static Main plugin;

  public static Main getPlugin() {
    return plugin;
  }

  @Override
  public void onEnable() {
    plugin = this;

    var candybox = new CandyboxCraft(this);;

    getServer().getPluginManager().registerEvents(new PlayerInteractions(), this);
    getServer().getPluginManager().registerEvents(new CandyCraft(), this);
    getServer().getPluginManager().registerEvents(new EternalCandyListener(), this);
    getServer().getPluginManager().registerEvents(candybox, this);
  }

  @Override
  public void onDisable() {
    plugin = null;


  }
}
