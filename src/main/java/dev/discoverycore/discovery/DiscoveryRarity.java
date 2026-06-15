package dev.discoverycore.discovery;

public enum DiscoveryRarity {

    // Standard Tiers
    COMMON(false, false, false, false),
    RARE(true, false, false, false),
    EPIC(false, true, false, false),
    LEGENDARY(false, true, true, false),
    MYTHIC(false, true, true, true),
    DIVINE(false, true, true, true),
    ANCIENT(false, true, true, true),

    // Hidden Tiers
    SECRET(false, false, false, false),
    HIDDEN(true, false, false, false),
    FORGOTTEN(false, true, false, false),
    LEGENDARY_SECRET(false, true, true, false);

    private final boolean actionBar;
    private final boolean chatBroadcast;
    private final boolean playSound;
    private final boolean playFirework;

    DiscoveryRarity(boolean actionBar, boolean chatBroadcast, boolean playSound, boolean playFirework) {
        this.actionBar = actionBar;
        this.chatBroadcast = chatBroadcast;
        this.playSound = playSound;
        this.playFirework = playFirework;
    }

    public boolean hasActionBar() { return actionBar; }
    public boolean hasChatBroadcast() { return chatBroadcast; }
    public boolean hasSound() { return playSound; }
    public boolean hasFirework() { return playFirework; }

    public static DiscoveryRarity fromString(String name) {
        if (name == null) return COMMON;
        try {
            return valueOf(name.toUpperCase());
        } catch (IllegalArgumentException e) {
            return COMMON;
        }
    }
}
