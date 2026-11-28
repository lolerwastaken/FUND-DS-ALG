package Huffman;

public interface PriorityQ {
	// Postcondition: return the number of 
	// items in this priority queue. 
	public int size();
	
	// Postcondition: return true if this priority 
	// queue does not store any item, otherwise return false. 
	public boolean isEmpty();
	
	// Postcondition: element is 
	// added to priority queue. 
	public void add(Object element) throws Exception;

	// Throws NoSuchElementException if heap is empty. 
	// Postcondition: return the most important object. 
	public Object top() throws Exception;
	
	// Throws NoSuchElementException if heap is empty. 
	// Postcondition: remove and return the most important object
	public Object pop() throws Exception;
}
