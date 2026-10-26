package simpledb.file;
import java.util.Objects;

public class BlockId {
    private final String fileName;
    private final int blockNumber;

    public BlockId(String fileName, int blockNumber) {
        if(fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("Filename cannot be empty");
        }
        if(blockNumber < 0) {
            throw new IllegalArgumentException("Block number cannot be negative");
        }

        this.blockNumber = blockNumber;
        this.fileName = fileName;
    }

    public String fileName() {
        return fileName;
    }

    public int number() {
        return blockNumber;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }

        if (!(obj instanceof BlockId other)) {
            return false;
        }

        return blockNumber == other.blockNumber
                && fileName.equals(other.fileName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(fileName, blockNumber);
    }

    @Override
    public String toString() {
        return "[file " + fileName + ", block " + blockNumber + "]";
    }

}
