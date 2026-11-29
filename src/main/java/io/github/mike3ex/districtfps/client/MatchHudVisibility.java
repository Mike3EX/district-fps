package io.github.mike3ex.districtfps.client;

import io.github.mike3ex.districtfps.ClientMatchHud;
import io.github.mike3ex.districtfps.ClientSeam;
import io.github.mike3ex.districtfps.DistrictFps;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DistrictFps.MOD_ID, value = Dist.CLIENT)
public final class MatchHudVisibility {
    private static final MatchHudPresentation PRESENTATION = new MatchHudPresentation();

    private MatchHudVisibility() {}

    static MatchHudPresentation.Mode mode() {
        return PRESENTATION.mode();
    }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        var minecraft = Minecraft.getInstance();
        var options = minecraft.options;
        boolean eligible = minecraft.player != null && ClientMatchHud.inArena(minecraft.level)
            && minecraft.screen == null && minecraft.isWindowActive()
            && !options.hideGui && !options.renderDebug && !playerListVisible(minecraft);
        PRESENTATION.update(ClientMatchHud.current().phase(), ClientMatchHud.resultSequence(), eligible,
            System.nanoTime());
    }

    @SubscribeEvent
    public static void beforeOverlay(RenderGuiOverlayEvent.Pre event) {
        if (!VanillaGuiOverlay.CROSSHAIR.id().equals(event.getOverlay().id())) {
            return;
        }
        if (hidesVanillaCrosshair(mode(), ClientMatchHud.current().respawnSeconds(),
                ClientSeam.shouldRenderHud(Minecraft.getInstance()))) {
            event.setCanceled(true);
        }
    }

    static boolean hidesVanillaCrosshair(MatchHudPresentation.Mode mode, int respawnSeconds, boolean seamHudVisible) {
        return mode == MatchHudPresentation.Mode.RESULT
            || (mode == MatchHudPresentation.Mode.PLAYING && (respawnSeconds > 0 || seamHudVisible));
    }

    private static boolean playerListVisible(Minecraft minecraft) {
        return minecraft.options.keyPlayerList.isDown() && (!minecraft.isLocalServer()
            || minecraft.player.connection.getOnlinePlayers().size() > 1
            || minecraft.level.getScoreboard().getDisplayObjective(0) != null);
    }
}
