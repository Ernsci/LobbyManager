package com.eren.lobbymanager.util;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.util.LinkedHashMap;
import java.util.Map;

public final class BannerArt {

    private static final Map<Character, String[]> FONT = new LinkedHashMap<>();

    static {
        put('A', "111", "101", "111", "101", "101");
        put('B', "110", "101", "110", "101", "110");
        put('C', "011", "100", "100", "100", "011");
        put('D', "110", "101", "101", "101", "110");
        put('E', "111", "100", "110", "100", "111");
        put('F', "111", "100", "110", "100", "100");
        put('G', "011", "100", "101", "101", "011");
        put('H', "101", "101", "111", "101", "101");
        put('I', "011", "010", "010", "010", "011");
        put('J', "001", "001", "001", "101", "010");
        put('K', "101", "101", "110", "101", "101");
        put('L', "100", "100", "100", "100", "111");
        put('M', "101", "111", "101", "101", "101");
        put('N', "101", "111", "111", "101", "101");
        put('O', "111", "101", "101", "101", "111");
        put('P', "110", "101", "110", "100", "100");
        put('Q', "111", "101", "101", "110", "011");
        put('R', "110", "101", "110", "101", "101");
        put('S', "011", "100", "010", "001", "110");
        put('T', "111", "010", "010", "010", "010");
        put('U', "101", "101", "101", "101", "111");
        put('V', "101", "101", "101", "101", "010");
        put('W', "101", "101", "101", "111", "101");
        put('X', "101", "101", "010", "101", "101");
        put('Y', "101", "101", "010", "010", "010");
        put('Z', "111", "001", "010", "100", "111");
        put('0', "111", "101", "101", "101", "111");
        put('1', "010", "110", "010", "010", "111");
        put('2', "111", "001", "111", "100", "111");
        put('3', "111", "001", "111", "001", "111");
        put('4', "101", "101", "111", "001", "001");
        put('5', "111", "100", "111", "001", "111");
        put('6', "111", "100", "111", "101", "111");
        put('7', "111", "001", "001", "001", "001");
        put('8', "111", "101", "111", "101", "111");
        put('9', "111", "101", "111", "001", "111");
        put(' ', "0", "0", "0", "0", "0");
    }

    private BannerArt() {
    }

    public static void print(Plugin plugin, char block) {
        String reset = "\u001B[0m";
        String primary = "\u001B[38;5;220m";
        String accent = "\u001B[38;5;214m";

        String[] lines = render(plugin.getPluginMeta().getName());
        String version = plugin.getPluginMeta().getVersion();
        String credit = "By: AzStudio - " + plugin.getPluginMeta().getName() + " - V " + version;

        for (int row = 0; row < 5; row++) {
            String text = lines[row].replace('#', block);
            String line = "  " + text;
            String colored = (row % 2 == 0 ? primary : accent) + line + reset;
            Bukkit.getConsoleSender().sendMessage(colored);
        }
        Bukkit.getConsoleSender().sendMessage("  " + credit);
    }

    private static String[] render(String text) {
        String upper = text.toUpperCase();
        String[] out = {"", "", "", "", ""};
        for (int i = 0; i < upper.length(); i++) {
            char ch = upper.charAt(i);
            String[] glyph = FONT.getOrDefault(ch, FONT.get(' '));
            for (int row = 0; row < 5; row++) {
                if (!out[row].isEmpty()) out[row] += "  ";
                out[row] += glyph[row].replace('1', '#').replace('0', ' ');
            }
        }
        return out;
    }

    private static void put(char key, String... rows) {
        FONT.put(key, rows);
    }
}
