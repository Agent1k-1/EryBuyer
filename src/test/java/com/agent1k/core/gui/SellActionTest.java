package com.agent1k.core.gui;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.action.ActionType;
import com.agent1k.core.buyer.autobuyer.AutoBuyerManager;
import com.agent1k.core.buyer.best.manager.BestManager;
import com.agent1k.core.buyer.best.item.BestItem;
import org.bukkit.entity.Player;
import org.junit.Test;
import static org.mockito.Mockito.*;

public class SellActionTest {
    @Test
    public void registeredSellActionPreservesAmountsAndClickContext() {
        EryBuyer plugin = mock(EryBuyer.class);
        Player player = mock(Player.class);
        AutoBuyerManager auto = mock(AutoBuyerManager.class);
        BestManager best = mock(BestManager.class);
        when(plugin.getAutoBuyerManager()).thenReturn(auto);
        when(plugin.getBestManager()).thenReturn(best);
        when(best.isBestMenu("bestmenu")).thenReturn(true);
        when(best.getActiveBySlot(22)).thenReturn(mock(BestItem.class));

        ActionType.dispatch(plugin, player, "[sell] 1", "bestmenu", 22);
        ActionType.dispatch(plugin, player, "[SELL] 64", "bestmenu", 22);
        ActionType.dispatch(plugin, player, "[sell] all", "bestmenu", 22);
        verify(best).sell(player, 22, 1);
        verify(best).sell(player, 22, 64);
        verify(best).sell(player, 22, -1);

        clearInvocations(best);
        ActionType.dispatch(plugin, player, "[sell] 0", "bestmenu", 22);
        ActionType.dispatch(plugin, player, "[sell] invalid", "bestmenu", 22);
        ActionType.dispatch(plugin, player, "[sell] 1");
        when(auto.isAutobuyerEnabled(player)).thenReturn(true);
        ActionType.dispatch(plugin, player, "[sell] all", "bestmenu", 22);
        verify(best, never()).sell(any(), anyInt(), anyInt());
    }
}
