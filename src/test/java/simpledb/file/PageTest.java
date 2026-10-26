
package simpledb.file;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PageTest {

    @Test
    void storesAndReadsIntegers() {
        Page page = new Page(400);

        page.setInt(0, 42);

        assertEquals(42, page.getInt(0));
    }

    @Test
    void storesAndReadsStrings() {
        Page page = new Page(400);

        page.setString(0, "cat");

        assertEquals("cat", page.getString(0));
    }

    @Test
    void storesDifferentValuesAtDifferentOffsets() {
        Page page = new Page(400);

        String name = "Alice";
        int nameOffset = 0;
        int ageOffset = Page.maxLength(name.length());

        page.setString(nameOffset, name);
        page.setInt(ageOffset, 25);

        assertEquals(name, page.getString(nameOffset));
        assertEquals(25, page.getInt(ageOffset));
    }
}
