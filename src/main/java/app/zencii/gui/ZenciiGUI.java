package app.zencii.gui;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Locale;
import java.util.Map;

public final class ZenciiGUI extends JavaPlugin implements Listener {

    private static final Map<String, String> CAPTURE = Map.of(
            "/homes", "evler", "/evler", "evler",
            "/warps", "warplar", "/warp", "warplar",
            "/tpa", "tpa", "/kit", "kitler",
            "/rtp", "rtp", "/rastgele", "rtp");

    private Menus menus;
    private Provider provider;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        provider = new Provider(this);
        menus = new Menus(this);
        getServer().getPluginManager().registerEvents(this, this);
    }

    @Override
    public void onDisable() {
        // Kapanista acik menulerden esya alinamasin
        for (Player player : getServer().getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof Menu) player.closeInventory();
        }
    }

    public Provider provider() {
        return provider;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String name = command.getName().toLowerCase(Locale.ROOT);
        if (name.equals("zguireload")) {
            reloadConfig();
            sender.sendMessage("ZenciiGUI ayarlari yenilendi.");
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Bu komut sadece oyuncular icin.");
            return true;
        }
        menus.open(player, switch (name) {
            case "evgui" -> "evler";
            case "warpgui" -> "warplar";
            case "tpagui" -> "tpa";
            case "kitgui" -> "kitler";
            case "paragui" -> "para";
            case "rtpgui" -> "rtp";
            default -> "ana";
        });
        return true;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPreprocess(PlayerCommandPreprocessEvent event) {
        if (!getConfig().getBoolean("komutlari-yakala", true)) return;
        String menu = CAPTURE.get(event.getMessage().trim().toLowerCase(Locale.ROOT));
        if (menu == null || !event.getPlayer().hasPermission("zenciigui.use")) return;
        event.setCancelled(true);
        menus.open(event.getPlayer(), menu);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSwap(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        if (!getConfig().getBoolean("kisayol-egil-f", true) || !player.isSneaking()
                || !player.hasPermission("zenciigui.use")) return;
        event.setCancelled(true);
        menus.main(player);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Menu menu)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;
        if (!event.isLeftClick() && !event.isRightClick()) return;
        int slot = event.getSlot();
        var type = event.getClick();
        // Envanter islemleri tiklama olayinin disinda yapilmali
        getServer().getScheduler().runTask(this, () -> {
            if (player.isOnline() && player.getOpenInventory().getTopInventory().getHolder() == menu) {
                menu.click(slot, type);
            }
        });
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Menu) event.setCancelled(true);
    }
}
