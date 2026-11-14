package simpledb.file;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.util.HashMap;
import java.util.Map;

public class FileMgr {
    private final File dbDirectory;
    private final int blockSize;
    private final boolean isNew;
    private final Map<String, RandomAccessFile> openFiles = new HashMap<>();

    public FileMgr(File dbDirectory, int blockSize) throws IOException {
        if(blockSize <= 0) {
            throw new IllegalArgumentException("Block size must be positive");
        }

        this.dbDirectory = dbDirectory;
        this.blockSize = blockSize;
        this.isNew = !dbDirectory.exists();

        if(isNew && !dbDirectory.mkdirs()) {
            throw new IOException("Could not create database directory: " + dbDirectory);
        }

        if(!dbDirectory.isDirectory()) {
            throw new IOException(("Database path is not directory: " + dbDirectory));
        }

        File[] files = dbDirectory.listFiles();
        if(files != null) {
            for(File file : files) {
                if(file.isFile() && file.getName().startsWith("temp")) {
                    if(!file.delete()) {
                        throw new IOException("Could not delete temporary file: " + file);
                    }
                }
            }
        }
    }

    public boolean isNew() {
        return isNew;
    }

    public int blockSize() {
        return blockSize;
    }

    public synchronized void read(BlockId block, Page page) throws IOException {
        RandomAccessFile file = getFile(block.fileName());
        FileChannel channel = file.getChannel();
        long position = (long) block.number() * blockSize;
        ByteBuffer buffer = page.contents();

        buffer.clear();
        while(buffer.hasRemaining()) {
            buffer.put((byte) 0);
        }

        buffer.flip();

        int totalRead = 0;

        while(buffer.hasRemaining()) {
            int byteRead = channel.read(buffer, position + totalRead);
            if(byteRead < 0) {
                break;
            }
//            if(byteRead == 0) {
//                continue;
//            }

            totalRead += byteRead;
        }
        buffer.position(0);
    }

    public synchronized void write(BlockId block, Page page) throws IOException {
        RandomAccessFile file = getFile(block.fileName());
        FileChannel channel = file.getChannel();
        long position = (long) block.number() * blockSize;
        ByteBuffer buffer = page.contents();

        int totalWritten = 0;
        while (buffer.hasRemaining()) {
            totalWritten += channel.write(buffer, position + totalWritten);
        }
        buffer.position(0);
    }

    private RandomAccessFile getFile(String fileName) throws IOException {
        RandomAccessFile f = openFiles.get(fileName);
        if(f == null) {
            File dbTable = new File(dbDirectory, fileName);
            f = new RandomAccessFile(dbTable, "rws");
            openFiles.put(fileName, f);
        }
        return f;
    }

    public synchronized int length(String fileName) throws IOException{
        RandomAccessFile f = getFile(fileName);
        return (int) (f.length() / blockSize);
    }

    public synchronized BlockId append(String filename) throws IOException {
        int newBlockNumber = length(filename);
        BlockId block = new BlockId(filename, newBlockNumber);

        ByteBuffer buffer = ByteBuffer.wrap(new byte[blockSize]);
        FileChannel channel = getFile(filename).getChannel();
        long position = (long) block.number() * blockSize;

        int totalWritten = 0;
        while (buffer.hasRemaining()) {
            totalWritten += channel.write(buffer, position + totalWritten);
        }
        return block;
    }

}
