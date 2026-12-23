package openblocks.api;

/** Descrição de uma falcatrua: custo em sorte (negativo para azar), peso no sorteio e faixa de sorte em que vale. */
public final class FlimFlam {
	public final String name;
	public final int cost;
	public final int weight;
	public final IFlimFlamAction action;
	private boolean silent;
	private boolean safe;
	private int lowerLuck;
	private int upperLuck;

	public FlimFlam(String name, int cost, int weight, IFlimFlamAction action) {
		this.name = name;
		this.cost = cost;
		this.weight = weight;
		this.action = action;
		if (cost < 0) setRange(Integer.MIN_VALUE, cost);
		else setRange(cost, Integer.MAX_VALUE);
	}

	public FlimFlam markSafe() {
		safe = true;
		return this;
	}

	public FlimFlam markSilent() {
		silent = true;
		return this;
	}

	public FlimFlam setRange(int a, int b) {
		lowerLuck = Math.min(a, b);
		upperLuck = Math.max(a, b);
		return this;
	}

	public boolean isSafe() {
		return safe;
	}

	public boolean isSilent() {
		return silent;
	}

	public boolean canApply(int luck) {
		return lowerLuck <= luck && luck <= upperLuck;
	}
}
