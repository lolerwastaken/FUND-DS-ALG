package SepChainingHashTable;

import PointList.Point;

public class SepChainingPoints2 extends SepChainingPoints {
	//Implement this method. 
		public boolean isCrossRoad(Point p) throws Exception {
            add(p);
            if (pointValueExist(p)) return true;
            else return false;
		}
}
