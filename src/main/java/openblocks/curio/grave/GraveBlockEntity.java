package openblocks.curio.grave;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.common.util.FakePlayer;
import openblocks.Config;
import openblocks.OBSounds;
import openblocks.core.BlockUtils;
import openblocks.core.OBBlockEntity;
import openblocks.curio.CurioContent;

public class GraveBlockEntity extends OBBlockEntity {
	private String username = "";
	private Component deathMessage;
	private final List<ItemStack> loot = new ArrayList<>();

	public GraveBlockEntity(BlockPos pos, BlockState state) {
		super(CurioContent.GRAVE_BE.get(), pos, state);
	}

	public String getUsername() {
		return username;
	}

	public Component getDeathMessage() {
		return deathMessage;
	}

	public List<ItemStack> getLoot() {
		return List.copyOf(loot);
	}

	public void fill(String username, Component deathMessage, List<ItemStack> items) {
		this.username = username == null? "" : username;
		this.deathMessage = deathMessage;
		loot.clear();
		for (ItemStack stack : items)
			if (!stack.isEmpty()) loot.add(stack.copy());
		sync();
	}

	@Override
	public void onPlacedBy(BlockState state, LivingEntity placer, ItemStack stack) {
		if (level.isClientSide || !(placer instanceof Player player) || player instanceof FakePlayer) return;
		username = stack.hasCustomHoverName()? stack.getHoverName().getString() : player.getGameProfile().getName();
		if (player.isCreative()) {
			loot.clear();
			for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
				final ItemStack item = player.getInventory().getItem(i);
				if (!item.isEmpty()) loot.add(item.copy());
			}
		}
		sync();
	}

	// ---- dados: só o nome vai ao cliente

	@Override
	protected void saveAdditional(CompoundTag tag) {
		super.saveAdditional(tag);
		tag.putString("Username", username);
		final ListTag items = new ListTag();
		for (ItemStack stack : loot)
			items.add(stack.save(new CompoundTag()));
		tag.put("Items", items);
		if (deathMessage != null) tag.putString("Message", Component.Serializer.toJson(deathMessage));
	}

	@Override
	public void load(CompoundTag tag) {
		super.load(tag);
		username = tag.getString("Username");
		loot.clear();
		final ListTag items = tag.getList("Items", Tag.TAG_COMPOUND);
		for (int i = 0; i < items.size(); i++) {
			final ItemStack stack = ItemStack.of(items.getCompound(i));
			if (!stack.isEmpty()) loot.add(stack);
		}
		deathMessage = tag.contains("Message", Tag.TAG_STRING)? Component.Serializer.fromJson(tag.getString("Message")) : null;
	}

	@Override
	protected void writeSync(CompoundTag tag) {
		tag.putString("Username", username);
	}

	@Override
	protected void readSync(CompoundTag tag) {
		username = tag.getString("Username");
	}

	// ---- comportamento

	@Override
	public void tick() {
		if (!(level instanceof ServerLevel server) || !Config.spawnSkeletons || level.getDifficulty() == Difficulty.PEACEFUL) return;
		if (level.random.nextDouble() >= Config.skeletonSpawnRate) return;
		final int mobs = level.getEntitiesOfClass(Mob.class, new AABB(worldPosition).inflate(7), e -> e instanceof Enemy).size();
		if (mobs >= 5) return;
		final EntityType<? extends Mob> type = level.random.nextDouble() < 0.5? EntityType.SKELETON : EntityType.BAT;
		final Mob mob = type.create(level);
		if (mob == null) return;
		mob.moveTo(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, level.random.nextFloat() * 360, 0);
		if (net.minecraft.world.entity.SpawnPlacements.checkSpawnRules(type, server, MobSpawnType.NATURAL, worldPosition, level.random)
				&& mob.checkSpawnObstruction(level) && level.noCollision(mob)) level.addFreshEntity(mob);
	}

	@Override
	public InteractionResult onActivated(Player player, InteractionHand hand, BlockHitResult hit) {
		if (level.isClientSide) return InteractionResult.SUCCESS;
		if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
		final ItemStack held = player.getMainHandItem();
		if (!held.isEmpty() && held.canPerformAction(ToolActions.SHOVEL_DIG)) rob(player, held);
		else if (deathMessage != null) player.sendSystemMessage(deathMessage);
		return InteractionResult.SUCCESS;
	}

	private void rob(Player player, ItemStack held) {
		if (loot.isEmpty()) return;
		dropContents();
		level.levelEvent(2001, worldPosition, Block.getId(Blocks.DIRT.defaultBlockState()));
		if (level.random.nextDouble() < Config.graveSpecialAction) ohNoes(player);
		held.hurtAndBreak(2, player, p -> p.broadcastBreakEvent(InteractionHand.MAIN_HAND));
	}

	private void ohNoes(Player player) {
		level.playSound(null, player.blockPosition(), OBSounds.BLOCK_GRAVE_ROB.get(), SoundSource.BLOCKS, 1, 1);
		if (level instanceof ServerLevel server) server.setWeatherParameters(0, 35 * 20, true, true);
	}

	@Override
	public void dropContents() {
		final List<ItemStack> items = List.copyOf(loot);
		loot.clear();
		setChanged();
		for (ItemStack stack : items)
			BlockUtils.dropItem(level, worldPosition, stack);
	}
}
