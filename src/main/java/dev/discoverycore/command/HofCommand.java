package dev.discoverycore.command;

import dev.discoverycore.DiscoveryCorePlugin;
import dev.discoverycore.config.MessageConfig;
import dev.discoverycore.gui.MainMenuGUI;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class HofCommand implements CommandExecutor, TabCompleter {

    private final DiscoveryCorePlugin plugin;
    private final MessageConfig messages;
    private final MainMenuGUI mainMenuGUI;

    public HofCommand(
            @NotNull DiscoveryCorePlugin plugin,
            @NotNull MessageConfig messages,
            @NotNull MainMenuGUI mainMenuGUI) {
        this.plugin = plugin;
        this.messages = messages;
        this.mainMenuGUI = mainMenuGUI;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("discoverycore.use")) {
            sender.sendMessage(messages.get("general.no-permission"));
            return true;
        }

        if (args.length == 0) {
            if (!(sender instanceof Player p)) {
                sender.sendMessage("This command is for players. Use /hof reload from console.");
                return true;
            }
            if (p.hasPermission("discoverycore.player.gui")) {
                // Open HofMenuGUI directly instead of MainMenuGUI
                if (mainMenuGUI.getHofMenuGUI() != null) {
                    mainMenuGUI.getHofMenuGUI().open(p);
                } else {
                    p.sendMessage("§cHall of Fame GUI is currently unavailable.");
                }
            } else {
                sender.sendMessage(messages.get("general.no-permission"));
            }
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "reload" -> {
                if (!sender.hasPermission("discoverycore.admin.reload")) {
                    sender.sendMessage(messages.get("general.no-permission"));
                    return true;
                }
                plugin.reload();
                sender.sendMessage(messages.get("general.reloaded"));
            }
            case "refresh" -> {
                if (!sender.hasPermission("discoverycore.admin.hof.refresh")) {
                    sender.sendMessage(messages.get("general.no-permission"));
                    return true;
                }
                plugin.getHofManager().forceRefreshAll();
                sender.sendMessage("§a[DiscoveryCore] All Museum Halls have been forcefully refreshed.");
            }
            default -> {
                sender.sendMessage(messages.get("general.unknown-subcommand"));
            }
        }
        return true;
    }

    @Nullable
    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String label, @NotNull String[] args) {
        List<String> comps = new ArrayList<>();
        if (args.length == 1) {
            if (sender.hasPermission("discoverycore.admin.reload")) comps.add("reload");
            if (sender.hasPermission("discoverycore.admin.hof.refresh")) comps.add("refresh");
        }
        return comps;
    }
}
