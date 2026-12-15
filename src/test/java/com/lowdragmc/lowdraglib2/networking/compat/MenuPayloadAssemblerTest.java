package com.lowdragmc.lowdraglib2.networking.compat;

import org.junit.jupiter.api.Test;
import java.util.Arrays;
import static org.junit.jupiter.api.Assertions.*;

class MenuPayloadAssemblerTest {
    @Test
    void carriesFactoryBytesAndInitialStateBeyondBothOldPacketLimits() {
        byte[] expected = new byte[1024 * 1024 + 613];
        for (int i = 0; i < expected.length; i++) expected[i] = (byte)(i * 31);
        var assembler = new MenuPayloadAssembler();
        byte[] complete = null;
        for (int offset = 0; offset < expected.length; offset += MenuPayloadAssembler.FRAGMENT_BYTES) {
            int end = Math.min(expected.length, offset + MenuPayloadAssembler.FRAGMENT_BYTES);
            complete = assembler.accept(7, expected.length, offset, Arrays.copyOfRange(expected, offset, end));
            if (end < expected.length) assertNull(complete, "the menu must not open with incomplete initial state");
        }
        assertArrayEquals(expected, complete, "factory prefix and initial fields must retain their order and every byte");
    }

    @Test
    void rejectsGapsMismatchedTransfersAndOversizedDeclarations() {
        var assembler = new MenuPayloadAssembler();
        assembler.accept(1, 8, 0, new byte[4]);
        assertThrows(IllegalArgumentException.class, () -> assembler.accept(2, 8, 4, new byte[4]));
        assertThrows(IllegalArgumentException.class, () -> assembler.accept(1, 8, 5, new byte[3]));
        assertThrows(IllegalArgumentException.class, () -> assembler.accept(1, 9, 4, new byte[4]));
        assertThrows(IllegalArgumentException.class, () -> assembler.accept(1, MenuPayloadAssembler.MAX_BYTES + 1, 0, new byte[1]));
        assertThrows(IllegalArgumentException.class, () -> assembler.accept(1, 1, 0, new byte[2]));
        assertThrows(IllegalArgumentException.class, () -> assembler.accept(1, 1, 0, new byte[0]));
    }

    @Test
    void aNewOpenReplacesAnIncompleteOldMenuWithoutMixingBytes() {
        var assembler = new MenuPayloadAssembler();
        assertNull(assembler.accept(1, 8, 0, new byte[]{1, 2}));
        assertArrayEquals(new byte[]{7, 8, 9}, assembler.accept(2, 3, 0, new byte[]{7, 8, 9}));
        assertThrows(IllegalArgumentException.class, () -> assembler.accept(1, 8, 2, new byte[6]));
    }

    @Test
    void emptyMenusCompleteAndDisconnectDiscardsPendingState() {
        var assembler = new MenuPayloadAssembler();
        assertArrayEquals(new byte[0], assembler.accept(1, 0, 0, new byte[0]));
        assertNull(assembler.accept(2, 8, 0, new byte[4]));
        assembler.reset();
        assertThrows(IllegalArgumentException.class, () -> assembler.accept(2, 8, 4, new byte[4]));
    }
}
