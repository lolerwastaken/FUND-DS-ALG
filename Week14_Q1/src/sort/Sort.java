package sort;

public class Sort {
	//Hint: You can create other methods and then use sortFrequency to call them.

	public static int[] sortFrequency(int[] x) {
        // count frequency of each value in array "x"
        int[] count = new int[11];
        for (int value : x) count[value]++;

        // build Pair array for values in array (no dupes)
        int size = 0;
        for (int v = 1; v <= 10; v++)
            if (count[v] > 0) size++;

        Pair[] pair = new Pair[size];

        int idx = 0;
        for (int v = 1; v <= 10; v++) {
            if (count[v] > 0)
                pair[idx++] = new Pair(v, count[v]);
        }

        // sort pair using any kind of sort (in this case: insertion sort)
        insertionSort(pair);

        // extract values to get the result
        int[] result = new int[size];

        for (int i = 0; i < size; i++)
            result[i] = pair[i].value;

        return result;
	}

    public static void insertionSort(Pair[] array) {
        int index;
        for (int numSorted = 1; numSorted < array.length; numSorted++) {
            Pair temp = array[numSorted];
            for (index = numSorted; index > 0; index--) {
                if (temp.comesBefore(array[index - 1]))
                    array[index] = array[index - 1];
                else
                    break;
            }
            array[index] = temp;
        }
    }
}
