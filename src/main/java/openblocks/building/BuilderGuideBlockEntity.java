package openblocks.building;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import openblocks.network.OBNetwork;

/** Guia aprimorado: com sinal de redstone, clicar com um bloco coloca-o na próxima posição livre da forma. */
public class BuilderGuideBlockEntity extends GuideBlockEntity {
	private int ticks;

	public BuilderGuideBlockEntity(BlockPos pos, BlockState state) {
		super(BuildingContent.BUILDER_GUIDE_BE.get(), pos, state);
	}

	/** Deixa um espaço em volta do guia para que ele continue acessível. */
	@Override
	protected boolean canAddCoord(int x, int y, int z) {
		return Math.abs(x) > 1 || Math.abs(y) > 1 || Math.abs(z) > 1;
	}

	@Override
	public void tick() {
		super.tick();
		if (level.isClientSide) ticks++;
	}

	public int getTicks() {
		return ticks;
	}

	@Override
	public boolean onItemUse(ServerPlayer player, ItemStack held, BlockHitResult hit) {
		if (isActive() && held.getItem() instanceof BlockItem item) {
			if (player.getAbilities().instabuild && level.getBlockState(worldPosition.above()).is(Blocks.OBSIDIAN)) {
				creativeReplaceBlocks(player, held, item, hit);
				return true;
			}
			return survivalPlaceBlock(player, held, hit);
		}
		return super.onItemUse(player, held, hit);
	}

	/** Mesmo ponto clicado do guia, mas em outra posição. */
	private BlockHitResult hitAt(BlockPos target, BlockHitResult hit) {
		final Vec3 local = hit.getLocation().subtract(Vec3.atLowerCornerOf(worldPosition));
		return new BlockHitResult(local.add(Vec3.atLowerCornerOf(target)), hit.getDirection(), target, false);
	}

	/** Criativo com obsidiana em cima: troca todos os blocos da forma de uma vez. */
	private void creativeReplaceBlocks(ServerPlayer player, ItemStack held, BlockItem item, BlockHitResult hit) {
		for (BlockPos relative : getShape()) {
			final BlockPos target = worldPosition.offset(relative);
			if (!level.isLoaded(target) || level.isOutsideBuildHeight(target) || !level.mayInteract(player, target)) continue;
			final BlockState state = item.getBlock().getStateForPlacement(new BlockPlaceContext(level, player, InteractionHand.MAIN_HAND, held, hitAt(target, hit)) {
				{
					replaceClicked = true;
				}
			});
			if (state != null) level.setBlockAndUpdate(target, state);
		}
	}

	private boolean survivalPlaceBlock(ServerPlayer player, ItemStack held, BlockHitResult hit) {
		for (BlockPos relative : getShape()) {
			final BlockPos target = worldPosition.offset(relative);
			if (!level.isLoaded(target) || level.isOutsideBuildHeight(target) || !level.isEmptyBlock(target) || !level.mayInteract(player, target)) continue;
			if (!player.gameMode.useItemOn(player, level, held, InteractionHand.MAIN_HAND, hitAt(target, hit)).consumesAction()) continue;
			OBNetwork.CHANNEL.send(PacketDistributor.TRACKING_CHUNK.with(() -> level.getChunkAt(worldPosition)), new GuidePlacedPacket(worldPosition, target, level.getBlockState(target)));
			return true;
		}
		return false;
	}
}
