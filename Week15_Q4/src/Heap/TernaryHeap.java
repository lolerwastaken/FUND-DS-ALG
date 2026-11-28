package Heap;

public class TernaryHeap {
    public int[] mData;
    public int size = 0;

    public TernaryHeap() {
        final int DEFAULT_CAPACITY = 31;
        mData = new int[DEFAULT_CAPACITY];
    } // default constructor

    public boolean isEmpty() {
        return size == 0;
    }

    // For TestHeap.java
    public void add(int element) {
        if (++size == mData.length) {
            int[] newHeap = new int[2 * mData.length];
            System.arraycopy(mData, 0, newHeap, 0, size);
            mData = newHeap;
        }
        mData[size - 1] = element;
        percolateUp();

    }

    // Same as Heap.java, but parent node's positioned is changed to (i - 1) / 3. (i = child)
    protected void percolateUp() {
        int parent;
        int child = size - 1;
        int temp;
        while (child > 0) {
            parent = (child - 1) / 3; // For ternary heap

            if (mData[parent] <= mData[child])
                break;

            temp = mData[parent];
            mData[parent] = mData[child];
            mData[child] = temp;
            child = parent;
        }
    }

    public int top() throws Exception {
        if (size == 0)
            throw new Exception("Empty");
        return mData[0];
    }

    // pop method remains the same
    public int pop() throws Exception {
        if (size == 0)
            throw new Exception("Priority queue empty.");
        int minElem = mData[0];
        mData[0] = mData[size - 1];
        size--;
        percolateDown(0);
        return minElem;
    }

    // Position of child node is 3*i+1, 3*i+2, 3*i+3
    protected void percolateDown(int start) {
        int parent = start;
        int firstChild = 3 * parent + 1; // Change position to (3*i)+1
        int temp;

        while (firstChild < size) {
            int minChild = firstChild;

            // Split into two more branches, for other child nodes
            if ((firstChild + 1 < size) && (mData[minChild] > mData[firstChild + 1]))
                minChild = firstChild + 1; // minimum child node is the second child

            if ((firstChild + 2 < size) && (mData[minChild] > mData[firstChild + 2]))
                minChild = firstChild + 2; // minimum child node is the third child

            if (mData[parent] <= mData[minChild])
                break;

            temp = mData[minChild];
            mData[minChild] = mData[parent];
            mData[parent] = temp;
            parent = minChild;
            firstChild = 3 * parent + 1;
        }
    }

    public int size() {
        // TODO Auto-generated method stub
        return size;
    }
}
