package de.raezept;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public final class RaezeptPlugin extends JavaPlugin implements Listener {
    private RecipeRepository repository;
    private RecipeService recipeService;
    private GuiManager gui;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        repository = new RecipeRepository(getDataFolder());
        repository.load();
        recipeService = new RecipeService(this, repository);
        recipeService.registerAll();
        gui = new GuiManager(this, repository, recipeService);
        Bukkit.getPluginManager().registerEvents(gui, this);
        Bukkit.getPluginManager().registerEvents(this, this);
        if (getCommand("raezept") != null) getCommand("raezept").setExecutor((sender, command, label, args) -> {
            if (!(sender instanceof Player player)) { sender.sendMessage("This command can only be used by players."); return true; }
            if (!player.hasPermission("raezept.use")) { player.sendMessage("§cKeine Berechtigung / no permission."); return true; }
            gui.openBrowser(player); return true;
        });
        getLogger().info("Loaded " + repository.all().size() + " custom recipes.");
    }

    @Override
    public void onDisable() {
        if (repository != null) try { repository.save(); } catch (IOException ex) { getLogger().severe("Could not save recipes.yml: " + ex.getMessage()); }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (getConfig().getBoolean("discover-recipes-on-join", true)) Bukkit.getScheduler().runTaskLater(this, () -> recipeService.discover(event.getPlayer()), 20L);
    }

    @EventHandler
    public void onCraft(CraftItemEvent event) {
        Recipe recipe = event.getRecipe();
        if (!(recipe instanceof org.bukkit.Keyed keyed) || !keyed.getKey().getNamespace().equals(getName().toLowerCase())) return;
        RecipeDefinition def = repository.get(keyed.getKey().getKey());
        if (def == null || def.retained().isEmpty()) return;
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.isShiftClick()) {
            event.setCancelled(true);
            player.sendMessage("§eRaezept §7» §f" + gui.lang(player).text("Bei Zutaten, die erhalten bleiben, bitte einzeln craften.", "Recipes with retained ingredients must be crafted one at a time."));
            return;
        }
        Map<Integer, ItemStack> returns = new HashMap<>();
        for (int index : def.retained()) {
            ItemStack ingredient = def.ingredient(index);
            if (ingredient == null || hasVanillaRemainder(ingredient.getType())) continue;
            ingredient.setAmount(1);
            returns.put(index, ingredient);
        }
        if (returns.isEmpty()) return;
        Bukkit.getScheduler().runTask(this, () -> {
            for (ItemStack item : returns.values()) {
                Map<Integer, ItemStack> overflow = player.getInventory().addItem(item);
                for (ItemStack excess : overflow.values()) player.getWorld().dropItemNaturally(player.getLocation(), excess);
            }
        });
    }

    private boolean hasVanillaRemainder(Material material) {
        String name = material.name();
        return name.endsWith("_BUCKET") || material == Material.HONEY_BOTTLE || material == Material.POTION
                || material == Material.SPLASH_POTION || material == Material.LINGERING_POTION;
    }
}
