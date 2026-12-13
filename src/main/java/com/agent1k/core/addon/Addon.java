package com.agent1k.core.addon;

import com.agent1k.core.EryBuyer;
import org.jetbrains.annotations.NotNull;

public interface Addon extends com.agent1k.api.addon.Addon {

    void onEnable(@NotNull EryBuyer plugin);

    void onDisable();
}
