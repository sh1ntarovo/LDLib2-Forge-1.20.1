package com.lowdragmc.lowdraglib2.test.uitest.mp;

import com.lowdragmc.lowdraglib2.LDLib2;
import com.lowdragmc.lowdraglib2.gui.factory.PlayerUIMenuType;
import com.lowdragmc.lowdraglib2.gui.holder.ModularUIContainerMenu;
import com.lowdragmc.lowdraglib2.gui.holder.ModularUIContainerScreen;
import com.lowdragmc.lowdraglib2.registry.RegistrationEnvironment;
import com.lowdragmc.lowdraglib2.registry.annotation.LDLRegister;
import com.lowdragmc.lowdraglib2.test.ui.TestLargeInitialMenu;
import com.lowdragmc.lowdraglib2.uitest.ScenarioBuilder;
import com.lowdragmc.lowdraglib2.uitest.mp.MPScenario;
import com.lowdragmc.lowdraglib2.uitest.mp.MPScenarioBuilder;
import com.lowdragmc.lowdraglib2.uitest.mp.MPScenarioOptions;
import net.minecraft.world.entity.player.Player;

import java.util.Arrays;

/** Exercises fragmentation through a real server, channel codec, menu factory and two clients. */
@LDLRegister(name = "mp_large_initial_menu", group = "ldlib2", registry = MPScenario.REGISTRY,
        environment = RegistrationEnvironment.DEV_ONLY)
public final class MPLargeInitialMenuScenario implements MPScenario {
    @Override
    public void configure(MPScenarioOptions options) {
        options.clients("A", "B").tags("mp", "sync", "fragmentation");
    }

    private static TestLargeInitialMenu holder(Player player) {
        return (TestLargeInitialMenu) ((ModularUIContainerMenu) player.containerMenu).uiHolder;
    }

    @Override
    public void define(MPScenarioBuilder s) {
        s.server("open a snapshot above 1 MiB independently for both clients", sc -> {
            for (var player : sc.players()) {
                sc.check("large menu opened for " + player.getGameProfile().getName(),
                        PlayerUIMenuType.openUI(player, LDLib2.id("ui_large_initial")));
                sc.check("the large value was serialized in the opening snapshot", holder(player).payloadWrites == 1);
            }
        })
        .allClients("verify every byte and the field after the large payload", b -> Client.verifyAndInteract(b))
        .serverWaitUntil("both clients' clicks mutated their own authoritative menu", sc ->
                sc.players().stream().allMatch(player -> holder(player).counter == 18))
        .server("one click reached each authoritative menu", sc -> {
            for (var player : sc.players()) {
                var holder = holder(player);
                sc.check("server received one click for " + player.getGameProfile().getName(),
                        holder.serverClicks == 1, 1, holder.serverClicks);
            }
        })
        .allClients("ordinary sync updates both labels after the fragmented opening snapshot", b -> Client.verifyUpdated(b))
        .server("the large field was never resent as an ordinary oversized sync packet", sc -> {
            for (var player : sc.players()) {
                sc.check("only the initial snapshot serialized the large field", holder(player).payloadWrites == 1,
                        1, holder(player).payloadWrites);
                sc.check("counter serialized its initial and incremented values", holder(player).counterWrites == 2,
                        2, holder(player).counterWrites);
            }
        })
        // Deliberately leave a real menu open: the runner must deliver its close before
        // allowing the next scenario's server actions, even when the control hub is faster.
        .allClients("the two independent menus remain open for scenario handoff", b -> Client.verifyOpen(b));
    }

    /** Linked only when a client executes its segment; LocalPlayer must not verify on a server. */
    private static final class Client {
        private static void verifyOpen(ScenarioBuilder b) {
            b.awaitScreen(ModularUIContainerScreen.class)
                    .waitForText("#large_counter", "counter=18")
                    .step("a live menu will be cleaned up before the next scenario", ctx -> {
                        var player = ctx.requirePlayer();
                        ctx.check("client still has its large menu", player.containerMenu instanceof ModularUIContainerMenu
                                && ((ModularUIContainerMenu) player.containerMenu).uiHolder instanceof TestLargeInitialMenu);
                    });
        }

        private static void verifyAndInteract(ScenarioBuilder b) {
            b.awaitScreen(ModularUIContainerScreen.class)
                    .awaitModularUI()
                    .waitForText("#large_counter", "counter=17")
                    .step("initial payload has its full length and exact deterministic content", ctx -> {
                        var holder = holder(ctx.requirePlayer());
                        byte[] bytes = holder.receivedPayload().getByteArray("bytes");
                        ctx.check("full payload length", bytes.length == TestLargeInitialMenu.PAYLOAD_BYTES,
                                TestLargeInitialMenu.PAYLOAD_BYTES, bytes.length);
                        ctx.check("every payload byte arrived intact", Arrays.equals(bytes, TestLargeInitialMenu.expectedBytes()));
                        ctx.check("trailing NBT entry survived the final fragment", holder.receivedPayload().getInt("tail") == 0x13579BDF);
                        ctx.check("the initial value was received exactly once", holder.payloadReceives == 1, 1, holder.payloadReceives);
                    })
                    .click("#large_increment")
                    .step("the actual mouse press reached the button", ctx -> {
                        var holder = holder(ctx.requirePlayer());
                        ctx.check("one local click", holder.localClicks == 1, 1, holder.localClicks);
                    });
        }

        private static void verifyUpdated(ScenarioBuilder b) {
            b.waitForText("#large_counter", "counter=18")
                    .step("only the changed counter was received after the opening snapshot", ctx -> {
                        var holder = holder(ctx.requirePlayer());
                        ctx.check("counter received its initial and incremented values", holder.counterReceives == 2,
                                2, holder.counterReceives);
                        ctx.check("large field was still received only once", holder.payloadReceives == 1,
                                1, holder.payloadReceives);
                    })
                    .screenshot("large_initial_then_server_increment");
        }
    }
}
