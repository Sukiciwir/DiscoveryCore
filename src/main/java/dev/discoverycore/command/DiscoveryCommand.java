package dev.discoverycore.command;

import dev.discoverycore.config.MessageConfig;
import dev.discoverycore.discovery.DiscoveryEntry;
import dev.discoverycore.discovery.DiscoveryManager;
import dev.discoverycore.gui.MainMenuGUI;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.*;

/**
 * Handles {@code /discovery} and its subcommands.
 *
 * <pre>
 * /discovery                              → Open main GUI (player only)
 * /discovery reload                       → Reload config (admin)
 * /discovery force [type] [player] [obj]  → Force-record a discovery (admin)
 * /discovery info [type]                  → Show who holds a discovery
 * /discovery export                       → Export all to YAML (admin)
 * </pre>
 */
public final class DiscoveryCommand implements CommandExecutor, TabCompleter {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    private final JavaPlugin       plugin;
    private final MessageConfig    messages;
    private final DiscoveryManager discoveryManager;
    private final MainMenuGUI      mainMenuGUI;

    public DiscoveryCommand(
            @NotNull JavaPlugin plugin,
            @NotNull MessageConfig messages,
            @NotNull DiscoveryManager discoveryManager,
            @NotNull MainMenuGUI mainMenuGUI) {
        this.plugin           = plugin;
        this.messages         = messages;
        this.discoveryManager = discoveryManager;
        this.mainMenuGUI      = mainMenuGUI;
    }

    // ─── Execution ────────────────────────────────────────────────────────────

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {

        if (args.length == 0) {
            // Open GUI
            if (!(sender instanceof Player player)) {
                sender.sendMessage(MM.deserialize(messages.get("command.player-only")));
                return true;
            }
            if (!player.hasPermission("discoverycore.player.gui")) {
                player.sendMessage(MM.deserialize(messages.get("command.no-permission")));
                return true;
            }
            mainMenuGUI.open(player);
            return true;
        }

        return switch (args[0].toLowerCase()) {
            case "reload"   -> handleReload(sender);
            case "force"    -> handleForce(sender, args);
            case "info"     -> handleInfo(sender, args);
            case "export"   -> handleExport(sender);
            default -> {
                sender.sendMessage(MM.deserialize(messages.get("command.usage-discovery")));
                yield true;
            }
        };
    }

    // ─── Subcommands ──────────────────────────────────────────────────────────

    private boolean handleReload(@NotNull CommandSender sender) {
        if (!sender.hasPermission("discoverycore.admin.reload")) {
            sender.sendMessage(MM.deserialize(messages.get("command.no-permission")));
            return true;
        }
        // Trigger plugin reload via the main class
        if (plugin instanceof dev.discoverycore.DiscoveryCorePlugin dc) {
            dc.reload();
        }
        sender.sendMessage(MM.deserialize(messages.get("command.reload-success")));
        return true;
    }

    private boolean handleForce(@NotNull CommandSender sender, @NotNull String[] args) {
        if (!sender.hasPermission("discoverycore.admin.force")) {
            sender.sendMessage(MM.deserialize(messages.get("command.no-permission")));
            return true;
        }
        if (args.length < 3) {
            sender.sendMessage(MM.deserialize(messages.get("command.usage-discovery")));
            return true;
        }

        String   typeKey     = args[1].toUpperCase();
        String   playerName  = args[2];
        String   object      = args.length >= 4 ? String.join(" ", Arrays.copyOfRange(args, 3, args.length)) : typeKey;

        @SuppressWarnings("deprecation")
        OfflinePlayer op = Bukkit.getOfflinePlayer(playerName);
        if (!op.hasPlayedBefore() && !op.isOnline()) {
            sender.sendMessage(MM.deserialize("<red>Player '" + playerName + "' not found.</red>"));
            return true;
        }

        Optional<DiscoveryEntry> result = discoveryManager.builder(typeKey)
                .player(op.getUniqueId(), playerName)
                .category(dev.discoverycore.discovery.DiscoveryCategory.CUSTOM)
                .object(object)
                .record();

        if (result.isPresent()) {
            sender.sendMessage(MM.deserialize(messages.get("command.discovery-force-success",
                    "type", typeKey, "player", playerName)));
        } else {
            sender.sendMessage(MM.deserialize(messages.get("command.discovery-force-already",
                    "type", typeKey)));
        }
        return true;
    }

    private boolean handleInfo(@NotNull CommandSender sender, @NotNull String[] args) {
        if (!sender.hasPermission("discoverycore.player.info")) {
            sender.sendMessage(MM.deserialize(messages.get("command.no-permission")));
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(MM.deserialize(messages.get("command.usage-discovery")));
            return true;
        }

        String typeKey = args[1].toUpperCase();
        DiscoveryEntry entry = discoveryManager.getDiscovery(typeKey);
        if (entry == null) {
            sender.sendMessage(MM.deserialize(messages.get("command.discovery-info-none")));
            return true;
        }
        sender.sendMessage(MM.deserialize(messages.get("command.discovery-info-header", "type", typeKey)));
        sender.sendMessage(MM.deserialize(messages.get("command.discovery-info-holder", "player", entry.getPlayerName())));
        sender.sendMessage(MM.deserialize(messages.get("command.discovery-info-date", "date", entry.getFormattedDate())));
        return true;
    }

    private boolean handleExport(@NotNull CommandSender sender) {
        if (!sender.hasPermission("discoverycore.admin.export")) {
            sender.sendMessage(MM.deserialize(messages.get("command.no-permission")));
            return true;
        }

        // Run async
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                File exportFile = new File(plugin.getDataFolder(), "data/discoveries_export.yml");
                org.bukkit.configuration.file.YamlConfiguration yml = new org.bukkit.configuration.file.YamlConfiguration();
                List<DiscoveryEntry> all = discoveryManager.getAllDiscoveries();
                for (DiscoveryEntry e : all) {
                    String path = "discoveries." + e.getTypeKey();
                    yml.set(path + ".player",    e.getPlayerName());
                    yml.set(path + ".category",  e.getCategory().getId());
                    yml.set(path + ".object",    e.getDiscoveryObject());
                    yml.set(path + ".date",      e.getFormattedDate());
                    yml.set(path + ".timestamp", e.getTimestamp());
                }
                yml.save(exportFile);
                Bukkit.getScheduler().runTask(plugin, () ->
                        sender.sendMessage(MM.deserialize(messages.get("command.export-success"))));
            } catch (IOException ex) {
                plugin.getLogger().severe("Export failed: " + ex.getMessage());
                Bukkit.getScheduler().runTask(plugin, () ->
                        sender.sendMessage(MM.deserialize(messages.get("command.export-fail"))));
            }
        });
        return true;
    }

    // ─── Tab Completion ───────────────────────────────────────────────────────

    @Override
    @Nullable
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                       @NotNull String label, @NotNull String[] args) {
        if (args.length == 1) {
            return filter(List.of("reload", "force", "info", "export"), args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("info")) {
            return filter(discoveryManager.getAllDiscoveries().stream()
                    .map(DiscoveryEntry::getTypeKey).toList(), args[1]);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("force")) {
            return null; // player names — Bukkit handles
        }
        return List.of();
    }

    private List<String> filter(List<String> options, String prefix) {
        String p = prefix.toLowerCase();
        return options.stream().filter(s -> s.toLowerCase().startsWith(p)).toList();
    }
}
