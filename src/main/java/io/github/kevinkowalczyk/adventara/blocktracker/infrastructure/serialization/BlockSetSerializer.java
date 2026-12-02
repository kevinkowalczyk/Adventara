package io.github.kevinkowalczyk.adventara.blocktracker.infrastructure.serialization;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;

import java.nio.ByteBuffer;

public class BlockSetSerializer {

    private BlockSetSerializer() {
    }

    public static byte[] serialize(IntSet blocks) {
        ByteBuffer buffer = ByteBuffer.allocate(
                Integer.BYTES + blocks.size() * Integer.BYTES
        );

        buffer.putInt(blocks.size());

        for (int block : blocks) {
            buffer.putInt(block);
        }

        return buffer.array();
    }

    public static IntSet deserialize(byte[] data) {
        ByteBuffer buffer = ByteBuffer.wrap(data);

        int size = buffer.getInt();

        IntSet blocks = new IntOpenHashSet(size);

        for (int i = 0; i < size; i++) {
            blocks.add(buffer.getInt());
        }

        return blocks;
    }
}