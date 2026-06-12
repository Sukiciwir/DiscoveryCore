package dev.discoverycore.hooks;

import dev.discoverycore.halloffame.HofCategory;
import dev.discoverycore.halloffame.HofDataProvider;
import dev.discoverycore.halloffame.HofEntry;
import dev.discoverycore.halloffame.HofManager;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.math.BigDecimal;

/**
 * BankPlus integration (reflection-based).
 * Provides the {@code ECONOMY_BANK} leaderboard.
 */
public final class BankPlusHook implements HofDataProvider {

    public BankPlusHook(@NotNull JavaPlugin plugin, @NotNull HofManager hofManager) {
        hofManager.registerProvider(HofCategory.ECONOMY_BANK, this);
    }

    @Override @NotNull public String getCategoryId() { return HofCategory.ECONOMY_BANK.name(); }

    @Override @NotNull
    public List<HofEntry> fetchTop(int limit) {
        List<HofEntry> entries = new ArrayList<>();
        long now = System.currentTimeMillis();

        try {
            // com.etshiNx.bankplus.BankPlus → getInstance() → getBankManager() → getBankBalance(UUID)
            Class<?> bp      = Class.forName("com.etshiNx.bankplus.BankPlus");
            Method   getInst = bp.getMethod("getInstance");
            Object   inst    = getInst.invoke(null);
            Method   getBM   = inst.getClass().getMethod("getBankManager");
            Object   bm      = getBM.invoke(inst);
            Method   getBal  = bm.getClass().getMethod("getBankBalance", java.util.UUID.class);

            for (OfflinePlayer op : Bukkit.getOfflinePlayers()) {
                try {
                    Object bal = getBal.invoke(bm, op.getUniqueId());
                    double v = 0;
                    if (bal instanceof BigDecimal bd) v = bd.doubleValue();
                    else if (bal instanceof Number n) v = n.doubleValue();
                    if (v <= 0) continue;
                    String name = op.getName() != null ? op.getName() : op.getUniqueId().toString();
                    entries.add(new HofEntry(0, op.getUniqueId(), name, v,
                            String.format("$%.2f", v), now));
                } catch (Throwable ignored) {}
            }
        } catch (Throwable ignored) {}

        entries.sort(Comparator.comparingDouble(HofEntry::getValue).reversed());
        if (entries.size() > limit) entries = entries.subList(0, limit);
        for (int i = 0; i < entries.size(); i++) entries.get(i).setRank(i + 1);
        return entries;
    }
}
