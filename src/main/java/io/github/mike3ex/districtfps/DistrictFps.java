package io.github.mike3ex.districtfps;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(DistrictFps.MOD_ID)
public final class DistrictFps {
    public static final String MOD_ID = "districtfps";

    public DistrictFps(FMLJavaModLoadingContext context) {
        var match = new CentralMatchController();
        MatchHudSync.register();
        SeamPackets.register(match::onWeaponInput);
        context.registerConfig(ModConfig.Type.SERVER, CentralMatchConfig.SPEC, "districtfps-match.toml");
        MinecraftForge.EVENT_BUS.addListener(match::registerCommands);
        MinecraftForge.EVENT_BUS.addListener(match::tick);
        MinecraftForge.EVENT_BUS.addListener(match::preventNaturalRegeneration);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, match::onDefeat);
        MinecraftForge.EVENT_BUS.addListener(match::onServerStopped);
        MinecraftForge.EVENT_BUS.addListener(match::onLogin);
        MinecraftForge.EVENT_BUS.addListener(match::onLogout);
        MinecraftForge.EVENT_BUS.addListener(DistrictFps::registerCommands);
        MinecraftForge.EVENT_BUS.addListener(DistrictFps::onRespawn);
    }

    private static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("districtvoice")
            .requires(source -> source.hasPermission(2))
            .then(Commands.literal("assign")
                .then(teamArgument("amber", TeamVoicePlugin.Team.AMBER))
                .then(teamArgument("cobalt", TeamVoicePlugin.Team.COBALT))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> teamArgument(
            String name, TeamVoicePlugin.Team team) {
        return Commands.literal(name)
            .then(Commands.argument("players", EntityArgument.players()).executes(context -> {
                var players = EntityArgument.getPlayers(context, "players");
                if (!TeamVoicePlugin.assign(players, team)) {
                    context.getSource().sendFailure(Component.literal(
                        "Simple Voice Chat のサーバー起動を待ってから再試行してください。"));
                    return 0;
                }
                context.getSource().sendSuccess(
                    () -> Component.literal(players.size() + "人を " + name + " に割り当てました。"),
                    false);
                return players.size();
            }));
    }

    private static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        TeamVoicePlugin.restoreGroup(event.getEntity().getUUID());
    }
}
