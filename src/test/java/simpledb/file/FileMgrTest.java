package simpledb.file;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class FileMgrTest {

    private static final int BLOCK_SIZE = 400;

    // JUnit creates a fresh empty folder before each test and deletes it afterwards.
    @TempDir
    Path tempDir;

    private FileMgr newFileMgr() throws IOException {
        return new FileMgr(tempDir.resolve("db").toFile(), BLOCK_SIZE);
    }

    @Test
    void writesPageAndReadsItBack() throws IOException {
        FileMgr fm = newFileMgr();
        BlockId block = new BlockId("testfile", 2);

        String text = "abcdefghijklm";
        int textOffset = 88;
        int numberOffset = textOffset + Page.maxLength(text.length());

        Page written = new Page(fm.blockSize());
        written.setString(textOffset, text);
        written.setInt(numberOffset, 345);
        fm.write(block, written);

        Page read = new Page(fm.blockSize());
        fm.read(block, read);

        assertEquals(text, read.getString(textOffset));
        assertEquals(345, read.getInt(numberOffset));
    }

    @Test
    void blocksDoNotOverwriteEachOther() throws IOException {
        FileMgr fm = newFileMgr();
        BlockId block0 = new BlockId("testfile", 0);
        BlockId block1 = new BlockId("testfile", 1);

        Page page = new Page(fm.blockSize());
        page.setInt(0, 111);
        fm.write(block0, page);
        page.setInt(0, 222);
        fm.write(block1, page);

        Page read = new Page(fm.blockSize());
        fm.read(block0, read);
        assertEquals(111, read.getInt(0));
        fm.read(block1, read);
        assertEquals(222, read.getInt(0));
    }

    @Test
    void newFileHasZeroBlocks() throws IOException {
        FileMgr fm = newFileMgr();

        assertEquals(0, fm.length("newfile"));
    }

    @Test
    void writingPastTheEndGrowsTheFile() throws IOException {
        FileMgr fm = newFileMgr();

        // Writing block 2 into an empty file fills blocks 0 and 1 with zeros.
        fm.write(new BlockId("testfile", 2), new Page(fm.blockSize()));

        assertEquals(3, fm.length("testfile"));
    }

    @Test
    void appendAddsBlocksInOrder() throws IOException {
        FileMgr fm = newFileMgr();

        BlockId first = fm.append("testfile");
        BlockId second = fm.append("testfile");

        assertEquals(new BlockId("testfile", 0), first);
        assertEquals(new BlockId("testfile", 1), second);
        assertEquals(2, fm.length("testfile"));
        assertEquals(2L * BLOCK_SIZE, new File(tempDir.resolve("db").toFile(), "testfile").length());
    }

    @Test
    void appendedBlockIsAllZeros() throws IOException {
        FileMgr fm = newFileMgr();
        BlockId block = fm.append("testfile");

        Page read = new Page(fm.blockSize());
        fm.read(block, read);

        for (int offset = 0; offset < BLOCK_SIZE; offset += Integer.BYTES) {
            assertEquals(0, read.getInt(offset), "non-zero bytes at offset " + offset);
        }
    }

    @Test
    void readingPastTheEndClearsOldPageContents() throws IOException {
        FileMgr fm = newFileMgr();

        // The page holds leftover data from earlier use...
        Page page = new Page(fm.blockSize());
        page.setInt(0, 999);

        // ...then we read a block that doesn't exist yet.
        fm.read(new BlockId("emptyfile", 5), page);

        // The old 999 must not leak through.
        assertEquals(0, page.getInt(0));
    }

    @Test
    void dataSurvivesRestart() throws IOException {
        BlockId block = new BlockId("testfile", 0);

        FileMgr first = newFileMgr();
        Page page = new Page(first.blockSize());
        page.setString(0, "still here");
        first.write(block, page);

        // A second FileMgr on the same folder acts like restarting the database.
        FileMgr second = newFileMgr();
        Page read = new Page(second.blockSize());
        second.read(block, read);

        assertEquals("still here", read.getString(0));
    }

    @Test
    void reportsWhetherDatabaseIsNew() throws IOException {
        assertTrue(newFileMgr().isNew());
        assertFalse(newFileMgr().isNew());
    }

    @Test
    void deletesTempFilesOnStartup() throws IOException {
        File dbDir = tempDir.resolve("db").toFile();
        newFileMgr();

        File tempFile = new File(dbDir, "temp123");
        File tableFile = new File(dbDir, "student.tbl");
        Files.writeString(tempFile.toPath(), "leftover");
        Files.writeString(tableFile.toPath(), "keep me");

        newFileMgr();

        assertFalse(tempFile.exists());
        assertTrue(tableFile.exists());
    }

    @Test
    void rejectsNonPositiveBlockSize() {
        File dbDir = tempDir.resolve("db").toFile();

        assertThrows(IllegalArgumentException.class, () -> new FileMgr(dbDir, 0));
        assertThrows(IllegalArgumentException.class, () -> new FileMgr(dbDir, -1));
    }
}
