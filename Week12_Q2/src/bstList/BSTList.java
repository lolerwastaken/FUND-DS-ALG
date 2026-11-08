package bstList;

import java.util.ArrayList;

public class BSTList {
	public BSTNodeList root;
	public int size;

	public BSTList() {
		root = null;
		size = 0;
	}

	public BSTList(BSTNodeList root, int size) {
		this.root = root;
		this.size = size;
	}

	public boolean isEmpty() {
		return size == 0;
	}

	public void makeEmpty() {
		root = null;
		size = 0;
	}

	public BSTNodeList find(Pairdata v) {
		//TODO: implement this method
        BSTNodeList temp = root;

        while (temp != null) {
            int nodeFirst = temp.dataList.getFirst().first;
            if (temp.dataList.contains(v)) {
                return temp;
            } else if (v.first < nodeFirst) {
                temp = temp.left;
            } else {
                temp = temp.right;
            }
        }

        return null;
	}

	public BSTNodeList insert(Pairdata v) {
        //TODO: implement this method
        BSTNodeList temp = root;

        while (true) {
            int nodeFirst = temp.dataList.getFirst().first;

            if (v.first < nodeFirst) {
                if (temp.left == null) {
                    BSTNodeList n = new BSTNodeList();
                    n.dataList.add(v);
                    n.parent = temp;
                    temp.left = n;
                    size++;
                    return root;
                }
                temp = temp.left;

            } else if (v.first > nodeFirst) {
                if (temp.right == null) {
                    BSTNodeList n = new BSTNodeList();
                    n.dataList.add(v);
                    n.parent = temp;
                    temp.right = n;
                    size++;
                    return root;
                }
                temp = temp.right;

            } else {
                if (!temp.dataList.contains(v)) {
                    temp.dataList.add(v);
                    size++;
                }
                return root;
            }
        }
	}
}
