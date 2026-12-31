package com.eren.lobbymanager.gui;

import com.eren.lobbymanager.LobbyManagerPlugin;
import com.eren.lobbymanager.model.Lobby;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class MenuFactory {

    public static final String ACTION_OPEN_EDITOR = "open_editor";
    public static final String ACTION_CREATE = "create";
    public static final String ACTION_SET_LOCATION = "set_location";
    public static final String ACTION_SET_DISPLAY_NAME = "set_display_name";
    public static final String ACTION_SET_ICON = "set_icon";
    public static final String ACTION_TOGGLE_VISIBILITY = "toggle_visibility";
    public static final String ACTION_DELETE = "delete";
    public static final String ACTION_TELEPORT = "teleport";
    public static final String ACTION_BACK = "back";

    private final LobbyManagerPlugin plugin;
    private final NamespacedKey actionKey;
    private final NamespacedKey lobbyIdKey;

    public MenuFactory(LobbyManagerPlugin plugin) {
        this.plugin = plugin;
        this.actionKey = new NamespacedKey(plugin, "action");
        this.lobbyIdKey = new NamespacedKey(plugin, "lobby-id");
    }

    public Inventory buildLobbySelector(Player player) {
        LobbySelectorHolder holder = new LobbySelectorHolder();
        Inventory inventory = Bukkit.createInventory(holder, plugin.settings().selectorSize(), title(plugin.settings().lobbyTitle()));
        holder.setInventory(inventory);
        fill(inventory);

        List<Lobby> lobbies = getOrderedLobbies(player != null && player.hasPermission("lobbymanager.admin") && plugin.settings().showHiddenToAdmin());
        int slot = 10;
        for (Lobby lobby : lobbies) {
            if (slot >= inventory.getSize() - 9) {
                break;
            }
            boolean locked = player != null && player.isPermissionSet("lobbymanager.lobby." + lobby.id()) && !player.hasPermission("lobbymanager.lobby." + lobby.id()) && !player.hasPermission("lobbymanager.admin");
            String statusLine = locked ? "&cLocked for your rank" : "&7Click to teleport";
            String visibility = lobby.visible() ? "&aYes" : "&cNo";
            List<String> lore = resolveLore(plugin.settings().selectorItemLore(), lobby, statusLine, visibility);
            if (lore.isEmpty()) {
                lore = List.of(statusLine, "&8ID: &f" + lobby.id(), "&7Visible: " + visibility);
            }
            String name = resolve(plugin.settings().selectorItemNameFormat(), lobby, statusLine, visibility);
            inventory.setItem(slot, actionItem(lobby.icon(), name, lore, ACTION_TELEPORT, lobby.id()));
            slot = nextGridSlot(slot, inventory.getSize());
            if (slot == -1) {
                break;
            }
        }
        return inventory;
    }

    public Inventory buildLobbySelector() {
        return buildLobbySelector(null);
    }

    public Inventory buildAdminPanel() {
        AdminPanelHolder holder = new AdminPanelHolder();
        Inventory inventory = Bukkit.createInventory(holder, plugin.settings().adminSize(), title(plugin.settings().adminTitle()));
        holder.setInventory(inventory);
        fill(inventory);
        inventory.setItem(Math.min(49, inventory.getSize() - 5), actionItem(Material.ANVIL, "&aCreate Lobby", List.of(
            "&7Create a new named lobby",
            "&7using a quick chat prompt"
        ), ACTION_CREATE, null));

        int slot = 10;
        for (Lobby lobby : getOrderedLobbies(true)) {
            if (slot >= inventory.getSize() - 9) {
                break;
            }
            String visibility = lobby.visible() ? "&aYes" : "&cNo";
            List<String> lore = resolveLore(plugin.settings().adminItemLore(), lobby, "&7Click to teleport", visibility);
            if (lore.isEmpty()) {
                lore = List.of("&8ID: &f" + lobby.id(), "&7Visible: " + visibility, "&eClick to manage");
            }
            String name = resolve(plugin.settings().adminItemNameFormat(), lobby, "&7Click to teleport", visibility);
            inventory.setItem(slot, actionItem(lobby.icon(), name, lore, ACTION_OPEN_EDITOR, lobby.id()));
            slot = nextGridSlot(slot, inventory.getSize());
            if (slot == -1) {
                break;
            }
        }
        return inventory;
    }

    public Inventory buildLobbyEditor(Lobby lobby) {
        LobbyEditorHolder holder = new LobbyEditorHolder(lobby.id());
        String titleText = plugin.settings().editorTitle().replace("{name}", safe(lobby.displayName()));
        Inventory inventory = Bukkit.createInventory(holder, 27, title(titleText));
        holder.setInventory(inventory);
        fill(inventory);
        inventory.setItem(10, actionItem(Material.ENDER_PEARL, "&bSet Location", List.of(
            "&7Save your current position",
            "&7as this lobby's teleport point"
        ), ACTION_SET_LOCATION, lobby.id()));
        inventory.setItem(11, actionItem(Material.NAME_TAG, "&eRename Display", List.of(
            "&7Current: &f" + safe(lobby.displayName()),
            "&7Uses chat input"
        ), ACTION_SET_DISPLAY_NAME, lobby.id()));
        inventory.setItem(12, actionItem(lobby.icon(), "&dChange Icon", List.of(
            "&7Current: &f" + lobby.icon().name(),
            "&7Uses chat input"
        ), ACTION_SET_ICON, lobby.id()));
        inventory.setItem(14, actionItem(lobby.visible() ? Material.LIME_DYE : Material.GRAY_DYE, "&aToggle Visibility", List.of(
            "&7Current: " + (lobby.visible() ? "&aVisible" : "&cHidden"),
            "&7Hidden lobbies are removed",
            "&7from the player selector"
        ), ACTION_TOGGLE_VISIBILITY, lobby.id()));
        inventory.setItem(15, actionItem(Material.REDSTONE_TORCH, "&cDelete Lobby", List.of(
            "&7Remove this lobby entry",
            "&7from storage"
        ), ACTION_DELETE, lobby.id()));
        inventory.setItem(16, actionItem(Material.COMPASS, "&fBack", List.of(
            "&7Return to the admin panel"
        ), ACTION_BACK, lobby.id()));
        return inventory;
    }

    public String actionOf(ItemStack itemStack) {
        if (itemStack == null || !itemStack.hasItemMeta()) {
            return null;
        }
        return itemStack.getItemMeta().getPersistentDataContainer().get(actionKey, PersistentDataType.STRING);
    }

    public String lobbyIdOf(ItemStack itemStack) {
        if (itemStack == null || !itemStack.hasItemMeta()) {
            return null;
        }
        return itemStack.getItemMeta().getPersistentDataContainer().get(lobbyIdKey, PersistentDataType.STRING);
    }

    private List<Lobby> getOrderedLobbies(boolean includeHidden) {
        List<Lobby> lobbies = new ArrayList<>(includeHidden ? plugin.lobbyService().allLobbies() : plugin.lobbyService().visibleLobbies());
        String order = plugin.settings().lobbyOrder();
        if ("NAME".equalsIgnoreCase(order)) {
            lobbies.sort(Comparator.comparing(l -> l.displayName().toLowerCase()));
        } else {
            lobbies.sort(Comparator.comparing(Lobby::id));
        }
        return lobbies;
    }

    private ItemStack actionItem(Material material, String name, List<String> lore, String action, String lobbyId) {
        ItemStack itemStack = new ItemStack(material);
        ItemMeta itemMeta = itemStack.getItemMeta();
        itemMeta.displayName(noItalic(plugin.messages().component(name)));
        itemMeta.lore(lore.stream().map(line -> noItalic(plugin.messages().component(line))).toList());
        itemMeta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        itemMeta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, action);
        if (lobbyId != null) {
            itemMeta.getPersistentDataContainer().set(lobbyIdKey, PersistentDataType.STRING, lobbyId);
        }
        itemStack.setItemMeta(itemMeta);
        return itemStack;
    }

    private void fill(Inventory inventory) {
        ItemStack filler = new ItemStack(plugin.settings().fillerMaterial());
        ItemMeta meta = filler.getItemMeta();
        meta.displayName(Component.space());
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        filler.setItemMeta(meta);
        for (int i = 0; i < inventory.getSize(); i++) {
            if (plugin.settings().fillEmptySlots() || i < 9 || i >= inventory.getSize() - 9 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, filler);
            }
        }
    }

    private int nextGridSlot(int current, int size) {
        int next = current + 1;
        if (next % 9 == 8) {
            next += 2;
        }
        int last = size - 10;
        return next > last ? -1 : next;
    }

    private List<String> resolveLore(List<String> lines, Lobby lobby, String statusLine, String visibility) {
        if (lines == null || lines.isEmpty()) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        for (String line : lines) {
            out.add(resolve(line, lobby, statusLine, visibility));
        }
        return out;
    }

    private String resolve(String text, Lobby lobby, String statusLine, String visibility) {
        if (text == null) {
            return "";
        }
        return text
            .replace("{id}", lobby.id())
            .replace("{display_name}", safe(lobby.displayName()))
            .replace("{name}", safe(lobby.displayName()))
            .replace("{visibility}", visibility)
            .replace("{status_line}", statusLine);
    }

    private Component title(String text) {
        return noItalic(plugin.messages().component(text));
    }

    private Component noItalic(Component component) {
        return component.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    private String safe(String value) {
        return plugin.messages().escape(value == null ? "" : value);
    }
}
