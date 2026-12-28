package app.zencii.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Tek bir menu ekrani. Tiklama islemleri slot numarasina gore tutulur. */
public final class Menu implements InventoryHolder {

    private final Inventory inventory;
    private final Map<Integer, Consumer<ClickType>> actions = new HashMap<>();

    public Menu(String title, int rows) {
        inventory = Bukkit.createInventory(this, rows * 9, MiniMessage.miniMessage().deserialize(title));
        ItemStack dark = item(Material.BLACK_STAINED_GLASS_PANE, " ");
        ItemStack accent = item(Material.ORANGE_STAINED_GLASS_PANE, " ");
        int size = rows * 9;
        for (int i = 0; i < size; i++) {
            boolean edge = i < 9 || i >= size - 9 || i % 9 == 0 || i % 9 == 8;
            boolean corner = i == 0 || i == 8 || i == size - 9 || i == size - 1;
            if (edge) inventory.setItem(i, corner ? accent : dark);
        }
    }

    public static ItemStack item(Material material, String name, String... lore) {
        return item(new ItemStack(material), name, Arrays.asList(lore));
    }

    public static ItemStack item(ItemStack stack, String name, List<String> lore) {
        stack.editMeta(meta -> {
            meta.displayName(text(name));
            meta.lore(lore.stream().map(Menu::text).toList());
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        });
        return stack;
    }

    private static Component text(String mini) {
        return MiniMessage.miniMessage().deserialize(mini).decorationIfAbsent(TextDecoration.ITALIC,
                TextDecoration.State.FALSE);
    }

    public void set(int slot, ItemStack stack, Consumer<ClickType> action) {
        if (slot < 0 || slot >= inventory.getSize()) return;
        inventory.setItem(slot, stack);
        if (action != null) actions.put(slot, action);
    }

    void click(int slot, ClickType type) {
        Consumer<ClickType> action = actions.get(slot);
        if (action != null) action.accept(type);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
