package io.github.mike3ex.districtfps;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.math.Axis;
import java.util.NavigableSet;
import java.util.Objects;
import java.util.TreeSet;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = DistrictFps.MOD_ID, value = Dist.CLIENT)
public final class ClientSeam {
    private static final ResourceLocation VIEW_MODEL =
        ResourceLocation.fromNamespaceAndPath(DistrictFps.MOD_ID, "item/seam_blaster");
    // ItemRenderer needs a nonempty stack. This one is used only to draw the supplied model.
    private static final ItemStack VIEW_MODEL_STACK = new ItemStack(Items.STICK);
    private static final KeyMapping RELOAD = new KeyMapping("key.districtfps.reload", InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_R, "key.categories.districtfps");
    private static final NavigableSet<Long> pendingShots = new TreeSet<>();
    private static Connection activeConnection;
    private static SeamPackets.State state = SeamPackets.State.INACTIVE;
    private static SeamPackets.Input queuedShot;
    private static long clock;
    private static long nextShot;
    private static long sequence;
    private static long pendingReload;
    private static long reloadDeadline;
    private static long flashUntil;
    private static long hitUntil;
    private static long defeatUntil;
    private static boolean attackWasDown;
    private static boolean requireRelease;

    private ClientSeam() {}

    @Mod.EventBusSubscriber(modid = DistrictFps.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Bindings {
        private Bindings() {}

        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            event.register(RELOAD);
        }

        @SubscribeEvent
        public static void registerModels(ModelEvent.RegisterAdditional event) {
            event.register(VIEW_MODEL);
        }
    }

    static void open(Connection connection) {
        activeConnection = connection;
        state = SeamPackets.State.INACTIVE;
        resetDeployment();
    }

    static void close(Connection connection) {
        if (activeConnection == connection) {
            open(null);
        }
    }

    static void receive(Connection connection, SeamPackets.State update) {
        if (activeConnection != connection || connection == null) {
            return;
        }
        if (!Objects.equals(state.deployment(), update.deployment())) {
            resetDeployment();
        }
        state = update;
        sequence = Math.max(sequence, update.acknowledged());
        pendingShots.headSet(update.acknowledged(), true).clear();
        reloadDeadline = clock + update.reloadTicks();
        if (update.feedback() == SeamPackets.Feedback.HIT) {
            hitUntil = clock + 5;
        } else if (update.feedback() == SeamPackets.Feedback.DEFEAT) {
            hitUntil = clock + 8;
            defeatUntil = clock + 20;
        }
    }

    private static void resetDeployment() {
        pendingShots.clear();
        queuedShot = null;
        nextShot = clock;
        sequence = 0;
        pendingReload = 0;
        reloadDeadline = clock;
        flashUntil = clock;
        hitUntil = clock;
        defeatUntil = clock;
        attackWasDown = Minecraft.getInstance().options.keyAttack.isDown();
        requireRelease = attackWasDown;
    }

    @SubscribeEvent
    public static void onAttack(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft game = Minecraft.getInstance();
        if (event.isAttack() && game.screen == null && canUseWeapon(game)) {
            event.setCanceled(true);
            event.setSwingHand(false);
            tryFire(game, !attackWasDown);
            attackWasDown = true;
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        clock++;
        Minecraft game = Minecraft.getInstance();
        boolean attack = game.options.keyAttack.isDown();
        boolean reload = RELOAD.consumeClick();
        if (game.screen != null || !canUseWeapon(game)) {
            if (queuedShot != null) {
                pendingShots.remove(queuedShot.sequence());
                queuedShot = null;
            }
            requireRelease = attack;
            attackWasDown = attack;
            return;
        }
        if (!attack) {
            requireRelease = false;
        }
        flushShot();
        if (reload && !reloading() && state.ammo() - pendingShots.size() < SeamWeapon.MAGAZINE_SIZE
                && state.reserve() > 0) {
            requireRelease = attack;
            pendingReload = ++sequence;
            SeamPackets.sendInput(new SeamPackets.Input(state.deployment(), pendingReload, true));
        }
        if (attack) {
            tryFire(game, !attackWasDown);
            flushShot();
        }
        attackWasDown = attack;
    }

    private static void tryFire(Minecraft game, boolean pressed) {
        if (reloading()) {
            requireRelease = true;
        }
        if (requireRelease) {
            return;
        }
        if (state.ammo() <= pendingShots.size()) {
            if (pressed) {
                game.player.playSound(SoundEvents.DISPENSER_FAIL, 0.4F, 1.4F);
            }
            return;
        }
        if (clock < nextShot) {
            return;
        }
        nextShot = clock + SeamWeapon.FIRE_INTERVAL;
        flashUntil = clock + 2;
        game.player.playSound(SoundEvents.FIREWORK_ROCKET_BLAST, 0.55F, 0.68F);
        pendingShots.add(++sequence);
        queuedShot = new SeamPackets.Input(state.deployment(), sequence, false);
    }

    private static void flushShot() {
        if (queuedShot != null) {
            // The vanilla movement packet for this tick carries the player's updated view.
            SeamPackets.sendInput(queuedShot);
            queuedShot = null;
        }
    }

    public static boolean shouldRenderHud(Minecraft game) {
        return canUseWeapon(game) && !game.options.hideGui;
    }

    @SubscribeEvent
    public static void renderHand(RenderHandEvent event) {
        Minecraft game = Minecraft.getInstance();
        if (event.getHand() != InteractionHand.MAIN_HAND || !shouldRenderHud(game)) {
            return;
        }
        var models = game.getModelManager();
        var model = models.getModel(VIEW_MODEL);
        if (model == models.getMissingModel()) {
            return;
        }

        boolean left = game.player.getMainArm() == HumanoidArm.LEFT;
        float side = left ? -1.0F : 1.0F;
        var display = left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
        var pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(side * 0.31F, -0.25F, -0.85F);
        pose.mulPose(Axis.YP.rotationDegrees(side * 16.0F));
        pose.mulPose(Axis.XP.rotationDegrees(6.0F));
        pose.scale(0.82F, 0.82F, 0.82F);
        game.getItemRenderer().render(VIEW_MODEL_STACK, display, left, pose, event.getMultiBufferSource(),
            event.getPackedLight(), OverlayTexture.NO_OVERLAY, model);
        pose.popPose();
        event.setCanceled(true);
    }

    private static boolean canUseWeapon(Minecraft game) {
        return state.deployment() != null && game.player != null && game.player.isAlive()
            && !game.player.isSpectator() && game.player.level().dimension() == PrototypeArena.DIMENSION
            && ClientMatchHud.current().phase() == MatchHudState.Phase.PLAYING
            && ClientMatchHud.current().respawnSeconds() == 0;
    }

    private static boolean reloading() {
        return state.reloadTicks() > 0 || pendingReload > state.acknowledged();
    }

    @SubscribeEvent
    public static void recoil(ViewportEvent.ComputeCameraAngles event) {
        if (clock < flashUntil && canUseWeapon(Minecraft.getInstance())) {
            event.setPitch(event.getPitch() - 0.30F * (flashUntil - clock));
        }
    }

    public static void render(GuiGraphics g, int width, int height) {
        Minecraft game = Minecraft.getInstance();
        if (!shouldRenderHud(game)) {
            return;
        }

        int x = width / 2;
        int y = height / 2;
        int white = 0xFFF4F8FC;
        int line = clock < defeatUntil ? 0xFFFFC571 : white;
        if (clock < hitUntil) {
            g.fill(x - 7, y - 7, x - 4, y - 4, line);
            g.fill(x + 4, y - 7, x + 7, y - 4, line);
            g.fill(x - 7, y + 4, x - 4, y + 7, line);
            g.fill(x + 4, y + 4, x + 7, y + 7, line);
        }
        g.fill(x - 3, y, x + 4, y + 1, white);
        g.fill(x, y - 3, x + 1, y + 4, white);
        if (clock < flashUntil) {
            g.fill(x + 8, y + 8, x + 13, y + 12, 0xAEFFFFFF);
        }
        if (clock < defeatUntil) {
            g.drawCenteredString(game.font, label("defeat"), x, y + 14, line);
        }

        boolean subtitles = game.options.showSubtitles().get();
        // Keep the lower-right corner clear for captions when subtitles are enabled.
        int left = subtitles ? 8 : width - 126;
        int top = subtitles ? 84 : height - 48;
        int right = left + 118;
        g.fill(left, top, right, top + 40, 0xEB121D2B);
        g.drawString(game.font, label("name"), left + 7, top + 5, white);
        String ammo = state.ammo() + " / " + state.reserve();
        g.drawString(game.font, ammo, right - 7 - game.font.width(ammo), top + 5, white);
        if (state.reloadTicks() > 0) {
            g.drawString(game.font, label("reloading"), left + 7, top + 18, white);
            int elapsed = SeamWeapon.RELOAD_TICKS - (int) Math.max(0, reloadDeadline - clock);
            g.fill(left + 7, top + 31, right - 7, top + 34, 0xFF334357);
            int fill = 104 * Math.min(elapsed, SeamWeapon.RELOAD_TICKS) / SeamWeapon.RELOAD_TICKS;
            if (fill > 0) {
                g.fill(left + 7, top + 31, left + 7 + fill, top + 34, 0xFF85C7FC);
            }
        } else if (state.ammo() == 0 || state.reserve() == 0) {
            g.drawString(game.font, label(state.ammo() == 0 ? "empty" : "no_reserve"),
                left + 7, top + 18, 0xFFFFC571);
        }
    }

    private static Component label(String label) {
        return Component.translatable("weapon.districtfps." + label);
    }
}
