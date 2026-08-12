package de.raezept;

import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public final class RecipeDefinition {
    private final String id;
    private ItemStack output;
    private boolean shaped = true;
    private Category category = Category.MISC;
    private final ItemStack[] ingredients = new ItemStack[9];
    private final Set<Integer> retained = new HashSet<>();

    public RecipeDefinition(String id, ItemStack output) {
        this.id = id;
        this.output = output == null ? null : output.clone();
    }

    public String id() { return id; }
    public ItemStack output() { return output == null ? null : output.clone(); }
    public void output(ItemStack value) { output = value == null ? null : value.clone(); }
    public boolean shaped() { return shaped; }
    public void shaped(boolean value) { shaped = value; }
    public Category category() { return category; }
    public void category(Category value) { category = value == null ? Category.MISC : value; }
    public ItemStack ingredient(int slot) { return ingredients[slot] == null ? null : ingredients[slot].clone(); }
    public void ingredient(int slot, ItemStack value) { ingredients[slot] = value == null ? null : value.clone(); }
    public boolean retained(int slot) { return retained.contains(slot); }
    public void retained(int slot, boolean value) { if (value) retained.add(slot); else retained.remove(slot); }
    public Set<Integer> retained() { return Set.copyOf(retained); }

    public RecipeDefinition copy() {
        RecipeDefinition copy = new RecipeDefinition(id, output);
        copy.shaped = shaped;
        copy.category = category;
        for (int i = 0; i < ingredients.length; i++) copy.ingredients[i] = ingredients[i] == null ? null : ingredients[i].clone();
        copy.retained.addAll(retained);
        return copy;
    }

    public boolean hasIngredient() { return Arrays.stream(ingredients).anyMatch(i -> i != null && !i.getType().isAir()); }
}
