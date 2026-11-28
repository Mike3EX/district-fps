package io.github.mike3ex.districtfps;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DistrictFps.MOD_ID, value = Dist.CLIENT)
public final class ClientMatchHudEvents {
    private ClientMatchHudEvents() {}

    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        ClientMatchHud.open(event.getConnection());
        ClientSeam.open(event.getConnection());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientMatchHud.close(event.getConnection());
        ClientSeam.close(event.getConnection());
    }
}
