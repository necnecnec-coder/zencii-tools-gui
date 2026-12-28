package app.zencii.gui;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.logging.Level;

/**
 * Ev, warp ve kit listelerini ZenciiEssentials veya EssentialsX'ten okur.
 * Reflection kullanildigi icin ikisine de derleme bagimliligi yoktur.
 */
public final class Provider {

    private final ZenciiGUI plugin;

    Provider(ZenciiGUI plugin) {
        this.plugin = plugin;
    }

    private static Plugin find(String name) {
        Plugin found = Bukkit.getPluginManager().getPlugin(name);
        return found != null && found.isEnabled() ? found : null;
    }

    private static Object call(Object target, String method) throws ReflectiveOperationException {
        return target.getClass().getMethod(method).invoke(target);
    }

    private static List<String> strings(Object value) {
        List<String> result = new ArrayList<>();
        if (value instanceof Collection<?> collection) collection.forEach(o -> result.add(String.valueOf(o)));
        result.sort(String.CASE_INSENSITIVE_ORDER);
        return result;
    }

    private List<String> zenciiKeys(Plugin zencii, String path) throws ReflectiveOperationException {
        Object data = call(zencii, "data");
        return strings(data.getClass().getMethod("keys", String.class).invoke(data, path));
    }

    public List<String> homes(Player player) {
        try {
            Plugin zencii = find("ZenciiEssentials");
            if (zencii != null) return zenciiKeys(zencii, "home." + player.getUniqueId());
            Plugin essentials = find("Essentials");
            if (essentials != null) {
                Object user = essentials.getClass().getMethod("getUser", Player.class).invoke(essentials, player);
                return strings(call(user, "getHomes"));
            }
        } catch (ReflectiveOperationException e) {
            plugin.getLogger().log(Level.WARNING, "Ev listesi okunamadi", e);
        }
        return List.of();
    }

    public List<String> warps() {
        try {
            Plugin zencii = find("ZenciiEssentials");
            if (zencii != null) return zenciiKeys(zencii, "warp");
            Plugin essentials = find("Essentials");
            if (essentials != null) return strings(call(call(essentials, "getWarps"), "getList"));
        } catch (ReflectiveOperationException e) {
            plugin.getLogger().log(Level.WARNING, "Warp listesi okunamadi", e);
        }
        return List.of();
    }

    public List<String> kits() {
        Plugin zencii = find("ZenciiEssentials");
        ConfigurationSection section = null;
        if (zencii != null) {
            section = zencii.getConfig().getConfigurationSection("kitler");
        } else {
            Plugin essentials = find("Essentials");
            if (essentials != null) {
                var file = new java.io.File(essentials.getDataFolder(), "kits.yml");
                section = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(file)
                        .getConfigurationSection("kits");
            }
        }
        return section == null ? List.of() : new ArrayList<>(section.getKeys(false));
    }
}
