package de.raezept;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class GuiManager implements Listener {
    private static final int[] GRID = {10, 11, 12, 19, 20, 21, 28, 29, 30};
    private static final Set<Integer> GRID_SET = Set.of(10, 11, 12, 19, 20, 21, 28, 29, 30);
    private final RaezeptPlugin plugin;
    private final RecipeRepository repository;
    private final RecipeService service;
    private final Map<UUID, Lang> languages = new HashMap<>();
    private final Map<UUID, BrowserState> searches = new ConcurrentHashMap<>();

    public GuiManager(RaezeptPlugin plugin, RecipeRepository repository, RecipeService service) {
        this.plugin = plugin;
        this.repository = repository;
        this.service = service;
    }

    public Lang lang(Player player) {
        return languages.computeIfAbsent(player.getUniqueId(), id -> {
            String configured = plugin.getConfig().getString("players." + id + ".language", plugin.getConfig().getString("default-language", "de"));
            return "en".equalsIgnoreCase(configured) ? Lang.EN : Lang.DE;
        });
    }

    public void openBrowser(Player player) { openBrowser(player, 0, "", Category.ALL); }

    private void openBrowser(Player player, BrowserState state) {
        openBrowser(player, state.page(), state.query(), state.category());
    }

    private void openBrowser(Player player, int page, String query, Category category) {
        Lang lang = lang(player);
        List<ItemStack> choices = browserItems(query, category);
        int pages = Math.max(1, (choices.size() + 44) / 45);
        page = Math.max(0, Math.min(page, pages - 1));
        BrowserHolder holder = new BrowserHolder(page, query, category);
        Inventory inv = Bukkit.createInventory(holder, 54, "§8Raezept §7• §f" + category.label(lang));
        holder.inventory = inv;
        int start = page * 45;
        for (int slot = 0; slot < 45 && start + slot < choices.size(); slot++) {
            ItemStack choice = choices.get(start + slot).clone();
            holder.items.put(slot, choice.clone());
            inv.setItem(slot, described(choice, List.of("§7" + lang.text("Rezepte anzeigen", "Show recipes"))));
        }
        inv.setItem(45, icon(Material.ARROW, "§e← " + lang.text("Vorherige Seite", "Previous page"), "§7" + (page + 1) + "/" + pages));
        inv.setItem(46, icon(Material.COMPASS, "§b" + lang.text("Suchen", "Search"), "§7" + (query.isBlank() ? "—" : query)));
        inv.setItem(47, icon(Material.KNOWLEDGE_BOOK, "§d" + lang.text("Sprache: Deutsch", "Language: English"), "§7DE / EN"));
        inv.setItem(48, icon(Material.HOPPER, "§a" + lang.text("Kategorie", "Category"), "§7" + category.label(lang)));
        inv.setItem(49, icon(Material.BARRIER, "§c" + lang.text("Schließen", "Close")));
        inv.setItem(50, icon(Material.PAPER, "§f" + lang.text("Filter zurücksetzen", "Reset filters")));
        inv.setItem(52, icon(Material.ARROW, "§e" + lang.text("Nächste Seite", "Next page") + " →", "§7" + (page + 1) + "/" + pages));
        inv.setItem(53, icon(Material.LIME_DYE, "§a+ " + lang.text("Neues Rezept", "New recipe"), "§7" + lang.text("Inventar-Items im Editor anklicken", "Click inventory items in the editor")));
        player.openInventory(inv);
    }

    private List<ItemStack> browserItems(String query, Category filter) {
        Map<String, ItemStack> unique = new LinkedHashMap<>();
        for (Material material : Material.values()) {
            if (material.isAir() || !material.isItem()) continue;
            ItemStack item = new ItemStack(material);
            unique.put(material.getKey().toString(), item);
        }
        for (RecipeDefinition def : repository.all()) {
            ItemStack output = def.output();
            if (output != null) unique.put(fingerprint(output), output);
        }
        String q = query.toLowerCase(Locale.ROOT).replace(' ', '_');
        return unique.values().stream()
                .filter(item -> q.isBlank() || item.getType().name().toLowerCase(Locale.ROOT).contains(q) || plainName(item).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))
                .filter(item -> filter == Category.ALL || categoryFor(item) == filter)
                .sorted(Comparator.comparing(GuiManager::plainName))
                .toList();
    }

    private Category categoryFor(ItemStack item) {
        for (RecipeDefinition def : repository.all()) if (def.output() != null && def.output().isSimilar(item)) return def.category();
        return Category.guess(item.getType());
    }

    private void openRecipeList(Player player, ItemStack output, int page, BrowserState browser) {
        Lang lang = lang(player);
        List<RecipeService.RecipeEntry> entries = service.recipesFor(output);
        int pages = Math.max(1, (entries.size() + 44) / 45);
        page = Math.max(0, Math.min(page, pages - 1));
        RecipeListHolder holder = new RecipeListHolder(new RecipeLocation(output.clone(), page, browser), entries);
        Inventory inv = Bukkit.createInventory(holder, 54, "§8" + plainName(output) + " §7(" + entries.size() + ")");
        holder.inventory = inv;
        int start = page * 45;
        for (int slot = 0; slot < 45 && start + slot < entries.size(); slot++) {
            RecipeService.RecipeEntry entry = entries.get(start + slot);
            String type = entry.recipe() instanceof ShapedRecipe ? lang.text("Geformt", "Shaped") : entry.recipe() instanceof ShapelessRecipe ? lang.text("Formlos", "Shapeless") : entry.recipe().getClass().getSimpleName();
            List<String> lore = new ArrayList<>();
            lore.add("§7" + type);
            lore.add(entry.customId() == null ? "§8Vanilla / anderes Plugin" : "§aRaezept: " + entry.customId());
            inv.setItem(slot, described(entry.recipe().getResult().clone(), lore));
        }
        inv.setItem(45, icon(Material.ARROW, "§e← " + lang.text("Seite", "Page"), "§7" + (page + 1) + "/" + pages));
        inv.setItem(49, icon(Material.OAK_DOOR, "§c" + lang.text("Zur Item-Liste", "Back to items")));
        inv.setItem(52, icon(Material.ARROW, "§e" + lang.text("Nächste Seite", "Next page") + " →", "§7" + (page + 1) + "/" + pages));
        inv.setItem(53, icon(Material.LIME_DYE, "§a+ " + lang.text("Weiteres Rezept", "Additional recipe")));
        player.openInventory(inv);
    }

    private void openView(Player player, RecipeService.RecipeEntry entry, RecipeLocation location) {
        Lang lang = lang(player);
        ViewHolder holder = new ViewHolder(entry, location);
        Inventory inv = Bukkit.createInventory(holder, 54, "§8" + lang.text("Rezept", "Recipe") + " §7• §f" + plainName(entry.recipe().getResult()));
        holder.inventory = inv;
        fill(inv, Material.GRAY_STAINED_GLASS_PANE);
        ItemStack[] ingredients = extractIngredients(entry.recipe());
        for (int i = 0; i < 9; i++) if (ingredients[i] != null) inv.setItem(GRID[i], ingredients[i]); else inv.setItem(GRID[i], null);
        inv.setItem(24, described(entry.recipe().getResult().clone(), List.of("§e" + lang.text("Ausgabe", "Output"), "§7× " + entry.recipe().getResult().getAmount())));
        inv.setItem(45, icon(Material.ARROW, "§e← " + lang.text("Zurück", "Back")));
        if (entry.customId() != null) {
            inv.setItem(49, icon(Material.WRITABLE_BOOK, "§b" + lang.text("Bearbeiten", "Edit")));
            inv.setItem(53, icon(Material.TNT, "§c" + lang.text("Löschen", "Delete"), "§7" + lang.text("Shift-Klick zum Bestätigen", "Shift-click to confirm")));
        }
        player.openInventory(inv);
    }

    private ItemStack[] extractIngredients(Recipe recipe) {
        ItemStack[] result = new ItemStack[9];
        if (recipe instanceof ShapedRecipe shaped) {
            String[] shape = shaped.getShape();
            Map<Character, RecipeChoice> map = shaped.getChoiceMap();
            for (int row = 0; row < shape.length && row < 3; row++) for (int col = 0; col < shape[row].length() && col < 3; col++) result[row * 3 + col] = choiceIcon(map.get(shape[row].charAt(col)));
        } else if (recipe instanceof ShapelessRecipe shapeless) {
            List<RecipeChoice> choices = shapeless.getChoiceList();
            for (int i = 0; i < choices.size() && i < 9; i++) result[i] = choiceIcon(choices.get(i));
        }
        return result;
    }

    private ItemStack choiceIcon(RecipeChoice choice) {
        if (choice instanceof RecipeChoice.ExactChoice exact && !exact.getChoices().isEmpty()) return exact.getChoices().getFirst().clone();
        if (choice instanceof RecipeChoice.MaterialChoice materials && !materials.getChoices().isEmpty()) {
            ItemStack item = new ItemStack(materials.getChoices().getFirst());
            return described(item, List.of("§7+ " + (materials.getChoices().size() - 1) + " Alternativen"));
        }
        return null;
    }

    private void openEditor(Player player, RecipeDefinition definition, BrowserState browser, RecipeLocation back) {
        Lang lang = lang(player);
        EditorHolder holder = new EditorHolder(definition.copy(), browser, back);
        Inventory inv = Bukkit.createInventory(holder, 54, "§8Raezept §7• §b" + lang.text("Editor", "Editor"));
        holder.inventory = inv;
        renderEditor(player, holder);
        player.openInventory(inv);
    }

    private void renderEditor(Player player, EditorHolder holder) {
        Inventory inv = holder.inventory;
        Lang lang = lang(player);
        fill(inv, Material.GRAY_STAINED_GLASS_PANE);
        for (int i = 0; i < 9; i++) {
            ItemStack ingredient = holder.definition.ingredient(i);
            if (ingredient == null) inv.setItem(GRID[i], null);
            else {
                List<String> lore = new ArrayList<>();
                lore.add("§7" + lang.text("Rechtsklick: entfernen", "Right-click: remove"));
                lore.add("§7" + lang.text("Shift-Linksklick: behalten", "Shift-left-click: retain"));
                if (holder.definition.retained(i)) lore.add("§a✓ " + lang.text("Bleibt nach Crafting erhalten", "Retained after crafting"));
                inv.setItem(GRID[i], described(ingredient, lore));
            }
        }
        ItemStack output = holder.definition.output();
        inv.setItem(24, output == null ? icon(Material.BARRIER, "§c" + lang.text("Ausgabe fehlt", "Output missing"), "§7" + lang.text("Shift-Klick auf ein Inventar-Item", "Shift-click an inventory item"))
                : described(output, List.of("§e" + lang.text("Ausgabe", "Output") + ": ×" + output.getAmount(), "§7" + lang.text("Links/Rechts: Menge ändern", "Left/right: change amount"))));
        inv.setItem(34, icon(holder.definition.shaped() ? Material.CRAFTING_TABLE : Material.PAPER,
                "§b" + (holder.definition.shaped() ? lang.text("Geformtes Rezept", "Shaped recipe") : lang.text("Formloses Rezept", "Shapeless recipe")), "§7" + lang.text("Klicken zum Wechseln", "Click to toggle")));
        inv.setItem(35, icon(Material.HOPPER, "§d" + lang.text("Kategorie", "Category"), "§7" + holder.definition.category().label(lang)));
        inv.setItem(45, icon(Material.ARROW, "§e← " + lang.text("Abbrechen", "Cancel")));
        inv.setItem(47, icon(Material.CHEST, "§f" + lang.text("Inventar-Hilfe", "Inventory help"),
                "§7" + lang.text("Klick: nächste freie Zutat", "Click: next free ingredient"), "§7" + lang.text("Shift-Klick: Ausgabe", "Shift-click: output")));
        inv.setItem(49, icon(Material.LIME_CONCRETE, "§a✓ " + lang.text("Speichern", "Save")));
        inv.setItem(53, icon(Material.TNT, "§c" + lang.text("Rezept löschen", "Delete recipe"), "§7Shift + Klick"));
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        InventoryHolder rawHolder = event.getView().getTopInventory().getHolder();
        if (!(rawHolder instanceof RaezeptHolder)) return;
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (rawHolder instanceof BrowserHolder holder) clickBrowser(player, holder, slot);
        else if (rawHolder instanceof RecipeListHolder holder) clickRecipeList(player, holder, slot);
        else if (rawHolder instanceof ViewHolder holder) clickView(player, holder, slot, event.getClick());
        else if (rawHolder instanceof EditorHolder holder) clickEditor(player, holder, slot, event);
    }

    private void clickBrowser(Player player, BrowserHolder holder, int slot) {
        BrowserState browser = new BrowserState(holder.page, holder.query, holder.category);
        if (holder.items.containsKey(slot)) { openRecipeList(player, holder.items.get(slot), 0, browser); return; }
        switch (slot) {
            case 45 -> openBrowser(player, holder.page - 1, holder.query, holder.category);
            case 46 -> {
                searches.put(player.getUniqueId(), browser);
                player.closeInventory();
                player.sendMessage("§bRaezept §7» §f" + lang(player).text("Suchbegriff in den Chat schreiben (oder 'abbrechen').", "Type a search term in chat (or 'cancel')."));
            }
            case 47 -> {
                Lang next = lang(player) == Lang.DE ? Lang.EN : Lang.DE;
                languages.put(player.getUniqueId(), next);
                plugin.getConfig().set("players." + player.getUniqueId() + ".language", next.name().toLowerCase());
                plugin.saveConfig();
                openBrowser(player, holder.page, holder.query, holder.category);
            }
            case 48 -> openBrowser(player, 0, holder.query, next(holder.category));
            case 49 -> player.closeInventory();
            case 50 -> openBrowser(player, 0, "", Category.ALL);
            case 52 -> openBrowser(player, holder.page + 1, holder.query, holder.category);
            case 53 -> { if (canEdit(player)) openEditor(player, new RecipeDefinition(UUID.randomUUID().toString().replace("-", ""), null), browser, null); }
        }
    }

    private void clickRecipeList(Player player, RecipeListHolder holder, int slot) {
        RecipeLocation location = holder.location;
        int index = location.page() * 45 + slot;
        if (slot >= 0 && slot < 45 && index < holder.entries.size()) { openView(player, holder.entries.get(index), location); return; }
        if (slot == 45) openRecipeList(player, location.output(), location.page() - 1, location.browser());
        else if (slot == 49) openBrowser(player, location.browser());
        else if (slot == 52) openRecipeList(player, location.output(), location.page() + 1, location.browser());
        else if (slot == 53 && canEdit(player)) {
            openEditor(player, new RecipeDefinition(UUID.randomUUID().toString().replace("-", ""), location.output()), location.browser(), location);
        }
    }

    private void clickView(Player player, ViewHolder holder, int slot, ClickType click) {
        RecipeLocation location = holder.location;
        if (slot == 45) openRecipeList(player, location.output(), location.page(), location.browser());
        else if (slot == 49 && holder.entry.customId() != null && canEdit(player)) {
            RecipeDefinition def = repository.get(holder.entry.customId());
            if (def != null) openEditor(player, def, location.browser(), location);
        } else if (slot == 53 && click.isShiftClick() && holder.entry.customId() != null && canEdit(player)) {
            delete(player, holder.entry.customId());
            openRecipeList(player, location.output(), location.page(), location.browser());
        }
    }

    private void clickEditor(Player player, EditorHolder holder, int rawSlot, InventoryClickEvent event) {
        if (rawSlot >= holder.inventory.getSize()) {
            ItemStack clicked = event.getCurrentItem();
            if (clicked == null || clicked.getType().isAir()) return;
            if (event.isShiftClick()) holder.definition.output(clicked);
            else {
                for (int i = 0; i < 9; i++) if (holder.definition.ingredient(i) == null) { ItemStack copy = clicked.clone(); copy.setAmount(1); holder.definition.ingredient(i, copy); break; }
            }
            renderEditor(player, holder);
            return;
        }
        int gridIndex = indexOfGrid(rawSlot);
        if (gridIndex >= 0) {
            ItemStack cursor = event.getCursor();
            if (event.isShiftClick() && event.isLeftClick()) holder.definition.retained(gridIndex, !holder.definition.retained(gridIndex));
            else if (event.isRightClick()) { holder.definition.ingredient(gridIndex, null); holder.definition.retained(gridIndex, false); }
            else if (cursor != null && !cursor.getType().isAir()) { ItemStack copy = cursor.clone(); copy.setAmount(1); holder.definition.ingredient(gridIndex, copy); }
            renderEditor(player, holder);
            return;
        }
        if (rawSlot == 24) {
            ItemStack cursor = event.getCursor();
            if (cursor != null && !cursor.getType().isAir()) holder.definition.output(cursor);
            else {
                ItemStack output = holder.definition.output();
                if (output != null) {
                    int amount = output.getAmount() + (event.isRightClick() ? -1 : 1);
                    if (amount <= 0) holder.definition.output(null); else { output.setAmount(Math.min(output.getMaxStackSize(), amount)); holder.definition.output(output); }
                }
            }
            renderEditor(player, holder);
        } else if (rawSlot == 34) { holder.definition.shaped(!holder.definition.shaped()); renderEditor(player, holder); }
        else if (rawSlot == 35) { holder.definition.category(next(holder.definition.category())); renderEditor(player, holder); }
        else if (rawSlot == 45) returnFromEditor(player, holder);
        else if (rawSlot == 49) save(player, holder);
        else if (rawSlot == 53 && event.isShiftClick()) {
            if (repository.get(holder.definition.id()) != null) delete(player, holder.definition.id());
            returnFromEditor(player, holder);
        }
    }

    private void returnFromEditor(Player player, EditorHolder holder) {
        if (holder.back == null) openBrowser(player, holder.browser);
        else openRecipeList(player, holder.back.output(), holder.back.page(), holder.browser);
    }

    private void save(Player player, EditorHolder holder) {
        RecipeDefinition def = holder.definition;
        if (def.output() == null || def.output().getType().isAir() || !def.hasIngredient()) {
            player.sendMessage("§c" + lang(player).text("Ausgabe und mindestens eine Zutat werden benötigt.", "An output and at least one ingredient are required."));
            return;
        }
        repository.put(def);
        try { repository.save(); }
        catch (IOException ex) { plugin.getLogger().severe("Could not save recipes.yml: " + ex.getMessage()); player.sendMessage("§cSpeichern fehlgeschlagen."); return; }
        if (!service.register(def)) { player.sendMessage("§c" + lang(player).text("Das Rezept konnte nicht registriert werden.", "The recipe could not be registered.")); return; }
        player.sendMessage("§aRaezept §7» §f" + lang(player).text("Rezept gespeichert.", "Recipe saved."));
        int page = holder.back != null && holder.back.output().isSimilar(def.output()) ? holder.back.page() : 0;
        openRecipeList(player, def.output(), page, holder.browser);
    }

    private void delete(Player player, String id) {
        service.unregister(id);
        repository.remove(id);
        try { repository.save(); } catch (IOException ex) { plugin.getLogger().severe("Could not save recipes.yml: " + ex.getMessage()); }
        player.sendMessage("§cRaezept §7» §f" + lang(player).text("Rezept gelöscht.", "Recipe deleted."));
    }

    @SuppressWarnings("deprecation")
    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        BrowserState state = searches.remove(event.getPlayer().getUniqueId());
        if (state == null) return;
        event.setCancelled(true);
        String query = event.getMessage().trim();
        BrowserState destination = query.equalsIgnoreCase("abbrechen") || query.equalsIgnoreCase("cancel")
                ? state : new BrowserState(0, query, state.category());
        Bukkit.getScheduler().runTask(plugin, () -> openBrowser(event.getPlayer(), destination));
    }

    @EventHandler public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof RaezeptHolder) event.setCancelled(true);
    }

    @EventHandler public void onClose(InventoryCloseEvent event) {
        // Editor inventories contain display copies only; nothing must be returned or removed.
    }

    private boolean canEdit(Player player) {
        if (player.hasPermission("raezept.edit")) return true;
        player.sendMessage("§c" + lang(player).text("Dafür fehlt dir raezept.edit.", "You need raezept.edit."));
        return false;
    }

    private static Category next(Category category) { Category[] values = Category.values(); return values[(category.ordinal() + 1) % values.length]; }
    private static int indexOfGrid(int slot) { for (int i = 0; i < GRID.length; i++) if (GRID[i] == slot) return i; return -1; }
    private static String fingerprint(ItemStack item) { return item.getType().getKey() + ":" + item.serialize().hashCode(); }
    private static String plainName(ItemStack item) {
        if (item.hasItemMeta() && item.getItemMeta().hasDisplayName()) return ChatColor.stripColor(item.getItemMeta().getDisplayName());
        String[] words = item.getType().name().toLowerCase(Locale.ROOT).split("_");
        StringBuilder name = new StringBuilder();
        for (String word : words) name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1)).append(' ');
        return name.toString().trim();
    }
    private static ItemStack icon(Material material, String name, String... lore) { return described(new ItemStack(material), List.of(lore), name); }
    private static ItemStack described(ItemStack original, List<String> lore) { return described(original, lore, null); }
    private static ItemStack described(ItemStack original, List<String> lore, String forcedName) {
        ItemStack item = original.clone(); ItemMeta meta = item.getItemMeta();
        if (forcedName != null) meta.setDisplayName(forcedName);
        List<String> combined = new ArrayList<>();
        if (meta.hasLore() && meta.getLore() != null) combined.addAll(meta.getLore());
        combined.addAll(lore); meta.setLore(combined); item.setItemMeta(meta); return item;
    }
    private static void fill(Inventory inventory, Material material) { ItemStack pane = icon(material, " "); for (int i = 0; i < inventory.getSize(); i++) inventory.setItem(i, pane); }

    private interface RaezeptHolder extends InventoryHolder {}
    private static final class BrowserHolder implements RaezeptHolder {
        private Inventory inventory; final int page; final String query; final Category category; final Map<Integer, ItemStack> items = new HashMap<>();
        BrowserHolder(int page, String query, Category category) { this.page = page; this.query = query; this.category = category; }
        public Inventory getInventory() { return inventory; }
    }
    private static final class RecipeListHolder implements RaezeptHolder {
        private Inventory inventory; final RecipeLocation location; final List<RecipeService.RecipeEntry> entries;
        RecipeListHolder(RecipeLocation location, List<RecipeService.RecipeEntry> entries) { this.location = location; this.entries = entries; }
        public Inventory getInventory() { return inventory; }
    }
    private static final class ViewHolder implements RaezeptHolder {
        private Inventory inventory; final RecipeService.RecipeEntry entry; final RecipeLocation location;
        ViewHolder(RecipeService.RecipeEntry entry, RecipeLocation location) { this.entry = entry; this.location = location; }
        public Inventory getInventory() { return inventory; }
    }
    private static final class EditorHolder implements RaezeptHolder {
        private Inventory inventory; final RecipeDefinition definition; final BrowserState browser; final RecipeLocation back;
        EditorHolder(RecipeDefinition definition, BrowserState browser, RecipeLocation back) { this.definition = definition; this.browser = browser; this.back = back; }
        public Inventory getInventory() { return inventory; }
    }
    private record BrowserState(int page, String query, Category category) {}
    private record RecipeLocation(ItemStack output, int page, BrowserState browser) {}
}
