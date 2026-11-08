package BST;

import Iterator.Iterator;
import Iterator.TreeIterator;

/**
 * A binary search tree implemented RECURSIVELY, with parent pointers.
 *
 * The recursive shape of insert/remove follows the recursive definition of a
 * BST: "to insert into a tree, insert into the correct subtree." Each call
 * returns the (possibly new) root of the subtree it worked on, and the caller
 * re-attaches it — that single convention keeps the child links correct. The
 * trickier responsibility is keeping the PARENT pointers correct too, which is
 * what the deletion code below is careful about.
 */
public class BST {
    public int size;
    public BSTNode root;

    public BST() { root = null; size = 0; }
    public BST(BSTNode root, int size) { this.root = root; this.size = size; }

    public boolean isEmpty() { return size == 0; }
    public void makeEmpty() { root = null; size = 0; }
    public int getSize() { return size; }

    // ---- given: iterative search ----
    public Iterator find(int v) {
        BSTNode t = root;
        // if/else, not ?: — the Eclipse compiler emits an invalid stack map for the ternary here
        while (t != null && t.data != v) {
            if (v < t.data) t = t.left;
            else t = t.right;
        }
        return (t == null) ? null : new TreeIterator(t);
    }

    // ---- given: minimum node of a subtree (used by deletion) ----
    BSTNode findMinNode(BSTNode n) {
        if (n == null) return null;
        while (n.left != null) n = n.left;
        return n;
    }

    // ---- given: height (recursive) ----
    public int height() { return height(root); }
    private int height(BSTNode n) {
        if (n == null) return -1;
        return 1 + Math.max(height(n.left), height(n.right));
    }

   
    /** Recursive insert. Duplicates are ignored. */
    public BSTNode insert(int v) { root = insert(v, root, null); return root; }

    BSTNode insert(int v, BSTNode n, BSTNode parent) {
        if (n == null) {
            n = new BSTNode(v, null, null, parent);
            size++;
        } else if (v < n.data) {
            n.left = insert(v, n.left, n);
        } else if (v > n.data) {
            n.right = insert(v, n.right, n);
        }
        return n;
    }

    /** Recursive delete handling all three cases; keeps parent pointers correct. */
    public BSTNode remove(int v) { root = remove(v, root, null); return root; }

    BSTNode remove(int v, BSTNode n, BSTNode parent) {
        if (n == null) {
            // not found: nothing to remove
        } else if (v < n.data) {
            n.left = remove(v, n.left, n);
        } else if (v > n.data) {
            n.right = remove(v, n.right, n);
        } else {
            // found the node to delete
            if (n.left == null && n.right == null) {            // leaf
                n.parent = null;
                n = null;
                size--;
            } else if (n.right == null) {                       // only a left child
                BSTNode child = n.left;
                child.parent = parent;
                n.parent = null; n.left = null;
                n = child;
                size--;
            } else if (n.left == null) {                        // only a right child
                BSTNode child = n.right;
                child.parent = parent;
                n.parent = null; n.right = null;
                n = child;
                size--;
            } else {                                            // two children
                BSTNode successor = findMinNode(n.right);        // smallest in right subtree
                n.data = successor.data;                         // copy value up
                n.right = remove(successor.data, n.right, n);    // delete the successor node
            }
        }
        return n;
    }

    /** Recursive in-order traversal -> sorted array (used by the grader). */
    public int[] inorder() {
        int[] out = new int[size];
        inorder(root, out, new int[]{0});
        return out;
    }
    private void inorder(BSTNode n, int[] out, int[] idx) {
        if (n == null) return;
        inorder(n.left, out, idx);
        out[idx[0]++] = n.data;
        inorder(n.right, out, idx);
    }

    // ================= students implement below =================

    /** Largest key <= x, or null if no such key exists. Recursive. */
    public Integer floor(int x) { return floor(root, x); }
    private Integer floor(BSTNode n, int x) {
        // TODO: largest key <= x (recursive)
        if (n == null) return null;
        else if (n.data == x) return n.data;
        else if (n.data > x) return floor(n.left, x);

        Integer right = floor(n.right, x);
        if (right != null) return right;
        return n.data;
    }

    /** Smallest key >= x, or null if no such key exists. Recursive. */
    public Integer ceiling(int x) { return ceiling(root, x); }
    private Integer ceiling(BSTNode n, int x) {
        // TODO: smallest key >= x (recursive)
        if (n == null) return null;
        else if (n.data == x) return n.data;
        else if (n.data < x) return ceiling(n.right, x);

        Integer left = ceiling(n.left, x);
        if (left != null) return left;
        return n.data;
    }
}
