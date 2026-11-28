package io.github.mike3ex.districtfps.client;

import io.github.mike3ex.districtfps.ClientMatchHud;
import io.github.mike3ex.districtfps.ClientSeam;
import io.github.mike3ex.districtfps.DistrictFps;
import io.github.mike3ex.districtfps.MatchHudState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DistrictFps.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MatchHudOverlay {
    private static final int PANEL = 0xEB121D2B;
    private static final int TRACK = 0xFF334357;
    private static final int WHITE = 0xFFF4F8FC;
    private static final int MUTED = 0xFFB8C8DC;
    private static final int AMBER = 0xFFFFC571;
    private static final int COBALT = 0xFF85C7FC;
    private static final int CONTESTED = 0xFFFFA88F;
    private static final int TOP = 12;

    private MatchHudOverlay() {}

    @SubscribeEvent
    public static void register(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("match_status", (gui, graphics, partialTick, width, height) ->
            render(graphics, width, height));
        event.registerAboveAll("seam_status", (gui, graphics, partialTick, width, height) ->
            ClientSeam.render(graphics, width, height));
    }

    static boolean visible(MatchHudState state) {
        return state.phase() != MatchHudState.Phase.IDLE || state.respawnSeconds() > 0;
    }

    private static void render(GuiGraphics graphics, int width, int height) {
        var minecraft = Minecraft.getInstance();
        var state = ClientMatchHud.current();
        if (minecraft.player == null || minecraft.options.hideGui || !visible(state)) {
            return;
        }
        Font font = minecraft.font;
        int center = width / 2;
        if (state.phase() != MatchHudState.Phase.IDLE) {
            renderScore(graphics, font, center, Math.min(258, width - 16), state);
            renderCapture(graphics, font, center, Math.min(208, width - 16), state);
        }
        if (state.respawnSeconds() > 0) {
            renderRespawn(graphics, font, center, height, state.respawnSeconds());
        }
    }

    private static void renderScore(GuiGraphics g, Font font, int center, int width, MatchHudState state) {
        int left = center - width / 2;
        int right = left + width;
        int segment = width / 3;
        g.fill(left, TOP, right, TOP + 32, PANEL);
        g.fill(left, TOP, left + segment, TOP + 2, AMBER);
        g.fill(left + segment, TOP, right - segment, TOP + 2, TRACK);
        g.fill(right - segment, TOP, right, TOP + 2, COBALT);

        g.drawCenteredString(font, team(MatchHudState.Team.AMBER), left + segment / 2, TOP + 7, AMBER);
        g.drawCenteredString(font, Integer.toString(state.amberScore()), left + segment / 2, TOP + 20, WHITE);
        g.drawCenteredString(font, team(MatchHudState.Team.COBALT), right - segment / 2, TOP + 7, COBALT);
        g.drawCenteredString(font, Integer.toString(state.cobaltScore()), right - segment / 2, TOP + 20, WHITE);

        if (state.phase() == MatchHudState.Phase.FINISHED) {
            g.drawCenteredString(font, text("finished"), center, TOP + 7, MUTED);
            Component result = state.result() == MatchHudState.Result.DRAW ? text("draw")
                : text("winner", team(state.result() == MatchHudState.Result.AMBER
                    ? MatchHudState.Team.AMBER : MatchHudState.Team.COBALT));
            g.drawCenteredString(font, result, center, TOP + 20, WHITE);
        } else {
            g.drawCenteredString(font, text("time_left"), center, TOP + 7, MUTED);
            g.drawCenteredString(font, clock(state.remainingSeconds()), center, TOP + 20, WHITE);
        }
    }

    private static void renderCapture(GuiGraphics g, Font font, int center, int width, MatchHudState state) {
        int left = center - width / 2;
        int right = left + width;
        int top = TOP + 38;
        int progress = state.capturing() != MatchHudState.Team.NONE ? state.capturePercent()
            : state.owner() != MatchHudState.Team.NONE ? 100 : 0;
        MatchHudState.Team fillTeam = state.capturing() != MatchHudState.Team.NONE ? state.capturing() : state.owner();
        Component label = switch (state.zone()) {
            case NEUTRAL -> text("neutral");
            case CAPTURING -> text("capturing", team(state.capturing()));
            case CONTESTED -> text("contested");
            case HELD -> text("held", team(state.owner()));
            case VACANT -> text("vacant", team(state.owner()));
        };

        g.fill(left, top, right, top + 26, PANEL);
        g.drawString(font, label, left + 8, top + 5,
            state.zone() == MatchHudState.Zone.CONTESTED ? CONTESTED : WHITE);
        String percentage = progress + "%";
        g.drawString(font, percentage, right - 8 - font.width(percentage), top + 5, MUTED);
        int barLeft = left + 8;
        int barWidth = width - 16;
        g.fill(barLeft, top + 18, barLeft + barWidth, top + 22, TRACK);
        if (progress > 0) {
            int fill = Math.max(1, barWidth * progress / 100);
            g.fill(barLeft, top + 18, barLeft + fill, top + 22, fillTeam == MatchHudState.Team.COBALT ? COBALT : AMBER);
        }
    }

    private static void renderRespawn(GuiGraphics g, Font font, int center, int height, int seconds) {
        int width = Math.max(128, font.width(text("respawn_seconds", seconds)) + 20);
        int top = Math.max(TOP + 70, height * 2 / 3);
        g.fill(center - width / 2, top, center + width / 2, top + 26, PANEL);
        g.fill(center - width / 2, top, center + width / 2, top + 2, WHITE);
        g.drawCenteredString(font, text("respawn_seconds", seconds), center, top + 10, WHITE);
    }

    static String clock(int seconds) {
        int minutes = seconds / 60;
        int remainder = seconds % 60;
        return (minutes < 10 ? "0" : "") + minutes + ":" + (remainder < 10 ? "0" : "") + remainder;
    }

    private static Component team(MatchHudState.Team team) {
        return text(team == MatchHudState.Team.AMBER ? "amber" : "cobalt");
    }

    private static Component text(String key, Object... arguments) {
        return Component.translatable("hud.districtfps." + key, arguments);
    }
}
