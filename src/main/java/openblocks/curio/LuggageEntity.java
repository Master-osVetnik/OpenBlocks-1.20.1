package openblocks.curio;

import java.util.Comparator;
import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.network.NetworkHooks;
import openblocks.OBSounds;

/** Baú com pernas: segue o dono, come os itens do chão e é invulnerável. */
public class LuggageEntity extends TamableAnimal {
	public static final int SIZE_SPECIAL = 54;
	public static final int SIZE_NORMAL = 27;
	static final String TAG_SIZE = "Size";
	private static final String TAG_ITEMS = "Items";
	private static final String TAG_ITEM_TAG = "ItemTag";
	private static final String TAG_SHINY = "shiny";
	private static final EntityDataAccessor<Integer> INVENTORY_SIZE = SynchedEntityData.defineId(LuggageEntity.class, EntityDataSerializers.INT);

	/** Cresce sem trocar de objeto, para não invalidar uma tela aberta. */
	static final class LuggageInventory extends ItemStackHandler {
		LuggageInventory(int size) {
			super(size);
		}

		void grow(int size) {
			final NonNullList<ItemStack> larger = NonNullList.withSize(Math.max(size, stacks.size()), ItemStack.EMPTY);
			for (int i = 0; i < stacks.size(); i++)
				larger.set(i, stacks.get(i));
			stacks = larger;
		}

		void read(CompoundTag tag) {
			final CompoundTag copy = new CompoundTag();
			copy.put(TAG_ITEMS, tag.getList(TAG_ITEMS, Tag.TAG_COMPOUND));
			// nunca encolhe: um tamanho menor no NBT descartaria itens
			copy.putInt(TAG_SIZE, Math.max(stacks.size(), Math.min(tag.getInt(TAG_SIZE), SIZE_SPECIAL)));
			deserializeNBT(copy);
		}
	}

	private final LuggageInventory inventory = new LuggageInventory(SIZE_NORMAL);
	private int lastSound;
	private CompoundTag itemTag;

	public LuggageEntity(EntityType<? extends LuggageEntity> type, Level level) {
		super(type, level);
		setTame(true);
		setPersistenceRequired();
		setPathfindingMalus(BlockPathTypes.WATER, -1);
		getNavigation().setCanFloat(true);
	}

	public static AttributeSupplier.Builder attributes() {
		return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.7);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(1, new FloatGoal(this));
		goalSelector.addGoal(2, new FollowOwnerGoal(this, 0.7, 10, 2, false));
		goalSelector.addGoal(3, new CollectItemGoal());
	}

	@Override
	protected void defineSynchedData() {
		super.defineSynchedData();
		entityData.define(INVENTORY_SIZE, SIZE_NORMAL);
	}

	public ItemStackHandler getInventory() {
		return inventory;
	}

	public boolean isSpecial() {
		return entityData.get(INVENTORY_SIZE) > SIZE_NORMAL;
	}

	public void setSpecial() {
		if (isSpecial()) return;
		inventory.grow(SIZE_SPECIAL);
		entityData.set(INVENTORY_SIZE, SIZE_SPECIAL);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		lastSound++;
	}

	// ---- item

	@Override
	public ItemStack getPickedResult(HitResult target) {
		return level().isClientSide? new ItemStack(CurioContent.LUGGAGE.get()) : toItem();
	}

	public ItemStack toItem() {
		final ItemStack stack = new ItemStack(CurioContent.LUGGAGE.get());
		final CompoundTag tag = itemTag != null? itemTag.copy() : new CompoundTag();
		tag.merge(inventory.serializeNBT());
		stack.setTag(tag);
		if (hasCustomName()) stack.setHoverName(getCustomName());
		return stack;
	}

	public void restoreFromStack(ItemStack stack) {
		final CompoundTag tag = stack.getTag();
		if (tag != null) {
			if (tag.getInt(TAG_SIZE) > SIZE_NORMAL) setSpecial();
			inventory.read(tag);
			final CompoundTag rest = tag.copy();
			rest.remove(TAG_SIZE);
			rest.remove(TAG_ITEMS);
			itemTag = rest.isEmpty()? null : rest;
		}
		if (stack.hasCustomHoverName()) setCustomName(stack.getHoverName());
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND) return InteractionResult.SUCCESS;
		if (isRemoved()) return InteractionResult.PASS;
		if (player.getMainHandItem().is(Items.NAME_TAG)) return InteractionResult.PASS;
		if (level().isClientSide) {
			if (player.isShiftKeyDown()) spawnPickupParticles();
		} else if (player.isShiftKeyDown()) {
			final ItemStack stack = toItem();
			// no criativo, add() aceita e apaga o item quando não há espaço
			if (player.getInventory().getFreeSlot() >= 0 && player.getInventory().add(stack)) {
				playSound(SoundEvents.ITEM_PICKUP, 0.5F, random.nextFloat() * 0.1F + 0.9F);
				discard();
			}
		} else if (player instanceof ServerPlayer sp) {
			playSound(SoundEvents.CHEST_OPEN, 0.5F, random.nextFloat() * 0.1F + 0.9F);
			final int size = inventory.getSlots();
			final Component title = hasCustomName()? getCustomName() : Component.translatable("openblocks.gui.luggage");
			final MenuProvider menu = new SimpleMenuProvider((id, inv, p) -> new LuggageMenu(id, inv, this, inventory), title);
			NetworkHooks.openScreen(sp, menu, buf -> buf.writeVarInt(size));
		}
		return InteractionResult.sidedSuccess(level().isClientSide);
	}

	private void spawnPickupParticles() {
		for (int i = 0; i < 50; i++)
			level().addParticle(ParticleTypes.PORTAL, getX() + getBbWidth() * random.nextFloat(), getY() + getBbHeight(), getZ() + getBbWidth() * random.nextFloat(),
					random.nextGaussian() * 0.02, -1, random.nextGaussian() * 0.02);
	}

	public boolean isUsableBy(Player player) {
		return !isRemoved() && player.level() == level() && player.distanceToSqr(this) < 64;
	}

	// ---- mob

	@Override
	public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
		return null;
	}

	@Override
	public boolean isFood(ItemStack stack) {
		return false;
	}

	@Override
	public boolean canBeLeashed(Player player) {
		return false;
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		playSound(OBSounds.ENTITY_LUGGAGE_WALK.get(), 0.3F, 0.7F + random.nextFloat() * 0.5F);
	}

	@Override
	public void thunderHit(ServerLevel level, LightningBolt lightning) {
		setSpecial();
	}

	@Override
	public boolean isInvulnerableTo(DamageSource source) {
		return true;
	}

	@Override
	public void setHealth(float health) {
		// a vida nunca muda; o valor inicial (1) já conta como vivo
	}

	/** No vazio, espera pelo dono em vez de cair para sempre com os itens. */
	@Override
	protected void onBelowWorld() {
		setDeltaMovement(0, 0, 0);
		setPos(getX(), level().getMinBuildHeight() - 64, getZ());
	}

	@Override
	public double getPassengersRidingOffset() {
		return 0.825;
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putBoolean(TAG_SHINY, isSpecial());
		tag.merge(inventory.serializeNBT());
		if (itemTag != null) tag.put(TAG_ITEM_TAG, itemTag);
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		if (tag.getBoolean(TAG_SHINY)) setSpecial();
		inventory.read(tag);
		itemTag = tag.contains(TAG_ITEM_TAG, Tag.TAG_COMPOUND)? tag.getCompound(TAG_ITEM_TAG) : null;
	}

	/** Coloca o que couber no baú e devolve a sobra. */
	ItemStack collect(ItemStack stack, boolean simulate) {
		return ItemHandlerHelper.insertItem(inventory, stack, simulate);
	}

	private final class CollectItemGoal extends Goal {
		private ItemEntity target;

		CollectItemGoal() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			if (!getNavigation().isDone()) return false;
			target = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(10),
					e -> e.isAlive() && e.onGround() && !e.isInWater() && collect(e.getItem(), true).getCount() < e.getItem().getCount())
					.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(LuggageEntity.this))).orElse(null);
			return target != null;
		}

		@Override
		public boolean canContinueToUse() {
			return isAlive() && !getNavigation().isDone() && target != null && target.isAlive();
		}

		@Override
		public void start() {
			if (target != null) getNavigation().moveTo(getNavigation().createPath(target.getX(), target.getY(), target.getZ(), 0), 0.4);
		}

		@Override
		public void stop() {
			getNavigation().stop();
			target = null;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			if (target == null || !target.isAlive() || distanceTo(target) >= 1) return;
			final ItemStack stack = target.getItem();
			final ItemStack leftover = collect(stack, false);
			if (leftover.getCount() >= stack.getCount()) return;
			if (lastSound > 15) {
				final boolean food = stack.getUseAnimation() == UseAnim.EAT;
				playSound((food? OBSounds.ENTITY_LUGGAGE_EAT_FOOD : OBSounds.ENTITY_LUGGAGE_EAT_ITEM).get(), 0.5F, 1 + random.nextFloat() * 0.2F);
				lastSound = 0;
			}
			if (leftover.isEmpty()) target.discard();
			else target.setItem(leftover.copy());
		}
	}
}
