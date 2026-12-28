package app.zencii.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/** Tum menu ekranlari. Islemler oyuncunun kendi komutlariyla yapilir, izinler aynen gecerlidir. */
public final class Menus {

    /** 6 satirlik menude ic kisimdaki 28 slot. */
    private static final int[] SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43};

    record Entry(ItemStack item, BiConsumer<Player, Boolean> action) {}

    private final ZenciiGUI plugin;
    private final AdminMenus extra;

    Menus(ZenciiGUI plugin) {
        this.plugin = plugin;
        this.extra = new AdminMenus(plugin, this);
    }

    public void open(Player player, String name) {
        switch (name) {
            case "evler" -> homes(player, 0);
            case "warplar" -> warps(player, 0);
            case "tpa" -> tpa(player, 0);
            case "kitler" -> kits(player, 0);
            case "para" -> economy(player, 0);
            case "araclar" -> tools(player);
            case "admin" -> admin(player);
            case "rtp" -> extra.rtp(player);
            default -> main(player);
        }
    }

    void show(Player player, Menu menu) {
        player.openInventory(menu.getInventory());
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.2f);
    }

    void run(Player player, String command) {
        player.closeInventory();
        player.performCommand(command);
    }

    public void main(Player player) {
        int rows = Math.max(3, Math.min(6, plugin.getConfig().getInt("ana-menu.satir", 6)));
        Menu menu = new Menu(plugin.getConfig().getString("ana-menu.baslik", "Menu"), rows);
        ConfigurationSection buttons = plugin.getConfig().getConfigurationSection("ana-menu.butonlar");
        if (buttons != null) {
            for (String key : buttons.getKeys(false)) {
                ConfigurationSection b = buttons.getConfigurationSection(key);
                if (b == null) continue;
                String permission = b.getString("izin");
                if (permission != null && !player.hasPermission(permission)) continue;
                Material material = Material.matchMaterial(b.getString("esya", "STONE"));
                if (material == null || !material.isItem() || material.isAir()) material = Material.BARRIER;
                ItemStack item = Menu.item(new ItemStack(material), b.getString("isim", key), b.getStringList("aciklama"));
                menu.set(b.getInt("slot", -1), item, click -> {
                    String sub = b.getString("menu");
                    String command = b.getString("komut");
                    if (sub != null) open(player, sub);
                    else if ("rtp".equals(command)) extra.rtp(player);
                    else if (command != null) run(player, command);
                });
            }
        }
        menu.set(rows * 9 - 5, Menu.item(Material.BARRIER, "<red><bold>Kapat"), c -> player.closeInventory());
        show(player, menu);
    }

    void paged(Player player, String title, List<Entry> entries, int page,
                       java.util.function.IntConsumer reopen, java.util.function.Consumer<Menu> extra) {
        int pages = Math.max(1, (entries.size() + SLOTS.length - 1) / SLOTS.length);
        int current = Math.max(0, Math.min(page, pages - 1));
        Menu menu = new Menu(title + " <dark_gray>(" + (current + 1) + "/" + pages + ")", 6);
        for (int i = 0; i < SLOTS.length; i++) {
            int index = current * SLOTS.length + i;
            if (index >= entries.size()) break;
            Entry entry = entries.get(index);
            menu.set(SLOTS[i], entry.item(), click -> {
                if (click.isLeftClick() || click.isRightClick()) {
                    entry.action().accept(player, click.isRightClick());
                }
            });
        }
        if (entries.isEmpty()) menu.set(22, Menu.item(Material.STRUCTURE_VOID, "<gray>Burada henuz bir sey yok"), null);
        if (current > 0) menu.set(48, Menu.item(Material.ARROW, "<yellow>Onceki sayfa"), c -> reopen.accept(current - 1));
        if (current < pages - 1) menu.set(50, Menu.item(Material.ARROW, "<yellow>Sonraki sayfa"), c -> reopen.accept(current + 1));
        menu.set(49, Menu.item(Material.OAK_DOOR, "<red>Ana menu"), c -> main(player));
        if (extra != null) extra.accept(menu);
        show(player, menu);
    }

    public void homes(Player player, int page) {
        List<String> homes = plugin.provider().homes(player);
        List<Entry> entries = new ArrayList<>();
        for (String home : homes) {
            entries.add(new Entry(Menu.item(Material.RED_BED, "<red><bold>" + home,
                    "<green>Sol tik: <gray>isinlan", "<red>Sag tik: <gray>sil"), (p, right) -> {
                if (right) confirmDelete(p, home);
                else run(p, "home " + home);
            }));
        }
        paged(player, "<red><bold>Evlerim", entries, page, n -> homes(player, n), menu ->
                menu.set(46, Menu.item(Material.LIME_DYE, "<green><bold>Buraya ev kur",
                        "<gray>Bulundugun yeri kaydeder"), c -> {
                    List<String> current = plugin.provider().homes(player);
                    int n = 1;
                    while (current.contains("ev" + n)) n++;
                    player.performCommand("sethome ev" + n);
                    homes(player, page);
                }));
    }

    private void confirmDelete(Player player, String home) {
        Menu menu = new Menu("<dark_red><bold>Silinsin mi?", 3);
        menu.set(11, Menu.item(Material.LIME_CONCRETE, "<green><bold>Evet, sil", "<gray>" + home), c -> {
            player.performCommand("delhome " + home);
            homes(player, 0);
        });
        menu.set(15, Menu.item(Material.RED_CONCRETE, "<red><bold>Vazgec"), c -> homes(player, 0));
        show(player, menu);
    }

    public void warps(Player player, int page) {
        List<Entry> entries = new ArrayList<>();
        for (String warp : plugin.provider().warps()) {
            entries.add(new Entry(Menu.item(Material.ENDER_EYE, "<aqua><bold>" + warp, "<gray>Tikla ve isinlan"),
                    (p, right) -> run(p, "warp " + warp)));
        }
        paged(player, "<aqua><bold>Warplar", entries, page, n -> warps(player, n), null);
    }

    public void kits(Player player, int page) {
        List<Entry> entries = new ArrayList<>();
        for (String kit : plugin.provider().kits()) {
            entries.add(new Entry(Menu.item(Material.CHEST, "<gold><bold>" + kit, "<gray>Tikla ve al"),
                    (p, right) -> run(p, "kit " + kit)));
        }
        paged(player, "<gold><bold>Kitler", entries, page, n -> kits(player, n), null);
    }

    private List<Entry> players(Player viewer, List<String> lore,
                                java.util.function.Function<String, BiConsumer<Player, Boolean>> action) {
        List<Entry> entries = new ArrayList<>();
        for (Player target : Bukkit.getOnlinePlayers()) {
            if (target.equals(viewer) || !viewer.canSee(target)) continue;
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            head.editMeta(SkullMeta.class, meta -> meta.setOwningPlayer(target));
            entries.add(new Entry(Menu.item(head, "<yellow><bold>" + target.getName(), lore),
                    action.apply(target.getName())));
        }
        return entries;
    }

    public void tpa(Player player, int page) {
        List<Entry> entries = players(player,
                List.of("<green>Sol tik: <gray>yanina git (tpa)", "<aqua>Sag tik: <gray>yanina cagir (tpahere)"),
                name -> (p, right) -> run(p, (right ? "tpahere " : "tpa ") + name));
        paged(player, "<light_purple><bold>Isinlanma Istegi", entries, page, n -> tpa(player, n), menu -> {
            menu.set(45, Menu.item(Material.LIME_DYE, "<green><bold>Istegi kabul et"), c -> run(player, "tpaccept"));
            menu.set(46, Menu.item(Material.RED_DYE, "<red><bold>Istegi reddet"), c -> run(player, "tpdeny"));
            menu.set(52, Menu.item(Material.LEVER, "<yellow><bold>TPA ac / kapat"), c -> run(player, "tptoggle"));
        });
    }

    public void economy(Player player, int page) {
        List<Entry> entries = players(player, List.of("<gray>Tikla ve para gonder"),
                name -> (p, right) -> amounts(p, name));
        paged(player, "<green><bold>Para Gonder", entries, page, n -> economy(player, n), menu -> {
            menu.set(45, Menu.item(Material.EMERALD, "<green><bold>Bakiyem"), c -> run(player, "balance"));
            menu.set(46, Menu.item(Material.GOLD_INGOT, "<gold><bold>En zenginler"), c -> run(player, "baltop"));
        });
    }

    private void amounts(Player player, String target) {
        Menu menu = new Menu("<green><bold>Miktar: <white>" + target, 3);
        List<Integer> values = plugin.getConfig().getIntegerList("para-miktarlari");
        for (int i = 0; i < Math.min(7, values.size()); i++) {
            int value = values.get(i);
            if (value <= 0) continue;
            menu.set(10 + i, Menu.item(Material.EMERALD, "<green><bold>" + value, "<gray>Tikla ve gonder"),
                    c -> run(player, "pay " + target + " " + value));
        }
        menu.set(22, Menu.item(Material.OAK_DOOR, "<red>Geri"), c -> economy(player, 0));
        show(player, menu);
    }

    private void button(Menu menu, Player player, int slot, Material material, String name, String command) {
        menu.set(slot, Menu.item(material, name, "<dark_gray>/" + command), c -> run(player, command));
    }

    private void back(Menu menu, Player player, int slot) {
        menu.set(slot, Menu.item(Material.OAK_DOOR, "<red>Ana menu"), c -> main(player));
    }

    public void tools(Player player) {
        Menu menu = new Menu("<white><bold>Araclar", 4);
        button(menu, player, 10, Material.CRAFTING_TABLE, "<yellow>Calisma masasi", "craft");
        button(menu, player, 12, Material.ENDER_CHEST, "<light_purple>Ender sandigi", "enderchest");
        button(menu, player, 14, Material.CAULDRON, "<gray>Cop kutusu", "cop");
        button(menu, player, 16, Material.LEATHER_HELMET, "<gold>Sapka", "hat");
        button(menu, player, 20, Material.CLOCK, "<aqua>AFK", "afk");
        button(menu, player, 22, Material.REDSTONE, "<green>Ping", "ping");
        button(menu, player, 24, Material.BOOK, "<yellow>Oynama suresi", "playtime");
        back(menu, player, 31);
        show(player, menu);
    }

    public void admin(Player player) {
        if (!player.hasPermission("zenciigui.admin")) {
            main(player);
            return;
        }
        Menu menu = new Menu("<red><bold>Yonetici", 6);
        menu.set(38, Menu.item(Material.COMPARATOR, "<gold><bold>Sunucu Ayarlari", "<gray>RTP, sinir, sureler"),
                c -> extra.settings(player));
        menu.set(40, Menu.item(Material.SPYGLASS, "<aqua><bold>Istatistikler", "<gray>TPS, RAM, dunyalar"),
                c -> extra.stats(player));
        menu.set(42, Menu.item(Material.PLAYER_HEAD, "<yellow><bold>Oyuncular", "<gray>Envanter, bilgi, islemler"),
                c -> extra.players(player, 0));
        button(menu, player, 10, Material.GRASS_BLOCK, "<green>Hayatta kalma", "gm 0");
        button(menu, player, 11, Material.DIAMOND_BLOCK, "<aqua>Yaratici", "gm 1");
        button(menu, player, 12, Material.ENDER_EYE, "<gray>Izleyici", "gm 3");
        button(menu, player, 14, Material.SUNFLOWER, "<yellow>Gunduz", "gunduz");
        button(menu, player, 15, Material.BLACK_WOOL, "<dark_aqua>Gece", "gece");
        button(menu, player, 16, Material.WATER_BUCKET, "<aqua>Havayi ac", "gunes");
        button(menu, player, 20, Material.FEATHER, "<white>Ucus", "fly");
        button(menu, player, 21, Material.GOLDEN_APPLE, "<gold>Olumsuzluk", "god");
        button(menu, player, 23, Material.COOKED_BEEF, "<red>Iyiles", "heal");
        button(menu, player, 24, Material.RED_BED, "<yellow>Spawn ayarla", "setspawn");
        back(menu, player, 49);
        show(player, menu);
    }
}
