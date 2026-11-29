package io.github.mike3ex.districtfps.client;

import io.github.mike3ex.districtfps.ClientMatchHud;
import io.github.mike3ex.districtfps.ClientSeam;
import io.github.mike3ex.districtfps.DistrictFps;
import io.github.mike3ex.districtfps.MatchHudState;
import io.github.mike3ex.districtfps.MatchHudState.Team;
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
    private static final int DESIGN_WIDTH = 1280;
    private static final int DESIGN_HEIGHT = 720;
    private static final int CENTER = DESIGN_WIDTH / 2;
    // Vanilla chat draws its background at Z 50 and its text at Z 100.
    private static final int RESPAWN_CARD_Z = 110;
    private static final int PANEL = 0xFF0E1822;
    private static final int BORDER = 0xFF41505E;
    private static final int TRACK = 0xFF283745;
    private static final int WHITE = 0xFFEDF4FB;
    private static final int MUTED = 0xFFB8C7D6;
    private static final int AMBER = 0xFFFFC070;
    private static final int COBALT = 0xFF80D6FF;
    private static final int NEUTRAL = 0xFFCDD4DE;
    private static final int CAPTURING = 0xFFFFD071;
    private static final int CONTESTED = 0xFFF1AFFF;
    private static final int HELD = 0xFF83E5B6;
    private static final int VACANT = 0xFF9AAEE0;
    private static final int DEFEAT = 0xFFFFA6AE;

    private enum Align { LEFT, CENTER, RIGHT }

    private MatchHudOverlay() {}

    @SubscribeEvent
    public static void register(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("match_status", (gui, graphics, partialTick, width, height) ->
            render(graphics, width, height));
        event.registerAboveAll("seam_status", (gui, graphics, partialTick, width, height) -> {
            if (MatchHudVisibility.mode() == MatchHudPresentation.Mode.PLAYING) {
                ClientSeam.render(graphics, width, height);
            }
        });
    }

    private static void render(GuiGraphics graphics, int width, int height) {
        var mode = MatchHudVisibility.mode();
        if (mode == MatchHudPresentation.Mode.HIDDEN) {
            return;
        }

        var state = ClientMatchHud.current();
        var font = Minecraft.getInstance().font;
        if (mode == MatchHudPresentation.Mode.RESULT) {
            graphics.fill(0, 0, width, height, 0x660B131B);
        }

        float scale = Math.min(width / (float) DESIGN_WIDTH, height / (float) DESIGN_HEIGHT);
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate((width - DESIGN_WIDTH * scale) / 2, (height - DESIGN_HEIGHT * scale) / 2, 0);
        pose.scale(scale, scale, 1);
        if (mode == MatchHudPresentation.Mode.RESULT) {
            renderResult(graphics, font, state);
        } else {
            renderScore(graphics, font, state);
            renderCapture(graphics, font, state);
            if (state.respawnSeconds() > 0) {
                pose.pushPose();
                pose.translate(0, 0, RESPAWN_CARD_Z);
                renderRespawn(graphics, font, state.respawnSeconds());
                pose.popPose();
            }
        }
        pose.popPose();
    }

    private static void renderScore(GuiGraphics g, Font font, MatchHudState state) {
        panel(g, 388, 24, 892, 92);
        g.fill(400, 25, 555, 27, AMBER);
        g.fill(725, 25, 880, 27, COBALT);
        g.fill(568, 34, 569, 82, BORDER);
        g.fill(712, 34, 713, 82, BORDER);

        draw(g, font, teamLabel(Team.AMBER, state.team()), 478, 43, 1.8f, AMBER, Align.CENTER);
        draw(g, font, text("time_left"), CENTER, 43, 1.8f, MUTED, Align.CENTER);
        draw(g, font, teamLabel(Team.COBALT, state.team()), 802, 43, 1.8f, COBALT, Align.CENTER);
        draw(g, font, number(state.amberScore()), 478, 69, 3.3f, WHITE, Align.CENTER);
        draw(g, font, Component.literal(clock(state.remainingSeconds())), CENTER, 69, 3.1f, WHITE, Align.CENTER);
        draw(g, font, number(state.cobaltScore()), 802, 69, 3.3f, WHITE, Align.CENTER);
    }

    private static void renderCapture(GuiGraphics g, Font font, MatchHudState state) {
        int stateColor = zoneColor(state);
        int progress = captureProgress(state);
        Component status = switch (state.zone()) {
            case NEUTRAL -> text("neutral");
            case CAPTURING -> text("capturing", team(state.capturing()));
            case CONTESTED -> text("contested");
            case HELD -> text("held", team(state.owner()));
            case VACANT -> text("vacant", team(state.owner()));
        };
        Component detail = switch (state.zone()) {
            case NEUTRAL, CAPTURING -> text("capture_progress", progress);
            case CONTESTED -> state.capturing() == Team.NONE ? text("capture_paused_empty")
                : text("capture_paused", team(state.capturing()), progress);
            case HELD -> text("capture_complete");
            case VACANT -> text("capture_inactive");
        };

        panel(g, 388, 104, 892, 204);
        g.fill(404, 119, 409, 139, stateColor);
        draw(g, font, text("objective"), 418, 128, 2.0f, WHITE, Align.LEFT);
        draw(g, font, status, 876, 128, 2.0f, stateColor, Align.RIGHT);
        if (state.zone() == MatchHudState.Zone.CAPTURING || state.zone() == MatchHudState.Zone.CONTESTED) {
            Component owner = state.owner() == Team.NONE ? text("no_owner") : text("owner", team(state.owner()));
            draw(g, font, owner, 404, 156, 1.8f, MUTED, Align.LEFT);
        }
        draw(g, font, detail, 876, 156, 1.8f, WHITE, Align.RIGHT);

        g.fill(404, 180, 876, 190, TRACK);
        if (progress > 0) {
            int barColor = state.zone() == MatchHudState.Zone.HELD ? HELD
                : state.capturing() == Team.COBALT ? COBALT : AMBER;
            g.fill(404, 180, 404 + 472 * progress / 100, 190, barColor);
        }
    }

    private static void renderRespawn(GuiGraphics g, Font font, int seconds) {
        panel(g, 496, 484, 784, 584);
        draw(g, font, text("defeated"), CENTER, 505, 1.9f, MUTED, Align.CENTER);

        var prompt = text("respawn_until");
        var count = number(seconds);
        var secondsUnit = text("seconds");
        float promptWidth = font.width(prompt) * 1.65f;
        float countWidth = font.width(count) * 4.3f;
        float unitWidth = font.width(secondsUnit) * 1.8f;
        float left = CENTER - (promptWidth + countWidth + unitWidth + 16) / 2;
        draw(g, font, prompt, left, 555, 1.65f, WHITE, Align.LEFT);
        draw(g, font, count, left + promptWidth + 8, 549, 4.3f, WHITE, Align.LEFT);
        draw(g, font, secondsUnit, left + promptWidth + countWidth + 16, 555, 1.8f, WHITE, Align.LEFT);
    }

    private static void renderResult(GuiGraphics g, Font font, MatchHudState state) {
        String result = resultLabel(state);
        int resultColor = switch (result) {
            case "victory" -> HELD;
            case "defeat" -> DEFEAT;
            default -> NEUTRAL;
        };

        panel(g, 408, 254, 872, 466);
        g.fill(584, 255, 696, 257, resultColor);
        g.fill(432, 354, 848, 355, BORDER);
        draw(g, font, text("finished"), CENTER, 279, 1.9f, MUTED, Align.CENTER);
        draw(g, font, text(result), CENTER, 323, 5.1f, resultColor, Align.CENTER);
        draw(g, font, text("final_score"), CENTER, 374, 1.8f, MUTED, Align.CENTER);
        draw(g, font, teamLabel(Team.AMBER, state.team()), 531, 401, 1.9f, AMBER, Align.CENTER);
        draw(g, font, teamLabel(Team.COBALT, state.team()), 749, 401, 1.9f, COBALT, Align.CENTER);
        draw(g, font, number(state.amberScore()), 531, 434, 3.3f, WHITE, Align.CENTER);
        draw(g, font, Component.literal("–"), CENTER, 434, 2.5f, MUTED, Align.CENTER);
        draw(g, font, number(state.cobaltScore()), 749, 434, 3.3f, WHITE, Align.CENTER);
    }

    static int captureProgress(MatchHudState state) {
        return switch (state.zone()) {
            case HELD -> 100;
            case CAPTURING, CONTESTED -> state.capturing() == Team.NONE ? 0
                : Math.max(0, Math.min(100, state.capturePercent()));
            case NEUTRAL, VACANT -> 0;
        };
    }

    static int zoneColor(MatchHudState state) {
        return switch (state.zone()) {
            case NEUTRAL -> NEUTRAL;
            case CAPTURING -> CAPTURING;
            case CONTESTED -> CONTESTED;
            case HELD -> HELD;
            case VACANT -> VACANT;
        };
    }

    static String resultLabel(MatchHudState state) {
        return switch (state.result()) {
            case AMBER -> state.team() == Team.AMBER ? "victory" : "defeat";
            case COBALT -> state.team() == Team.COBALT ? "victory" : "defeat";
            case DRAW -> "draw";
            case NONE -> "finished";
        };
    }

    static String clock(int seconds) {
        int minutes = seconds / 60;
        int remainder = seconds % 60;
        return (minutes < 10 ? "0" : "") + minutes + ":" + (remainder < 10 ? "0" : "") + remainder;
    }

    private static void panel(GuiGraphics g, int left, int top, int right, int bottom) {
        g.fill(left, top, right, bottom, BORDER);
        g.fill(left + 1, top + 1, right - 1, bottom - 1, PANEL);
    }

    private static void draw(GuiGraphics g, Font font, Component label, float x, float y, float scale,
            int color, Align alignment) {
        int start = switch (alignment) {
            case LEFT -> 0;
            case CENTER -> -font.width(label) / 2;
            case RIGHT -> -font.width(label);
        };
        var pose = g.pose();
        pose.pushPose();
        pose.translate(x, y - font.lineHeight * scale / 2, 0);
        pose.scale(scale, scale, 1);
        g.drawString(font, label, start, 0, color, false);
        pose.popPose();
    }

    private static Component teamLabel(Team team, Team localTeam) {
        Component name = team(team);
        return team == localTeam ? text("own_team", name) : name;
    }

    private static Component team(Team team) {
        return text(team == Team.AMBER ? "amber" : "cobalt");
    }

    private static Component number(int number) {
        return Component.literal(Integer.toString(number));
    }

    private static Component text(String key, Object... arguments) {
        return Component.translatable("hud.districtfps." + key, arguments);
    }
}
