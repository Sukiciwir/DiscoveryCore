package dev.discoverycore.command;

import dev.discoverycore.config.MessageConfig;
import dev.discoverycore.gui.HofMenuGUI;
import dev.discoverycore.gui.MainMenuGUI;
import dev.discoverycore.halloffame.HofCategory;
import dev.discoverycore.halloffame.HofEntry;
import dev.discoverycore.halloffame.HofLeaderboard;
import dev.discoverycore.halloffame.HofManager;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Handles {@code /halloffame} (alias: {@code /hof}) and subcommands.
 *
 * <pre>
 * /hof                         → Open HoF GUI
 * /hof reload                  → Reload config
 * /hof refresh                 → Force-refresh all leaderboards
 * /hof refresh [category]      → Force-refresh one category
 * /hof reset [category]        → Clear a leaderboard
 * /hof info [category]         → Show #1 in chat
 * </pre>
 */
public final class HofCommand implements CommandExecutor, TabCompleter {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    private final JavaPlugin    plugin;
    private final MessageConfig messages;
    private final HofManager    hofManager;
    private final MainMenuGUI   mainMenuGUI;

    public HofCommand(
            @NotNull JavaPlugin plugin,
            @NotNull MessageConfig messages,
            @NotNull HofManager hofManager,
            @NotNull MainMenuGUI mainMenuGUI) {
        this.plugin      = plugin;
        this.messages    = messages;
        this.hofManager  = hofManager;
        this.mainMenuGUI = mainMenuGUI;
    }

    // ─── Execution ────────────────────────────────────────────────────────────

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {

        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(MM.deserialize(messages.get("command.player-only")));
                return true;
            }
            if (!player.hasPermission("discoverycore.player.gui")) {
                player.sendMessage(MM.deserialize(messages.get("command.no-permission")));
                return true;
            }
            // Open HoF sub-menu directly
            mainMenuGUI.getHofMenuGUI().open(player);
            return true;
        }

        return switch (args[0].toLowerCase()) {
            case "reload"  -> handleReload(sender);
            case "refresh" -> handleRefresh(sender, args);
            case "reset"   -> handleReset(sender, args);
            case "info"    -> handleInfo(sender, args);
            default -> {
                sender.sendMessage(MM.deserialize(messages.get("command.usage-hof")));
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
        if (plugin instanceof dev.discoverycore.DiscoveryCorePlugin dc) dc.reload();
        sender.sendMessage(MM.deserialize(messages.get("command.reload-success")));
        return true;
    }

    private boolean handleRefresh(@NotNull CommandSender sender, @NotNull String[] args) {
        if (!sender.hasPermission("discoverycore.admin.hof.refresh")) {
            sender.sendMessage(MM.deserialize(messages.get("command.no-permission")));
            return true;
        }

        sender.sendMessage(MM.deserialize(messages.get("command.hof-refresh-start")));

        if (args.length >= 2) {
            HofCategory cat = HofCategory.fromString(args[1]);
            if (cat == null) {
                sender.sendMessage(MM.deserialize(messages.get("command.unknown-category", "input", args[1])));
                return true;
            }
            org.bukkit.Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                hofManager.forceRefresh(cat);
                org.bukkit.Bukkit.getScheduler().runTask(plugin, () ->
                        sender.sendMessage(MM.deserialize(messages.get("command.hof-refresh-done"))));
            });
        } else {
            org.bukkit.Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                hofManager.forceRefreshAll();
                org.bukkit.Bukkit.getScheduler().runTask(plugin, () ->
                        sender.sendMessage(MM.deserialize(messages.get("command.hof-refresh-done"))));
            });
        }
        return true;
    }

    private boolean handleReset(@NotNull CommandSender sender, @NotNull String[] args) {
        if (!sender.hasPermission("discoverycore.admin.hof.reset")) {
            sender.sendMessage(MM.deserialize(messages.get("command.no-permission")));
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(MM.deserialize(messages.get("command.usage-hof")));
            return true;
        }
        HofCategory cat = HofCategory.fromString(args[1]);
        if (cat == null) {
            sender.sendMessage(MM.deserialize(messages.get("command.unknown-category", "input", args[1])));
            return true;
        }
        hofManager.reset(cat);
        sender.sendMessage(MM.deserialize(messages.get("command.hof-reset-confirm", "category", cat.name())));
        return true;
    }

    private boolean handleInfo(@NotNull CommandSender sender, @NotNull String[] args) {
        if (args.length < 2) {
            sender.sendMessage(MM.deserialize(messages.get("command.usage-hof")));
            return true;
        }
        HofCategory cat = HofCategory.fromString(args[1]);
        if (cat == null) {
            sender.sendMessage(MM.deserialize(messages.get("command.unknown-category", "input", args[1])));
            return true;
        }
        HofLeaderboard board = hofManager.getLeaderboard(cat);
        if (board == null || board.isEmpty()) {
            sender.sendMessage(MM.deserialize("<gray>No data for " + cat.name() + " yet.</gray>"));
            return true;
        }
        HofEntry top = board.getTop();
        if (top != null) {
            sender.sendMessage(MM.deserialize(
                    "<gold>[HoF]</gold> <yellow>" + cat.name() + "</yellow> #1: "
                    + "<white>" + top.getPlayerName() + "</white>"
                    + " <gray>(" + top.getFormattedValue() + ")</gray>"));
        }
        return true;
    }

    // ─── Tab Completion ───────────────────────────────────────────────────────

    @Override
    @Nullable
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                       @NotNull String label, @NotNull String[] args) {
        if (args.length == 1) {
            return filter(List.of("reload", "refresh", "reset", "info"), args[0]);
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("refresh")
                || args[0].equalsIgnoreCase("reset")
                || args[0].equalsIgnoreCase("info"))) {
            List<String> names = new ArrayList<>();
            for (HofCategory c : HofCategory.values()) names.add(c.name());
            return filter(names, args[1]);
        }
        return List.of();
    }

    private List<String> filter(List<String> options, String prefix) {
        String p = prefix.toLowerCase();
        return options.stream().filter(s -> s.toLowerCase().startsWith(p)).toList();
    }
}
