package Tree;

public class Treap {
    public TreapNode root;
    public int size;

    public Treap() {
        root = null;
        size = 0;
    }

    public TreapNode insert(int v, int h) {
        TreapNode parent = null;
        TreapNode temp = root;

        // 1. BST search for insertion point (ordered by bstValue)
        while (temp != null) {
            if (v == temp.bstValue) {
                // Duplicate (bstValue, heapValue) pair: do nothing and return null
                return null;
            } else if (v < temp.bstValue) {
                parent = temp;
                temp = temp.left;
            } else {
                parent = temp;
                temp = temp.right;
            }
        }

        // 2. Create and attach the new TreapNode as leaf node (no child nopdes)
        TreapNode newNode = new TreapNode(v, h, null, null, parent);
        if (parent == null) {
            root = newNode;
        } else if (v < parent.bstValue) {
            parent.left = newNode;
        } else {
            parent.right = newNode;
        }
        size++; // Increment tree size by 1

        // 3. Rotate newNode up while heapValue is smaller than its parent's heapValue
        while ( (newNode.parent != null) && (newNode.heapValue < newNode.parent.heapValue) )  {
            TreapNode p = newNode.parent;
            TreapNode gp = p.parent;

            if (p.left == newNode) {
                TreapNode rotatedSubtree = rotateLeftChild(p); // Right rotation (newNode is the left child of p)
                if (gp == null) {
                    root = rotatedSubtree;
                } else if (gp.left == p) {
                    gp.left = rotatedSubtree;
                } else {
                    gp.right = rotatedSubtree;
                }
            } else {
                TreapNode rotatedSubtree = rotateRightChild(p); // Left rotation (newNode is the right child of p)
                if (gp == null) {
                    root = rotatedSubtree;
                } else if (gp.left == p) {
                    gp.left = rotatedSubtree;
                } else {
                    gp.right = rotatedSubtree;
                }
            }
        }
        return newNode;
    }

    // Rotate methods same as the ones in AVLTree, just without updateHeight
    private TreapNode rotateLeftChild(TreapNode n) {
        TreapNode l = n.left;
        TreapNode lr = l.right; // can be null

        n.left = lr;
        if (lr != null) {
            lr.parent = n;
        }

        l.right = n;
        l.parent = n.parent;
        n.parent = l;

        return l;
    }

    private TreapNode rotateRightChild(TreapNode n) {
        TreapNode r = n.right;
        TreapNode rl = r.left; // can be null

        n.right = rl;
        if (rl != null) {
            rl.parent = n;
        }

        r.left = n;
        r.parent = n.parent;
        n.parent = r;

        return r;
    }
}
