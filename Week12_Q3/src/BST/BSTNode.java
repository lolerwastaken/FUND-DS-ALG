package BST;

// Given. Do not modify.
public class BSTNode {
    public int data;
    public BSTNode left;
    public BSTNode right;
    public BSTNode parent;

    public BSTNode(int data) { this(data, null, null, null); }

    public BSTNode(int data, BSTNode left, BSTNode right, BSTNode parent) {
        this.data = data;
        this.left = left;
        this.right = right;
        this.parent = parent;
    }
}
