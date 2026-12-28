package app.zencii.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Statistic;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.Plugin;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** RTP menusu, ayar paneli, istatistikler ve oyuncu yonetimi. */
public final class AdminMenus {

    private final ZenciiGUI plugin;
    private final Menus menus;

    AdminMenus(ZenciiGUI plugin, Menus menus) {
        this.plugin = plugin;
        this.menus = menus;
    }

    private static Plugin essentials() {
        Plugin found = Bukkit.getPluginManager().getPlugin("ZenciiEssentials");
        return found != null && found.isEnabled() ? found : null;
    }

    // ---------------- RTP ----------------
    public void rtp(Player player) {
        Menu menu = new Menu("<gradient:#00e676:#00b0ff><bold>Rastgele Isinlan</bold></gradient>", 3);
        rtpButton(menu, player, 11, "dunya", Material.GRASS_BLOCK, "<green><bold>Dunya", "Yesil topraklar, yeni biyomlar");
        rtpButton(menu, player, 13, "nether", Material.NETHERRACK, "<red><bold>Nether", "Lavlar ve kaleler, dikkatli ol!");
        rtpButton(menu, player, 15, "end", Material.END_STONE, "<light_purple><bold>End", "Ejderhanin diyari");
        menu.set(22, Menu.item(Material.OAK_DOOR, "<red>Ana menu"), c -> menus.main(player));
        menus.show(player, menu);
    }

    private void rtpButton(Menu menu, Player player, int slot, String type, Material material,
                           String name, String description) {
        Plugin zencii = essentials();
        List<String> lore = new ArrayList<>();
        lore.add("<gray>" + description);
        boolean open = true;
        if (zencii != null) {
            String path = "rtp.dunyalar." + type + ".";
            open = zencii.getConfig().getBoolean(path + "aktif", true);
            World world = Bukkit.getWorld(zencii.getConfig().getString(path + "dunya", ""));
            lore.add(" ");
            lore.add("<dark_gray>» <gray>Uzaklik: <white>" + zencii.getConfig().getInt(path + "min")
                    + " - " + zencii.getConfig().getInt(path + "max") + " blok");
            if (world != null) lore.add("<dark_gray>» <gray>Oradaki oyuncu: <white>" + world.getPlayers().size());
        }
        lore.add(" ");
        lore.add(open ? "<yellow>Tikla ve isinlan!" : "<red>Su an kapali");
        boolean enabled = open;
        menu.set(slot, Menu.item(new ItemStack(material), name, lore),
                enabled ? c -> menus.run(player, "rtp " + type) : null);
    }

    // ---------------- Ayarlar ----------------
    private boolean canEdit(Player player) {
        return player.hasPermission("zenciigui.admin") && player.hasPermission("zencii.admin.reload")
                && essentials() != null;
    }

    public void settings(Player player) {
        if (!canEdit(player)) {
            player.sendMessage("Ayar paneli icin ZenciiEssentials ve yetki gerekli.");
            return;
        }
        Menu menu = new Menu("<gold><bold>Sunucu Ayarlari", 6);
        number(menu, player, 10, Material.CLOCK, "Isinlanma bekleme (sn)", "isinlanma.bekleme-saniye", 1, 0, 60, false, this::settings);
        number(menu, player, 11, Material.ENDER_PEARL, "RTP bekleme (sn)", "isinlanma.rtp-cooldown-saniye", 10, 0, 3600, false, this::settings);
        number(menu, player, 12, Material.PAPER, "TPA istek suresi (sn)", "isinlanma.tpa-sure-saniye", 10, 10, 600, false, this::settings);
        number(menu, player, 13, Material.RED_BED, "Ev limiti", "ev.varsayilan-limit", 1, 1, 100, false, this::settings);
        number(menu, player, 14, Material.EMERALD, "Baslangic parasi", "ekonomi.baslangic", 100, 0, 1_000_000, false, this::settings);
        number(menu, player, 15, Material.GRAY_DYE, "Otomatik AFK (dk, 0=kapali)", "afk.otomatik-dakika", 1, 0, 120, false, this::settings);
        number(menu, player, 19, Material.BELL, "Duyuru araligi (dk)", "duyurular.aralik-dakika", 1, 1, 120, true, this::settings);
        number(menu, player, 20, Material.NETHER_BRICK, "Nether uyari araligi (dk)", "nether-uyari.aralik-dakika", 1, 1, 120, true, this::settings);
        number(menu, player, 22, Material.GRASS_BLOCK, "Dunya siniri", "sinir.overworld", 500, 500, 100_000, true, this::settings);
        number(menu, player, 23, Material.NETHERRACK, "Nether siniri", "sinir.nether", 500, 500, 100_000, true, this::settings);
        number(menu, player, 24, Material.END_STONE, "End siniri", "sinir.end", 500, 500, 100_000, true, this::settings);
        toggle(menu, player, 28, "Dunya siniri aktif", "sinir.aktif", true, this::settings);
        toggle(menu, player, 29, "Nether portal korumasi", "sinir.nether-portal-koruma", false, this::settings);
        toggle(menu, player, 30, "Sohbet formati", "sohbet.aktif", false, this::settings);
        menu.set(32, Menu.item(Material.GRASS_BLOCK, "<green><bold>RTP: Dunya", "<gray>Tikla ve duzenle"), c -> rtpSettings(player, "dunya"));
        menu.set(33, Menu.item(Material.NETHERRACK, "<red><bold>RTP: Nether", "<gray>Tikla ve duzenle"), c -> rtpSettings(player, "nether"));
        menu.set(34, Menu.item(Material.END_STONE, "<light_purple><bold>RTP: End", "<gray>Tikla ve duzenle"), c -> rtpSettings(player, "end"));
        menu.set(49, Menu.item(Material.OAK_DOOR, "<red>Yonetici menusu"), c -> menus.admin(player));
        menus.show(player, menu);
    }

    private void rtpSettings(Player player, String type) {
        if (!canEdit(player)) return;
        Plugin zencii = essentials();
        String path = "rtp.dunyalar." + type + ".";
        Menu menu = new Menu("<gold><bold>RTP Ayari: " + type, 4);
        toggle(menu, player, 10, "Bu RTP acik", path + "aktif", false, p -> rtpSettings(p, type));
        String current = zencii.getConfig().getString(path + "dunya", "");
        menu.set(12, Menu.item(Material.FILLED_MAP, "<aqua><bold>Hedef dunya", "<gray>Secili: <white>" + current,
                "<yellow>Tikla ve degistir"), c -> {
            World.Environment wanted = switch (type) {
                case "nether" -> World.Environment.NETHER;
                case "end" -> World.Environment.THE_END;
                default -> World.Environment.NORMAL;
            };
            List<String> names = Bukkit.getWorlds().stream()
                    .filter(w -> w.getEnvironment() == wanted).map(World::getName).toList();
            if (names.isEmpty()) return;
            apply(path + "dunya", names.get((names.indexOf(current) + 1) % names.size()), false);
            rtpSettings(player, type);
        });
        number(menu, player, 14, Material.IRON_INGOT, "En yakin uzaklik (min)", path + "min", 100, 0, 100_000, false, p -> rtpSettings(p, type));
        number(menu, player, 16, Material.DIAMOND, "En uzak uzaklik (max)", path + "max", 100, 50, 100_000, false, p -> rtpSettings(p, type));
        menu.set(31, Menu.item(Material.OAK_DOOR, "<red>Ayarlar"), c -> settings(player));
        menus.show(player, menu);
    }

    private void number(Menu menu, Player player, int slot, Material material, String name, String path,
                        int step, int min, int max, boolean reload, java.util.function.Consumer<Player> reopen) {
        int value = essentials().getConfig().getInt(path);
        menu.set(slot, Menu.item(material, "<yellow><bold>" + name, "<gray>Deger: <white>" + value, " ",
                "<green>Sol tik: <gray>+" + step, "<red>Sag tik: <gray>-" + step,
                "<aqua>Shift: <gray>10 kat"), click -> {
            if (!canEdit(player)) return;
            long change = (long) step * (click.isShiftClick() ? 10 : 1) * (click.isRightClick() ? -1 : 1);
            int current = essentials().getConfig().getInt(path);
            apply(path, (int) Math.max(min, Math.min(max, current + change)), reload);
            reopen.accept(player);
        });
    }

    private void toggle(Menu menu, Player player, int slot, String name, String path, boolean reload,
                        java.util.function.Consumer<Player> reopen) {
        boolean on = essentials().getConfig().getBoolean(path, true);
        menu.set(slot, Menu.item(on ? Material.LIME_DYE : Material.GRAY_DYE, "<yellow><bold>" + name,
                on ? "<green>Acik" : "<red>Kapali", "<gray>Tikla ve degistir"), c -> {
            if (!canEdit(player)) return;
            apply(path, !essentials().getConfig().getBoolean(path, true), reload);
            reopen.accept(player);
        });
    }

    private void apply(String path, Object value, boolean reload) {
        Plugin zencii = essentials();
        if (zencii == null) return;
        zencii.getConfig().set(path, value);
        zencii.saveConfig();
        if (!reload) return;
        try {
            zencii.getClass().getMethod("reload").invoke(zencii);
        } catch (ReflectiveOperationException e) {
            plugin.getLogger().warning("ZenciiEssentials yenilenemedi: " + e.getMessage());
        }
    }

    // ---------------- Istatistikler ----------------
    public void stats(Player player) {
        if (!player.hasPermission("zenciigui.admin")) return;
        Menu menu = new Menu("<aqua><bold>Sunucu Istatistikleri", 6);
        Runtime runtime = Runtime.getRuntime();
        long up = ManagementFactory.getRuntimeMXBean().getUptime() / 60_000;
        double tps = Math.min(20, Bukkit.getTPS()[0]);
        menu.set(10, Menu.item(tps > 18 ? Material.LIME_CONCRETE : Material.RED_CONCRETE, "<green><bold>Performans",
                "<gray>TPS: <white>" + String.format(Locale.US, "%.1f", tps),
                "<gray>MSPT: <white>" + String.format(Locale.US, "%.1f", Bukkit.getAverageTickTime())), null);
        menu.set(12, Menu.item(Material.REDSTONE, "<red><bold>Bellek",
                "<gray>Kullanilan: <white>" + (runtime.totalMemory() - runtime.freeMemory()) / 1_048_576 + " MB",
                "<gray>En fazla: <white>" + runtime.maxMemory() / 1_048_576 + " MB"), null);
        menu.set(14, Menu.item(Material.CLOCK, "<yellow><bold>Acik Kalma",
                "<white>" + up / 1440 + " gun " + up / 60 % 24 + " saat " + up % 60 + " dakika"), null);
        menu.set(16, Menu.item(Material.PLAYER_HEAD, "<light_purple><bold>Oyuncular",
                "<gray>Online: <white>" + Bukkit.getOnlinePlayers().size() + "/" + Bukkit.getMaxPlayers(),
                "<gray>Sunucu surumu: <white>" + Bukkit.getMinecraftVersion(),
                "<gray>Plugin sayisi: <white>" + Bukkit.getPluginManager().getPlugins().length), null);
        economyStats(menu);
        int slot = 28;
        for (World world : Bukkit.getWorlds()) {
            if (slot > 34) break;
            Material icon = switch (world.getEnvironment()) {
                case NETHER -> Material.NETHERRACK;
                case THE_END -> Material.END_STONE;
                default -> Material.GRASS_BLOCK;
            };
            menu.set(slot++, Menu.item(icon, "<aqua><bold>" + world.getName(),
                    "<gray>Oyuncu: <white>" + world.getPlayers().size(),
                    "<gray>Yuklu chunk: <white>" + world.getChunkCount(),
                    "<gray>Varlik: <white>" + world.getEntityCount(),
                    "<gray>Sinir: <white>" + (long) world.getWorldBorder().getSize()), null);
        }
        menu.set(48, Menu.item(Material.SUNFLOWER, "<yellow>Yenile"), c -> stats(player));
        menu.set(49, Menu.item(Material.OAK_DOOR, "<red>Yonetici menusu"), c -> menus.admin(player));
        menus.show(player, menu);
    }

    private void economyStats(Menu menu) {
        Plugin zencii = essentials();
        if (zencii == null) return;
        try {
            Object data = zencii.getClass().getMethod("data").invoke(zencii);
            List<?> accounts = (List<?>) data.getClass().getMethod("top", int.class).invoke(data, Integer.MAX_VALUE);
            double total = 0;
            for (Object account : accounts) total += (Double) ((Map.Entry<?, ?>) account).getValue();
            menu.set(22, Menu.item(Material.EMERALD_BLOCK, "<green><bold>Ekonomi ve Kayitlar",
                    "<gray>Kayitli oyuncu: <white>" + accounts.size(),
                    "<gray>Toplam para: <white>" + String.format(Locale.US, "%,.0f", total),
                    "<gray>Warp sayisi: <white>" + plugin.provider().warps().size()), null);
        } catch (ReflectiveOperationException e) {
            plugin.getLogger().warning("Ekonomi istatistigi okunamadi: " + e.getMessage());
        }
    }

    // ---------------- Oyuncu yonetimi ----------------
    public void players(Player admin, int page) {
        if (!admin.hasPermission("zenciigui.admin")) return;
        List<Menus.Entry> entries = new ArrayList<>();
        for (Player target : Bukkit.getOnlinePlayers()) {
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            head.editMeta(SkullMeta.class, meta -> meta.setOwningPlayer(target));
            UUID id = target.getUniqueId();
            entries.add(new Menus.Entry(Menu.item(head, "<yellow><bold>" + target.getName(),
                    List.of("<gray>Tikla ve yonet")), (p, right) -> detail(p, id)));
        }
        menus.paged(admin, "<red><bold>Oyuncular", entries, page, n -> players(admin, n),
                menu -> menu.set(49, Menu.item(Material.OAK_DOOR, "<red>Yonetici menusu"), c -> menus.admin(admin)));
    }

    private void detail(Player admin, UUID id) {
        Player target = Bukkit.getPlayer(id);
        if (target == null || !admin.hasPermission("zenciigui.admin")) {
            players(admin, 0);
            return;
        }
        String name = target.getName();
        Menu menu = new Menu("<red><bold>" + name, 6);
        var max = target.getAttribute(Attribute.MAX_HEALTH);
        var at = target.getLocation();
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        head.editMeta(SkullMeta.class, meta -> meta.setOwningPlayer(target));
        menu.set(13, Menu.item(head, "<yellow><bold>" + name, List.of(
                "<gray>Can: <white>" + Math.round(target.getHealth()) + "/" + Math.round(max == null ? 20 : max.getValue()),
                "<gray>Aclik: <white>" + target.getFoodLevel() + "/20",
                "<gray>Seviye: <white>" + target.getLevel(),
                "<gray>Oyun modu: <white>" + target.getGameMode(),
                "<gray>Dunya: <white>" + at.getWorld().getName(),
                "<gray>Konum: <white>" + at.getBlockX() + " " + at.getBlockY() + " " + at.getBlockZ(),
                "<gray>Ping: <white>" + target.getPing() + " ms",
                "<gray>Oynama: <white>" + target.getStatistic(Statistic.PLAY_ONE_MINUTE) / 72000 + " saat",
                "<gray>Oldurme: <white>" + target.getStatistic(Statistic.PLAYER_KILLS),
                "<gray>Olum: <white>" + target.getStatistic(Statistic.DEATHS),
                "<gray>Ev sayisi: <white>" + plugin.provider().homes(target).size())), null);
        action(menu, admin, 20, Material.CHEST, "<gold>Envanterine bak", "invsee " + name);
        action(menu, admin, 21, Material.ENDER_CHEST, "<light_purple>Ender sandigina bak",
                essentials() != null ? "ecsee " + name : "enderchest " + name);
        action(menu, admin, 23, Material.ENDER_PEARL, "<aqua>Yanima cek", "tphere " + name);
        action(menu, admin, 24, Material.GOLDEN_APPLE, "<red>Iyilestir", "heal " + name);
        action(menu, admin, 30, Material.BARRIER, "<red>10 dakika sustur", "mute " + name + " 10");
        action(menu, admin, 32, Material.LIME_DYE, "<green>Susturmayi kaldir", "unmute " + name);

        // Zirh ve eldeki esyalarin kopyasi (sadece goruntu)
        var inventory = target.getInventory();
        ItemStack[] worn = {inventory.getHelmet(), inventory.getChestplate(), inventory.getLeggings(),
                inventory.getBoots(), inventory.getItemInMainHand(), inventory.getItemInOffHand()};
        int[] slots = {38, 39, 40, 41, 42, 43};
        String[] labels = {"Kask yok", "Gogusluk yok", "Pantolon yok", "Bot yok", "Elinde esya yok", "Sol el bos"};
        for (int i = 0; i < worn.length; i++) {
            ItemStack item = worn[i] == null || worn[i].getType().isAir()
                    ? Menu.item(Material.LIGHT_GRAY_STAINED_GLASS_PANE, "<gray>" + labels[i]) : worn[i].clone();
            menu.set(slots[i], item, null);
        }
        menu.set(48, Menu.item(Material.SUNFLOWER, "<yellow>Yenile"), c -> detail(admin, id));
        menu.set(49, Menu.item(Material.OAK_DOOR, "<red>Oyuncu listesi"), c -> players(admin, 0));
        menus.show(admin, menu);
    }

    private void action(Menu menu, Player admin, int slot, Material material, String name, String command) {
        menu.set(slot, Menu.item(material, name, "<dark_gray>/" + command), c -> menus.run(admin, command));
    }
}
