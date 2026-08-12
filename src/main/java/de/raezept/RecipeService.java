package de.raezept;

import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class RecipeService {
    private static final char[] SYMBOLS = "ABCDEFGHI".toCharArray();
    private final RaezeptPlugin plugin;
    private final RecipeRepository repository;

    public RecipeService(RaezeptPlugin plugin, RecipeRepository repository) {
        this.plugin = plugin;
        this.repository = repository;
    }

    public void registerAll() {
        for (RecipeDefinition def : repository.all()) register(def);
    }

    public boolean register(RecipeDefinition def) {
        NamespacedKey key = key(def.id());
        Bukkit.removeRecipe(key);
        ItemStack output = def.output();
        if (output == null || output.getType().isAir() || !def.hasIngredient()) return false;
        Recipe recipe = def.shaped() ? makeShaped(def, key) : makeShapeless(def, key);
        if (recipe == null || !Bukkit.addRecipe(recipe)) return false;
        for (Player player : Bukkit.getOnlinePlayers()) player.discoverRecipe(key);
        return true;
    }

    private Recipe makeShaped(RecipeDefinition def, NamespacedKey key) {
        int minRow = 3, maxRow = -1, minCol = 3, maxCol = -1;
        for (int i = 0; i < 9; i++) if (def.ingredient(i) != null && !def.ingredient(i).getType().isAir()) {
            minRow = Math.min(minRow, i / 3); maxRow = Math.max(maxRow, i / 3);
            minCol = Math.min(minCol, i % 3); maxCol = Math.max(maxCol, i % 3);
        }
        if (maxRow < 0) return null;
        ShapedRecipe recipe = new ShapedRecipe(key, def.output());
        String[] shape = new String[maxRow - minRow + 1];
        for (int row = minRow; row <= maxRow; row++) {
            StringBuilder line = new StringBuilder();
            for (int col = minCol; col <= maxCol; col++) {
                int index = row * 3 + col;
                line.append(def.ingredient(index) == null ? ' ' : SYMBOLS[index]);
            }
            shape[row - minRow] = line.toString();
        }
        recipe.shape(shape);
        for (int i = 0; i < 9; i++) {
            ItemStack ingredient = normalized(def.ingredient(i));
            if (ingredient != null) recipe.setIngredient(SYMBOLS[i], new RecipeChoice.ExactChoice(ingredient));
        }
        return recipe;
    }

    private Recipe makeShapeless(RecipeDefinition def, NamespacedKey key) {
        ShapelessRecipe recipe = new ShapelessRecipe(key, def.output());
        for (int i = 0; i < 9; i++) {
            ItemStack ingredient = normalized(def.ingredient(i));
            if (ingredient != null) recipe.addIngredient(new RecipeChoice.ExactChoice(ingredient));
        }
        return recipe;
    }

    private ItemStack normalized(ItemStack item) {
        if (item == null || item.getType().isAir()) return null;
        ItemStack copy = item.clone();
        copy.setAmount(1);
        return copy;
    }

    public void unregister(String id) { Bukkit.removeRecipe(key(id)); }
    public NamespacedKey key(String id) { return new NamespacedKey(plugin, id.toLowerCase()); }

    public List<RecipeEntry> recipesFor(ItemStack output) {
        List<RecipeEntry> result = new ArrayList<>();
        Iterator<Recipe> iterator = Bukkit.recipeIterator();
        while (iterator.hasNext()) {
            Recipe recipe = iterator.next();
            if (recipe.getResult().getType() != output.getType()) continue;
            String customId = null;
            if (recipe instanceof Keyed keyed && keyed.getKey().getNamespace().equals(plugin.getName().toLowerCase())) {
                customId = keyed.getKey().getKey();
            }
            result.add(new RecipeEntry(recipe, customId));
        }
        return result;
    }

    public void discover(Player player) {
        List<NamespacedKey> keys = repository.all().stream().map(d -> key(d.id())).toList();
        if (!keys.isEmpty()) player.discoverRecipes(keys);
    }

    public record RecipeEntry(Recipe recipe, String customId) {}
}
