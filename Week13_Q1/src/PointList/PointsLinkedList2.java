package PointList;
import Iterator.PointListIterator;

public class PointsLinkedList2 extends PointsLinkedList {
	// Write this method
		// Find if there is a point in a linked list with the same value as p,
		// but with different nextValue or different preValue

		public boolean pointValueExist(Point p) throws Exception {
			PointListNode current = header.nextNode;
            while (current != null && current != header) {
                Point currentData = current.data;
                if (currentData != null && currentData.value == p.value &&
                        ((currentData.nextValue != p.nextValue) || (currentData.preValue != p.preValue))) return true;
                current = current.nextNode;
            }
			return false;
		}
	
	
}
