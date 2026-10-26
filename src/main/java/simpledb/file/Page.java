package simpledb.file;

import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public class Page {
    private static final Charset CHARSET = StandardCharsets.US_ASCII;

    private final ByteBuffer contents;

    public Page(int blockSize) {
        contents = ByteBuffer.allocateDirect(blockSize);
    }

    public Page(byte[] bytes) {
        contents = ByteBuffer.wrap(bytes);
    }

    public void setInt(int offset, int value) {
        contents.putInt(offset, value);
    }

    public int getInt(int offset) {
        return contents.getInt(offset);
    }

    public void setBytes(int offset, byte[] bytes) {
        contents.position(offset);
        contents.putInt(bytes.length);
        contents.put(bytes);
    }

    public byte[] getBytes(int offset) {
        contents.position(offset);
        int length = contents.getInt();
        byte[] bytes = new byte[length];
        contents.get(bytes);
        return bytes;
    }

    public void setString(int offset, String value) {
        setBytes(offset, value.getBytes(CHARSET));
    }

    public String getString(int offset) {
        return new String(getBytes(offset), CHARSET);
    }

    public static int maxLength(int stringLength) {
        return Integer.BYTES + (int) (CHARSET.newEncoder().maxBytesPerChar() * stringLength);
    }

    ByteBuffer contents() {
        contents.position(0);
        return contents;
    }

}