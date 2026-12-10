package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

public class LocalModConfig {

    private static final String PREFS_NAME = "local_ios_mod_prefs";
    private static final String KEY_STARS = "stars_balance";
    private static final String KEY_TON = "ton_balance";
    private static final String KEY_IOS_UI = "ios_ui_enabled";
    private static final String KEY_ITEMS = "gifts_and_nft_list";

    public static class ModItem {
        public String title;
        public String type;   // "GIFT" или "NFT"
        public String rarity; // например "Rare", "Epic", "Unique"

        public ModItem(String title, String type, String rarity) {
            this.title = title;
            this.type = type;
            this.rarity = rarity;
        }
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static long getStarsBalance() {
        return prefs().getLong(KEY_STARS, 2500L);
    }

    public static void setStarsBalance(long value) {
        prefs().edit().putLong(KEY_STARS, Math.max(0L, value)).apply();
    }

    public static void spendStars(long amount) {
        setStarsBalance(getStarsBalance() - Math.max(0L, amount));
    }

    public static double getTonBalance() {
        String raw = prefs().getString(KEY_TON, "50.0");
        try {
            return Math.max(0.0, Double.parseDouble(raw));
        } catch (Exception e) {
            return 50.0;
        }
    }

    public static void setTonBalance(double value) {
        prefs().edit().putString(KEY_TON, String.valueOf(Math.max(0.0, value))).apply();
    }

    public static boolean spendTon(double amount) {
        double current = getTonBalance();
        if (amount <= 0.0) return false;
        if (current < amount) return false;
        setTonBalance(current - amount);
        return true;
    }

    public static boolean isIosUiEnabled() {
        return prefs().getBoolean(KEY_IOS_UI, true);
    }

    public static void setIosUiEnabled(boolean enabled) {
        prefs().edit().putBoolean(KEY_IOS_UI, enabled).apply();
    }

    public static List<ModItem> getItems() {
        String defaultRaw = "Golden Star|GIFT|Rare;;Telegram Cap|NFT|Epic;;Heart Box|GIFT|Common;;Plush Pepe|NFT|Unique";
        String raw = prefs().getString(KEY_ITEMS, defaultRaw);
        List<ModItem> result = new ArrayList<>();
        if (raw == null || raw.trim().isEmpty()) {
            return result;
        }
        String[] entries = raw.split(";;");
        for (String entry : entries) {
            String[] parts = entry.split("\\|");
            if (parts.length >= 2) {
                String title = parts[0].trim();
                String type = parts[1].trim();
                String rarity = parts.length >= 3 ? parts[2].trim() : "Common";
                if (!title.isEmpty()) {
                    result.add(new ModItem(title, type, rarity));
                }
            }
        }
        return result;
    }

    public static void saveItems(List<ModItem> items) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            ModItem item = items.get(i);
            if (i > 0) sb.append(";;");
            sb.append(item.title.replace("|", "").replace(";", ""))
              .append("|")
              .append(item.type.replace("|", "").replace(";", ""))
              .append("|")
              .append(item.rarity.replace("|", "").replace(";", ""));
        }
        prefs().edit().putString(KEY_ITEMS, sb.toString()).apply();
    }

    public static void addItem(String title, String type, String rarity) {
        List<ModItem> list = getItems();
        list.add(new ModItem(title, type, rarity));
        saveItems(list);
    }

    public static boolean removeItemByIndex(int index) {
        List<ModItem> list = getItems();
        if (index < 0 || index >= list.size()) {
            return false;
        }
        list.remove(index);
        saveItems(list);
        return true;
    }
}
