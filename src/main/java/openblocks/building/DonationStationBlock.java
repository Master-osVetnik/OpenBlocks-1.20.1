package openblocks.building;

import openblocks.core.OBBlock;

public class DonationStationBlock extends OBBlock.Four {
	public DonationStationBlock() {
		super(rock().noOcclusion().isRedstoneConductor((s, l, p) -> false).isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false));
	}
}
