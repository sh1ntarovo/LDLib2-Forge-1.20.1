package com.lowdragmc.lowdraglib2.networking.compat;

/** Reassembles ordered menu fragments without relying on Forge's 32 KiB OpenContainer packet. */
public final class MenuPayloadAssembler {
    // Each fragment stays far below Minecraft 1.20.1's 1 MiB clientbound custom-payload limit.
    public static final int FRAGMENT_BYTES = 64 * 1024;
    // A bounded allocation also makes malformed declarations fail before allocating arbitrary memory.
    public static final int MAX_BYTES = 16 * 1024 * 1024;
    private int transferId;
    private byte[] data;
    private int received;

    public static void validateSize(int length) {
        if (length < 0 || length > MAX_BYTES)
            throw new IllegalArgumentException("Modular UI initial data is " + length + " bytes; maximum is " + MAX_BYTES);
    }

    public byte[] accept(int id, int total, int offset, byte[] fragment) {
        validateSize(total);
        if (fragment.length > FRAGMENT_BYTES || offset < 0 || offset > total
                || fragment.length > total - offset || (fragment.length == 0 && total != 0))
            throw new IllegalArgumentException("Invalid Modular UI fragment bounds");
        if (offset == 0) {
            transferId = id;
            data = new byte[total];
            received = 0;
        }
        if (data == null || transferId != id || data.length != total || received != offset)
            throw new IllegalArgumentException("Out-of-order Modular UI fragment");
        System.arraycopy(fragment, 0, data, offset, fragment.length);
        received += fragment.length;
        if (received != total) return null;
        byte[] complete = data;
        reset();
        return complete;
    }

    public void reset() { data = null; received = 0; }
}
