package com.lowdragmc.lowdraglib2.test.ui;

import com.lowdragmc.lowdraglib2.gui.sync.bindings.impl.DataBindingBuilder;
import com.lowdragmc.lowdraglib2.LDLib2;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.elements.BindableValue;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Button;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import com.lowdragmc.lowdraglib2.gui.ui.style.StylesheetManager;
import com.lowdragmc.lowdraglib2.registry.RegistrationEnvironment;
import com.lowdragmc.lowdraglib2.registry.annotation.LDLRegister;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/** An opening snapshot larger than both Forge's open-menu and vanilla custom-payload limits. */
@LDLRegister(name = "ui_large_initial", registry = "ldlib2:menu_test", environment = RegistrationEnvironment.DEV_ONLY)
public final class TestLargeInitialMenu implements IMenuTest {
    public static final int PAYLOAD_BYTES = 1024 * 1024 + 613;
    private CompoundTag payload = new CompoundTag();
    public int counter;
    public int payloadWrites;
    public int payloadReceives;
    public int localClicks;
    public int serverClicks;
    public int counterWrites;
    public int counterReceives;

    @Override
    public void init(Player player) {
        if (!player.level().isClientSide) {
            payload.putByteArray("bytes", expectedBytes());
            payload.putInt("tail", 0x13579BDF);
            counter = 17;
        }
    }

    public static byte[] expectedBytes() {
        byte[] bytes = new byte[PAYLOAD_BYTES];
        int state = 0x6A09E667;
        for (int i = 0; i < bytes.length; i++) {
            state ^= state << 13;
            state ^= state >>> 17;
            state ^= state << 5;
            bytes[i] = (byte) state;
        }
        return bytes;
    }

    public CompoundTag receivedPayload() {
        return payload;
    }

    @Override
    public ModularUI createUI(Player player) {
        var root = new UIElement().layout(l -> l.width(240).paddingAll(8).gapAll(4)).addClass("panel_bg");
        root.addChildren(
                new Label().setText("Fragmented initial menu snapshot"),
                new BindableValue<Tag>().bind(DataBindingBuilder.tagS2C(() -> payload)
                        .name("large_initial_payload")
                        .onAfterSync(value -> payloadWrites++)
                        .onRemoteSyncReceived(value -> {
                            payloadReceives++;
                            payload = (CompoundTag) value;
                        }).build()),
                new Label().bind(DataBindingBuilder.componentS2C(() -> Component.literal("counter=" + counter))
                        .name("counter_after_large_payload")
                        .onAfterSync(value -> {
                            counterWrites++;
                            LDLib2.LOGGER.info("[large-menu] {} wrote {} (writes={})",
                                    player.getGameProfile().getName(), value.getString(), counterWrites);
                        })
                        .onRemoteSyncReceived(value -> {
                            counterReceives++;
                            LDLib2.LOGGER.info("[large-menu] {} received {} (receives={})",
                                    player.getGameProfile().getName(), value.getString(), counterReceives);
                        })
                        .build()).setId("large_counter"),
                new Button().setText("Increment on server")
                        .setOnClick(e -> localClicks++)
                        .setOnServerClick(e -> {
                            serverClicks++;
                            counter++;
                            LDLib2.LOGGER.info("[large-menu] {} server click {}: counter={}",
                                    player.getGameProfile().getName(), serverClicks, counter);
                        }).setId("large_increment"));
        return ModularUI.of(UI.of(root, StylesheetManager.MODERN), player);
    }
}
