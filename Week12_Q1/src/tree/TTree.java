package tree;

public class TTree {
	public Node[][] theArray;
	public int level; // what is the max level of the Tree
	public Node winner; // The node that stores the champion.

	public TTree(int level) {
		this.level = level;
		theArray = new Node[level + 1][];

		for (int i = 0; i <= level; i++) { // create all arrays
			theArray[i] = new Node[(int) Math.pow(2, level - i)];
		}

		for (int i = 0; i <= level; i++) { // create all default nodes inside arrays
			for (int j = 0; j < theArray[i].length; j++) {
				theArray[i][j] = new Node();
			}
		}

		for (int i = 0; i < level; i++) { // linked all nodes into a tree
			for (int j = 0, k = 0; j < theArray[i].length;) {
				theArray[i][j].down = theArray[i + 1][k];
				theArray[i][j + 1].down = theArray[i + 1][k];
				theArray[i + 1][k].upLeft = theArray[i][j];
				theArray[i + 1][k].upRight = theArray[i][j+1];
				j = j + 2;
				k++;
			}
		}

		winner = theArray[level][0];
	}

	public void predictResult() {
		//TODO: Implement this method.
        // Start loop from level 1 since level 0 will be inputted for winner prediction
        for (int i = 1; i <= level; i++) {
            // Go through each team in the current level
            for (int j = 0; j < theArray[i].length; j++) {
                Node currentTeam = theArray[i][j];
                Node leftTeam = currentTeam.upLeft;
                Node rightTeam = currentTeam.upRight;

                if (leftTeam.ranking < rightTeam.ranking) {
                    // If the left team is better in ranking, make it the current node
                    currentTeam.name = leftTeam.name;
                    currentTeam.ranking = leftTeam.ranking;
                } else {
                    // If the right team is better in ranking, make it the current node
                    currentTeam.name = rightTeam.name;
                    currentTeam.ranking = rightTeam.ranking;
                }
                // Loop until the winner is found (only 1 node in the leve)
            }
        }
	}
}
