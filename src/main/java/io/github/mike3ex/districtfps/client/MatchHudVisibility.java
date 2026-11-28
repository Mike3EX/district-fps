package io.github.mike3ex.districtfps.client;

import io.github.mike3ex.districtfps.ClientMatchHud;
import io.github.mike3ex.districtfps.DistrictFps;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DistrictFps.MOD_ID, value = Dist.CLIENT)
public final class MatchHudVisibility {
    private static final Set<ResourceLocation> REPLACED_OVERLAYS = Set.of(
        VanillaGuiOverlay.HOTBAR.id(), VanillaGuiOverlay.CROSSHAIR.id(), VanillaGuiOverlay.PLAYER_HEALTH.id(),
        VanillaGuiOverlay.ARMOR_LEVEL.id(), VanillaGuiOverlay.FOOD_LEVEL.id(), VanillaGuiOverlay.AIR_LEVEL.id(),
        VanillaGuiOverlay.EXPERIENCE_BAR.id(), VanillaGuiOverlay.JUMP_BAR.id(), VanillaGuiOverlay.ITEM_NAME.id());

    private MatchHudVisibility() {}

    @SubscribeEvent
    public static void beforeOverlay(RenderGuiOverlayEvent.Pre event) {
        if (REPLACED_OVERLAYS.contains(event.getOverlay().id()) && MatchHudOverlay.visible(ClientMatchHud.current())) {
            event.setCanceled(true);
        }
    }
}
