package sort;

public class Pair {
	public int value;
	public int freq;
	
	public Pair(int v, int f) {
		value = v;
		freq = f;
	}
	
	//Additional method(s) can be written below.

    // if this pair comes before other pair, return true.
    // value w/ higher frequency comes first
    // if equal frequency, then the smaller value is first
    // this will be used for the sorting method
    public boolean comesBefore(Pair other) {
        if (this.freq != other.freq)
            return (this.freq > other.freq);

        return (this.value < other.value);
    }
}
