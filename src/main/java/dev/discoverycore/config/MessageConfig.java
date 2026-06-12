package dev.discoverycore.config;

import org.bukkit.configuration.file.FileConfiguration;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Wrapper around {@code messages.yml}.
 *
 * <p>All values are pre-loaded. Supports {@code {placeholder}} substitution.
 */
public final class MessageConfig {

    private String prefix;
    private final Map<String, String>       strings = new HashMap<>();
    private final Map<String, List<String>> lists   = new HashMap<>();

    public void reload(@NotNull FileConfiguration cfg) {
        prefix = cfg.getString("prefix", "<gray>[DiscoveryCore]</gray> ");

        // Flatten all string keys
        loadSection(cfg, "discovery");
        loadSection(cfg, "halloffame");
        loadSection(cfg, "command");
        loadSection(cfg, "gui");
    }

    private void loadSection(FileConfiguration cfg, String section) {
        org.bukkit.configuration.ConfigurationSection cs = cfg.getConfigurationSection(section);
        if (cs == null) return;
        flattenSection(section, cs);
    }

    private void flattenSection(String prefix, org.bukkit.configuration.ConfigurationSection section) {
        for (String key : section.getKeys(false)) {
            String fullKey = prefix + "." + key;
            if (section.isConfigurationSection(key)) {
                flattenSection(fullKey, section.getConfigurationSection(key));
            } else if (section.isList(key)) {
                lists.put(fullKey, section.getStringList(key));
            } else {
                strings.put(fullKey, section.getString(key, ""));
            }
        }
    }

    // ─── Accessors ────────────────────────────────────────────────────────────

    @NotNull
    public String getPrefix() { return prefix; }

    /**
     * Returns the raw MiniMessage string for the given key, with optional placeholder substitution.
     * Placeholders are provided as alternating key-value pairs: {@code "player", "Alex", "value", "100"}.
     *
     * @param key  dot-separated key (e.g. "command.reload-success")
     * @param args alternating placeholder name and replacement value pairs
     * @return resolved string (with {prefix} injected automatically)
     */
    @NotNull
    public String get(@NotNull String key, String... args) {
        String raw = strings.getOrDefault(key, "<red>Missing message: " + key + "</red>");
        raw = raw.replace("{prefix}", prefix);
        for (int i = 0; i + 1 < args.length; i += 2) {
            raw = raw.replace("{" + args[i] + "}", args[i + 1]);
        }
        return raw;
    }

    /** Returns a list value (e.g. for item lore), with placeholder substitution per line. */
    @NotNull
    public List<String> getList(@NotNull String key, String... args) {
        List<String> raw = lists.getOrDefault(key, List.of());
        return raw.stream().map(line -> {
            for (int i = 0; i + 1 < args.length; i += 2) {
                line = line.replace("{" + args[i] + "}", args[i + 1]);
            }
            return line;
        }).toList();
    }

    /** Check if a key exists in the loaded config. */
    public boolean has(@NotNull String key) {
        return strings.containsKey(key) || lists.containsKey(key);
    }
}
