package Test;

import BST.BST;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Grader for recursive floor/ceiling on the BST. */
public class FloorCeilingTest {
    private BST build(int... xs) { BST t = new BST(); for (int x : xs) t.insert(x); return t; }

    @Test
    public void testFloorExactAndBetween() {
        BST t = build(10,20,30,40,50);
        assertEquals(30, t.floor(30));     // exact
        assertEquals(30, t.floor(35));     // between 30 and 40
        assertEquals(50, t.floor(999));    // above max
    }

    @Test
    public void testFloorBelowMinIsNull() {
        BST t = build(10,20,30);
        assertNull(t.floor(5));
    }

    @Test
    public void testCeilingExactAndBetween() {
        BST t = build(10,20,30,40,50);
        assertEquals(30, t.ceiling(30));   // exact
        assertEquals(40, t.ceiling(35));   // between 30 and 40
        assertEquals(10, t.ceiling(-5));   // below min
    }

    @Test
    public void testCeilingAboveMaxIsNull() {
        BST t = build(10,20,30);
        assertNull(t.ceiling(99));
    }

    @Test
    public void testEmptyTree() {
        BST t = new BST();
        assertNull(t.floor(5));
        assertNull(t.ceiling(5));
    }

    @Test
    public void testAgainstSortedReference() {
        int[] keys = {15, 6, 23, 4, 7, 71, 50, 5};
        BST t = build(keys);
        java.util.Arrays.sort(keys);
        for (int x = 0; x <= 80; x++) {
            Integer ef = null, ec = null;
            for (int k : keys) { if (k <= x) ef = k; }
            for (int k : keys) { if (k >= x) { ec = k; break; } }
            assertEquals(ef, t.floor(x),  "floor("+x+")");
            assertEquals(ec, t.ceiling(x),"ceiling("+x+")");
        }
    }
}
