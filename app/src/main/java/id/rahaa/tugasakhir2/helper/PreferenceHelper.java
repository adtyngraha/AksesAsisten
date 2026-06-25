package id.rahaa.tugasakhir2.helper;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.List;

public class PreferenceHelper {
    private static final String PREF_NAME = "akses_asisten_prefs";
    private static final String KEY_FONT_SIZE = "font_size"; // "normal", "large", "xlarge"
    private static final String KEY_HIGH_CONTRAST = "high_contrast";
    private static final String KEY_VIBRATE = "vibrate_click";
    private static final String KEY_SOS_NUMBER = "sos_number";
    private static final String KEY_SOS_MESSAGE = "sos_message";
    private static final String KEY_REMINDERS = "reminders_list";
    private static final String KEY_QUICK_PHRASES = "quick_phrases_list";

    private final SharedPreferences prefs;

    public PreferenceHelper(Context context) {
        this.prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public String getFontSize() {
        return prefs.getString(KEY_FONT_SIZE, "normal");
    }

    public void setFontSize(String size) {
        prefs.edit().putString(KEY_FONT_SIZE, size).apply();
    }

    public boolean isHighContrast() {
        return prefs.getBoolean(KEY_HIGH_CONTRAST, false);
    }

    public void setHighContrast(boolean enabled) {
        prefs.edit().putBoolean(KEY_HIGH_CONTRAST, enabled).apply();
    }

    public boolean isVibrateEnabled() {
        return prefs.getBoolean(KEY_VIBRATE, true);
    }

    public void setVibrateEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_VIBRATE, enabled).apply();
    }

    public String getSosNumber() {
        return prefs.getString(KEY_SOS_NUMBER, "");
    }

    public void setSosNumber(String number) {
        prefs.edit().putString(KEY_SOS_NUMBER, number).apply();
    }

    public String getSosMessage() {
        return prefs.getString(KEY_SOS_MESSAGE, "BANTUAN! Saya dalam kondisi darurat dan membutuhkan pertolongan segera.");
    }

    public void setSosMessage(String message) {
        prefs.edit().putString(KEY_SOS_MESSAGE, message).apply();
    }

    // Class representation of Reminder
    public static class ReminderItem {
        public int id;
        public String task;
        public String time; // "HH:mm"
        public boolean isActive;

        public ReminderItem(int id, String task, String time, boolean isActive) {
            this.id = id;
            this.task = task;
            this.time = time;
            this.isActive = isActive;
        }
    }

    public List<ReminderItem> getReminders() {
        List<ReminderItem> list = new ArrayList<>();
        String raw = prefs.getString(KEY_REMINDERS, "");
        if (raw.isEmpty()) return list;

        String[] items = raw.split("\n");
        for (String item : items) {
            String[] parts = item.split(";");
            if (parts.length >= 4) {
                try {
                    int id = Integer.parseInt(parts[0]);
                    String task = parts[1];
                    String time = parts[2];
                    boolean active = parts[3].equals("1");
                    list.add(new ReminderItem(id, task, time, active));
                } catch (Exception ignored) {}
            }
        }
        return list;
    }

    public void saveReminders(List<ReminderItem> list) {
        StringBuilder sb = new StringBuilder();
        for (ReminderItem item : list) {
            sb.append(item.id).append(";")
              .append(item.task).append(";")
              .append(item.time).append(";")
              .append(item.isActive ? "1" : "0")
              .append("\n");
        }
        prefs.edit().putString(KEY_REMINDERS, sb.toString().trim()).apply();
    }

    // Class representation of Quick Phrase
    public static class QuickPhraseItem {
        public String text;
        public String label;
        public String colorHex;
        public boolean isCustom;

        public QuickPhraseItem(String text, String label, String colorHex, boolean isCustom) {
            this.text = text;
            this.label = label;
            this.colorHex = colorHex;
            this.isCustom = isCustom;
        }
    }

    public List<QuickPhraseItem> getQuickPhrases() {
        List<QuickPhraseItem> list = new ArrayList<>();
        String raw = prefs.getString(KEY_QUICK_PHRASES, "");
        if (raw.isEmpty()) {
            // Default quick phrases
            list.add(new QuickPhraseItem("Saya butuh bantuan segera!", "Saya Butuh Bantuan!", "#D32F2F", false));
            list.add(new QuickPhraseItem("Terima kasih banyak.", "Terima Kasih", "#388E3C", false));
            list.add(new QuickPhraseItem("Tolong ambilkan saya air minum.", "Minta Air Minum", "#1976D2", false));
            list.add(new QuickPhraseItem("Maaf, di mana letak toilet terdekat?", "Di mana Toilet?", "#F57C00", false));
            return list;
        }

        String[] items = raw.split("\n");
        for (String item : items) {
            String[] parts = item.split(";");
            if (parts.length >= 4) {
                try {
                    String text = parts[0];
                    String label = parts[1];
                    String color = parts[2];
                    boolean custom = parts[3].equals("1");
                    list.add(new QuickPhraseItem(text, label, color, custom));
                } catch (Exception ignored) {}
            }
        }
        return list;
    }

    public void saveQuickPhrases(List<QuickPhraseItem> list) {
        StringBuilder sb = new StringBuilder();
        for (QuickPhraseItem item : list) {
            String textClean = item.text.replace(";", " ").replace("\n", " ");
            String labelClean = item.label.replace(";", " ").replace("\n", " ");
            sb.append(textClean).append(";")
              .append(labelClean).append(";")
              .append(item.colorHex).append(";")
              .append(item.isCustom ? "1" : "0")
              .append("\n");
        }
        prefs.edit().putString(KEY_QUICK_PHRASES, sb.toString().trim()).apply();
    }
}
