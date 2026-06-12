package dev.discoverycore.hooks;

import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * EssentialsX hook — currently used for optional nickname lookups.
 *
 * <p>Economy balance is provided via Vault (preferred).
 * Essentials is included here for future extension.
 */
public final class EssentialsHook {

    private final Object essentials; // com.earth2me.essentials.Essentials

    public EssentialsHook(@NotNull JavaPlugin plugin) {
        essentials = plugin.getServer().getPluginManager().getPlugin("Essentials");
    }

    public boolean isReady() { return essentials != null; }

    /** Returns the Essentials API object for direct use if needed. */
    @Nullable
    public Object getEssentials() { return essentials; }
}
