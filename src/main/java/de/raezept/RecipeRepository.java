package de.raezept;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class RecipeRepository {
    private final File file;
    private final Map<String, RecipeDefinition> recipes = new LinkedHashMap<>();

    public RecipeRepository(File dataFolder) { this.file = new File(dataFolder, "recipes.yml"); }

    public void load() {
        recipes.clear();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("recipes");
        if (root == null) return;
        for (String id : root.getKeys(false)) {
            String path = "recipes." + id;
            ItemStack output = yaml.getItemStack(path + ".output");
            if (output == null) continue;
            RecipeDefinition def = new RecipeDefinition(id, output);
            def.shaped(yaml.getBoolean(path + ".shaped", true));
            try { def.category(Category.valueOf(yaml.getString(path + ".category", "MISC"))); }
            catch (IllegalArgumentException ignored) { def.category(Category.MISC); }
            for (int i = 0; i < 9; i++) def.ingredient(i, yaml.getItemStack(path + ".ingredients." + i));
            for (Integer i : yaml.getIntegerList(path + ".retained")) if (i >= 0 && i < 9) def.retained(i, true);
            recipes.put(id, def);
        }
    }

    public void save() throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        for (RecipeDefinition def : recipes.values()) {
            String path = "recipes." + def.id();
            yaml.set(path + ".output", def.output());
            yaml.set(path + ".shaped", def.shaped());
            yaml.set(path + ".category", def.category().name());
            for (int i = 0; i < 9; i++) yaml.set(path + ".ingredients." + i, def.ingredient(i));
            yaml.set(path + ".retained", new ArrayList<>(def.retained()));
        }
        yaml.save(file);
    }

    public Collection<RecipeDefinition> all() { return List.copyOf(recipes.values()); }
    public RecipeDefinition get(String id) { return recipes.get(id); }
    public void put(RecipeDefinition def) { recipes.put(def.id(), def.copy()); }
    public RecipeDefinition remove(String id) { return recipes.remove(id); }
}
