package com.agent1k.core.action.impl;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.action.Action;
import com.agent1k.core.utils.HexUtils;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class MessageAction implements Action {

    @Override
    public void execute(@NotNull String actionLine, @NotNull EryBuyer plugin, @NotNull Player player) {
        String text = parseArgument(actionLine);
        if (text.isEmpty()) return;
        player.sendMessage(HexUtils.colorize(text));
    }
}
