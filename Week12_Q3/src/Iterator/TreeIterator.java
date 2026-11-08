package Iterator;

import BST.BSTNode;

// Given. A minimal iterator that simply points at one node.
public class TreeIterator implements Iterator {
    public BSTNode currentNode;

    public TreeIterator(BSTNode n) { currentNode = n; }

    public boolean hasNext() { return currentNode != null; }

    // Returns the data at the current node (does not advance).
    public int next() { return currentNode.data; }

    public int retrieve() { return currentNode.data; }
}
