package com.lowdragmc.lowdraglib2.uitest;

import com.lowdragmc.lowdraglib2.LDLib2;
import com.lowdragmc.lowdraglib2.Platform;
import com.lowdragmc.lowdraglib2.networking.rpc.RPCPacket;
import com.lowdragmc.lowdraglib2.syncdata.rpc.RPCSender;
import com.lowdragmc.lowdraglib2.uitest.mp.MPRunConfig;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Arms {@link MPServerRunner} when this process is the dedicated server of a multi-process run —
 * that is, when the {@code runMpServer} Gradle run set the mptest role/hub system properties.
 * Inert everywhere else, including ordinary {@code runServer} launches.
 */
@EventBusSubscriber(modid = LDLib2.MOD_ID)
public final class MPServerBootstrap {
    public static final String SCENARIO_READY_RPC = "ldlib2:mptest_scenario_ready";

    @Nullable
    private static MPServerRunner runner;

    private MPServerBootstrap() {
    }

    /** Inert outside an explicitly armed MP test run. Uses the normal game connection. */
    @RPCPacket(SCENARIO_READY_RPC)
    public static void scenarioReady(RPCSender sender, String scenario) {
        var player = sender.asPlayer();
        if (runner != null && player != null) runner.onClientReady(player, scenario);
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!Platform.isDevEnv()) return;
        var config = MPRunConfig.fromSystemProperties();
        if (config == null || !config.isServer()) return;
        runner = new MPServerRunner(config, event.getServer());
        runner.start();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
        if (runner != null) {
            runner.tick();
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        if (runner != null) {
            runner.close();
            runner = null;
        }
    }
}
