package com.agent1k.core.action;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.action.impl.*;
import java.util.List;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public enum ActionType {

    AUTOBUYERITEMS("[autobuyeritems]", new AutoBuyerItemsAction()),
    TOGGLEAUTOBUYER("[toggleautobuyer]", new ToggleAutoBuyerAction()),
    SELL("[sell]", new SellAction()),
    BUY("[buy]", new BuyAction()),
    CLOSE("[close]", new CloseAction()),
    COMMAND("[command]", new CommandAction()),
    OPENMENU("[openmenu]", new OpenMenuAction()),
    SOUND("[sound]", new SoundAction()),
    MESSAGE("[message]", new MessageAction());

    private final String prefix;
    private final Action action;

    ActionType(@NotNull String prefix, @NotNull Action action) {
        this.prefix = prefix;
        this.action = action;
    }

    public static void dispatch(@NotNull EryBuyer plugin, @NotNull Player player, @Nullable String actionLine) {
        dispatch(plugin, player, actionLine, null, -1);
    }

    public static void dispatch(@NotNull EryBuyer plugin, @NotNull Player player, @Nullable String actionLine,
                                @Nullable String menuId, int slot) {
        if (actionLine == null) return;
        String line = actionLine.trim();
        if (line.isEmpty()) {
            player.sendMessage("");
            return;
        }

        String lower = line.toLowerCase();
        for (ActionType type : values()) {
            if (lower.startsWith(type.prefix)) {
                type.action.execute(line, plugin, player, menuId, slot);
                return;
            }
        }
    }

    public static void dispatchAll(@NotNull EryBuyer plugin, @NotNull Player player, @Nullable List<String> actions) {
        if (actions == null) return;
        for (String raw : actions) {
            dispatch(plugin, player, raw);
        }
    }
    public static void dispatchAll(@NotNull EryBuyer plugin, @NotNull Player player,
                                   @Nullable List<String> actions, @Nullable String menuId, int slot) {
        if (actions == null) return;
        for (String raw : actions) {
            dispatch(plugin, player, raw, menuId, slot);
        }
    }
}
