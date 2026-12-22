package dev.xorclient.module.impl;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import dev.xorclient.module.Module;
import dev.xorclient.module.ModuleTab;
import dev.xorclient.module.setting.BookListSetting;
import dev.xorclient.module.setting.BooleanSetting;
import dev.xorclient.module.setting.KeybindSetting;
import dev.xorclient.module.setting.ModeSetting;
import dev.xorclient.module.setting.NumberSetting;
import dev.xorclient.util.EnchantmentNames;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.player.Inventory;

/**
 * Trains a librarian villager until it sells one of the wanted enchanted books.
 * <p>
 * The module keeps the villager working: it replaces the lectern the villager
 * uses as a job site until the wanted book shows up in the trade offers.
 */
public class AutoLibrarian extends Module {
	/**
	 * The ticks the lectern stays away from the villager before it is placed again. The
	 * villager needs a moment without its job site to forget the job.
	 */
	private static final int PLACE_GAP_TICKS = 3;

	private enum State {
		NORMAL,
		BREAKING,
		GAP,
		PLACING
	}

	private final BookListSetting books = new BookListSetting("Books");
	private final BooleanSetting lockInTrade = new BooleanSetting("Lock in trade", false);
	private final ModeSetting updateBooks = new ModeSetting("Update books", "Remove", "Off", "Remove", "Price");
	private final NumberSetting range = new NumberSetting("Range", 5.0, 1.0, 6.0, 0.05);
	private final ModeSetting faceTarget = new ModeSetting("Face target", "Server-side", "Off", "Server-side",
			"Client-side", "Both");
	private final ModeSetting attackSwing = new ModeSetting("Attack swing", "Server-side", "Off", "Server-side",
			"Client-side");
	private final ModeSetting interactSwing = new ModeSetting("Interact swing", "Server-side", "Off", "Server-side",
			"Client-side");
	private final NumberSetting repairMode = new NumberSetting("Repair mode", 1, 0, 100, 1, "off");

	private State state = State.NORMAL;
	private Villager villager;
	private BlockPos jobSite;
	private int actionDelay;
	private int retryDelay;
	private int stuckTicks;
	private int gapTicks;
	private int experiencedCount;
	private String lastReason = "";
	private final Set<UUID> experiencedVillagers = new HashSet<>();
	private boolean sneaking;
	private boolean sneakWasDown;
	private int selectedSlotBefore = -1;
	private float lastSentYaw = Float.NaN;
	private float lastSentPitch = Float.NaN;

	public AutoLibrarian() {
		super("AutoLibrarian", "Automatically trains a librarian villager until it sells the enchanted book you want.",
				ModuleTab.MISC);
		addSetting(books);
		addSetting(lockInTrade);
		addSetting(updateBooks);
		addSetting(range);
		addSetting(faceTarget);
		addSetting(attackSwing);
		addSetting(interactSwing);
		addSetting(repairMode);
		addSetting(new KeybindSetting("Keybind"));
	}

	@Override
	public void onEnable() {
		Minecraft client = Minecraft.getInstance();
		if (client.player != null) {
			selectedSlotBefore = client.player.getInventory().getSelectedSlot();
		}
		state = State.NORMAL;
		villager = null;
		jobSite = null;
		actionDelay = 0;
		retryDelay = 0;
		stuckTicks = 0;
		gapTicks = 0;
		lastReason = "";
		experiencedVillagers.clear();
		experiencedCount = 0;
		sneaking = false;
	}

	@Override
	public void onDisable() {
		cleanup();
	}

	/**
	 * Turns the module off.
	 */
	private void disable() {
		setEnabled(false);
	}

	@Override
	public void onTick(Minecraft client) {
		if (!isEnabled()) {
			return;
		}
		if (client.level == null) {
			// The world was unloaded, stop without touching the config.
			cleanup();
			setEnabledQuietly(false);
			return;
		}
		LocalPlayer player = client.player;
		if (player == null) {
			return;
		}
		if (actionDelay > 0) {
			actionDelay--;
			return;
		}
		switch (state) {
			case BREAKING -> breakStep(client, player);
			case GAP -> gapStep(client, player);
			case PLACING -> placeStep(client, player);
			default -> normalStep(client, player);
		}
	}

	/**
	 * This module must never come back enabled after a restart.
	 */
	@Override
	public boolean neverEnableOnStart() {
		return true;
	}

	// ------------------------------------------------------------------
	// Normal flow
	// ------------------------------------------------------------------

	private void normalStep(Minecraft client, LocalPlayer player) {
		ClientLevel level = client.level;
		if (villager == null || !villager.isAlive() || villager.isRemoved()) {
			villager = findTargetVillager(level, player);
			jobSite = null;
			if (villager == null) {
				StringBuilder message = new StringBuilder("Couldn't find a nearby librarian.");
				if (experiencedCount > 0) {
					message.append(" (Except for ").append(experiencedCount)
							.append(experiencedCount == 1 ? " that is" : " that are")
							.append(" already experienced.)");
				}
				message.append(" Make sure both the librarian and the lectern are reachable from where you are standing.");
				chat(player, message.toString());
				disable();
				return;
			}
		}
		if (jobSite == null) {
			jobSite = findTargetLectern(level, player, villager);
			if (jobSite == null) {
				chat(player, "Couldn't find the librarian's lectern. Make sure both the librarian and the lectern are "
						+ "reachable from where you are standing.");
				disable();
				return;
			}
		}
		String reason = librarianProblem(villager);
		if (reason != null) {
			if (!reason.equals(lastReason)) {
				chat(player, reason);
				lastReason = reason;
			}
			if (retryDelay > 0) {
				retryDelay--;
				return;
			}
			boolean lecternPresent = level.getBlockState(jobSite).is(Blocks.LECTERN);
			if (!lecternPresent) {
				state = State.PLACING;
				chat(player, "Villager is not a librarian yet. Placing lectern...");
			} else if (canBecomeLibrarian(villager)) {
				state = State.BREAKING;
				// The sneak is held from here on, so the new lectern can be placed right away.
				setSneaking(client, true);
				chat(player, "Villager is not a librarian yet. Replacing lectern...");
			} else {
				// The villager is on its way to the lectern, give it some time.
				retryDelay = 20;
			}
			return;
		}
		lastReason = "";
		tradeStep(client, player);
	}

	/**
	 * Reads the trade offers of the currently open merchant screen.
	 */
	private void tradeStep(Minecraft client, LocalPlayer player) {
		if (!(player.containerMenu instanceof MerchantMenu menu)) {
			openTradeScreen(client, player);
			return;
		}
		if (menu.getTraderXp() > 0) {
			chat(player, "Villager at " + (int) villager.getX() + ", " + (int) villager.getY() + ", "
					+ (int) villager.getZ() + " is already experienced, meaning it can't be trained anymore.");
			chat(player, "Looking for another villager...");
			experiencedVillagers.add(villager.getUUID());
			villager = null;
			jobSite = null;
			closeTradeScreen(player);
			return;
		}
		int offerIndex = findEnchantedBookOffer(menu);
		if (offerIndex < 0) {
			chat(player, "Villager is not selling an enchanted book.");
			closeTradeScreen(player);
			state = State.BREAKING;
			return;
		}
		Offer offer = readOffer(menu, offerIndex);
		if (offer == null) {
			closeTradeScreen(player);
			state = State.BREAKING;
			return;
		}
		chat(player, "Villager is selling " + offer.name() + " " + offer.levelName() + " for " + offer.price()
				+ (offer.price() == 1 ? " emerald." : " emeralds."));
		BookListSetting.Book wanted = books.find(offer.id(), offer.level());
		if (wanted == null || offer.price() > wanted.getMaxPrice()) {
			closeTradeScreen(player);
			state = State.BREAKING;
			return;
		}
		if (lockInTrade.isEnabled()) {
			// Lock in the recipe of the book we want and buy it.
			menu.setSelectionHint(offerIndex);
			menu.tryMoveItems(offerIndex);
			client.getConnection().send(new ServerboundSelectTradePacket(offerIndex));
			client.gameMode.handleInventoryMouseClick(menu.containerId, 2, 0, ClickType.PICKUP, player);
		}
		closeTradeScreen(player);
		applyUpdateBooks(offer);
		chat(player, "Done!");
		disable();
	}

	/**
	 * Finds the index of the first offer that sells an enchanted book with at
	 * least one stored enchantment.
	 */
	private int findEnchantedBookOffer(MerchantMenu menu) {
		List<net.minecraft.world.item.trading.MerchantOffer> offers = menu.getOffers();
		for (int index = 0; index < offers.size(); index++) {
			ItemStack result = offers.get(index).getResult();
			if (!result.is(net.minecraft.world.item.Items.ENCHANTED_BOOK)) {
				continue;
			}
			ItemEnchantments enchants = result.get(net.minecraft.core.component.DataComponents.STORED_ENCHANTMENTS);
			if (enchants == null || enchants.isEmpty()) {
				continue;
			}
			return index;
		}
		return -1;
	}

	/**
	 * Reads the enchantment, its level and the price of an offer.
	 */
	private Offer readOffer(MerchantMenu menu, int index) {
		net.minecraft.world.item.trading.MerchantOffer trade = menu.getOffers().get(index);
		ItemStack result = trade.getResult();
		ItemEnchantments enchants = result.get(net.minecraft.core.component.DataComponents.STORED_ENCHANTMENTS);
		if (enchants == null || enchants.isEmpty()) {
			return null;
		}
		Holder<Enchantment> holder = null;
		for (Holder<Enchantment> candidate : enchants.keySet()) {
			holder = candidate;
			break;
		}
		if (holder == null) {
			return null;
		}
		String id = holder.getRegisteredName();
		if (!BookListSetting.isValidId(id)) {
			return null;
		}
		int level = enchants.getLevel(holder);
		if (level < 1) {
			return null;
		}
		int price = trade.getCostA().getCount();
		if (price < 1 || price > BookListSetting.MAX_PRICE) {
			return null;
		}
		return new Offer(id, level, price, EnchantmentNames.displayName(id), EnchantmentNames.romanLevel(level));
	}

	/**
	 * Applies the "Update books" setting to the book that was just bought.
	 */
	private void applyUpdateBooks(Offer offer) {
		String mode = updateBooks.getMode();
		if (mode.equals("Remove")) {
			books.removeBook(offer.id(), offer.level());
		} else if (mode.equals("Price")) {
			if (offer.price() <= 1) {
				books.removeBook(offer.id(), offer.level());
			} else {
				books.setMaxPrice(offer.id(), offer.level(), offer.price() - 1);
			}
		}
	}

	// ------------------------------------------------------------------
	// Breaking and placing the lectern
	// ------------------------------------------------------------------

	private void breakStep(Minecraft client, LocalPlayer player) {
		ClientLevel level = client.level;
		BlockPos pos = jobSite;
		if (pos == null) {
			state = State.NORMAL;
			setSneaking(client, false);
			return;
		}
		// The sneak is held from the first broken tick on, so the lectern can be placed
		// right away when the block is gone.
		setSneaking(client, true);
		BlockState blockState = level.getBlockState(pos);
		if (blockState.isAir() || blockState.canBeReplaced()) {
			// The villager needs a moment without its job site to forget the job.
			state = State.GAP;
			gapTicks = 0;
			stuckTicks = 0;
			return;
		}
		BreakParams params = computeBreakParams(level, player, pos);
		if (params == null) {
			stuckTicks++;
			if (stuckTicks == 20) {
				chat(player, "Can't reach the lectern to break it. Move closer (reach " + reachText(player) + " blocks) or "
						+ "clear what covers it.");
			}
			if (stuckTicks >= 100) {
				chat(player, "Can't reach the lectern to break it. Move closer (reach " + reachText(player) + " blocks) or "
						+ "clear what covers it.");
				disable();
			}
			return;
		}
		equipBestTool(client, player, blockState);
		faceTarget(client, player, params.hitPos());
		boolean destroyed = client.gameMode.continueDestroyBlock(pos, params.side());
		if (destroyed) {
			swingAttack(client, player);
		}
		stuckTicks = 0;
	}

	/**
	 * The short gap between the broken lectern and the new one. The villager needs a
	 * few ticks without its job site to forget the job, then the lectern is placed
	 * again in the same tick.
	 */
	private void gapStep(Minecraft client, LocalPlayer player) {
		setSneaking(client, true);
		gapTicks++;
		if (gapTicks < PLACE_GAP_TICKS) {
			return;
		}
		gapTicks = 0;
		state = State.PLACING;
		placeStep(client, player);
	}

	private void placeStep(Minecraft client, LocalPlayer player) {
		ClientLevel level = client.level;
		BlockPos pos = jobSite;
		if (pos == null) {
			state = State.NORMAL;
			setSneaking(client, false);
			return;
		}
		BlockState blockState = level.getBlockState(pos);
		if (!blockState.isAir() && !blockState.canBeReplaced()) {
			if (blockState.is(Blocks.LECTERN)) {
				state = State.NORMAL;
				retryDelay = 40;
				stuckTicks = 0;
				setSneaking(client, false);
			} else {
				state = State.BREAKING;
			}
			return;
		}
		setSneaking(client, true);
		// The lectern is selected in the same tick, so no tick is lost here.
		ensureLecternInHand(client, player);
		if (!isEnabled()) {
			return;
		}
		BlockHitResult hit = computePlaceParams(level, player, pos);
		if (hit == null) {
			stuckTicks++;
			if (stuckTicks == 20) {
				chat(player, "Can't place the lectern: no reachable block next to the job site.");
			}
			if (stuckTicks >= 100) {
				chat(player, "Can't place the lectern: no reachable block next to the job site.");
				disable();
			}
			return;
		}
		faceTarget(client, player, hit.getLocation());
		InteractionResult result = client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
		if (result.consumesAction()) {
			swingInteract(client, player);
			setSneaking(client, false);
			stuckTicks = 0;
			state = State.NORMAL;
			retryDelay = 40;
		} else {
			stuckTicks++;
			if (stuckTicks == 20) {
				chat(player, "Can't place the lectern: something is in the way (the villager may be standing there).");
			}
			if (stuckTicks >= 100) {
				chat(player, "Can't place the lectern: something is in the way (the villager may be standing there).");
				disable();
			}
		}
	}

	// ------------------------------------------------------------------
	// Reach helpers
	// ------------------------------------------------------------------

	/**
	 * Finds a point on the lectern that can be reached and looked at.
	 */
	private BreakParams computeBreakParams(ClientLevel level, LocalPlayer player, BlockPos pos) {
		double reach = reachDistance(player);
		Vec3 eye = player.getEyePosition();
		BlockHitResult best = null;
		double bestDistance = Double.MAX_VALUE;
		for (Vec3 sample : blockSamples(pos)) {
			if (eye.distanceToSqr(sample) > reach * reach) {
				continue;
			}
			BlockHitResult hit = clip(level, player, eye, sample);
			if (hit == null || !hit.getBlockPos().equals(pos)) {
				continue;
			}
			double distance = eye.distanceToSqr(hit.getLocation());
			if (distance <= reach * reach && distance < bestDistance) {
				bestDistance = distance;
				best = hit;
			}
		}
		if (best == null) {
			return null;
		}
		return new BreakParams(best.getLocation(), best.getDirection());
	}

	/**
	 * Finds a face of a block next to the job site that the lectern can be
	 * placed against.
	 */
	private BlockHitResult computePlaceParams(ClientLevel level, LocalPlayer player, BlockPos pos) {
		double reach = reachDistance(player);
		Vec3 eye = player.getEyePosition();
		BlockHitResult best = null;
		double bestDistance = Double.MAX_VALUE;
		for (Direction direction : Direction.values()) {
			BlockPos neighbor = pos.relative(direction);
			BlockState neighborState = level.getBlockState(neighbor);
			if (neighborState.isAir() || neighborState.canBeReplaced()) {
				continue;
			}
			if (neighborState.getShape(level, neighbor).isEmpty()) {
				continue;
			}
			Direction face = direction.getOpposite();
			Vec3 faceCenter = new Vec3(neighbor.getX() + 0.5, neighbor.getY() + 0.5, neighbor.getZ() + 0.5)
					.add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
			for (Vec3 sample : faceSamples(faceCenter, face)) {
				if (eye.distanceToSqr(sample) > reach * reach) {
					continue;
				}
				BlockHitResult hit = clip(level, player, eye, sample);
				if (hit == null || !hit.getBlockPos().equals(neighbor) || !hit.getDirection().equals(face)) {
					continue;
				}
				double distance = eye.distanceToSqr(hit.getLocation());
				if (distance <= reach * reach && distance < bestDistance) {
					bestDistance = distance;
					best = new BlockHitResult(hit.getLocation(), face, neighbor, false);
				}
			}
		}
		return best;
	}

	private BlockHitResult clip(ClientLevel level, LocalPlayer player, Vec3 from, Vec3 to) {
		return level.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
	}

	/**
	 * The center, the face centers and the corners of a block.
	 */
	private List<Vec3> blockSamples(BlockPos pos) {
		List<Vec3> samples = new ArrayList<>();
		double x = pos.getX();
		double y = pos.getY();
		double z = pos.getZ();
		samples.add(new Vec3(x + 0.5, y + 0.5, z + 0.5));
		samples.add(new Vec3(x + 0.5, y, z + 0.5));
		samples.add(new Vec3(x + 0.5, y + 1.0, z + 0.5));
		samples.add(new Vec3(x, y + 0.5, z + 0.5));
		samples.add(new Vec3(x + 1.0, y + 0.5, z + 0.5));
		samples.add(new Vec3(x + 0.5, y + 0.5, z));
		samples.add(new Vec3(x + 0.5, y + 0.5, z + 1.0));
		double low = 0.05;
		double high = 0.95;
		for (double px : new double[]{low, high}) {
			for (double py : new double[]{low, high}) {
				for (double pz : new double[]{low, high}) {
					samples.add(new Vec3(x + px, y + py, z + pz));
				}
			}
		}
		return samples;
	}

	/**
	 * The center and the four corners of a block face.
	 */
	private List<Vec3> faceSamples(Vec3 faceCenter, Direction face) {
		List<Vec3> samples = new ArrayList<>();
		samples.add(faceCenter);
		double offset = 0.45;
		double ax;
		double ay;
		double az;
		double bx;
		double by;
		double bz;
		if (face.getAxis() == Direction.Axis.Y) {
			ax = 1;
			ay = 0;
			az = 0;
			bx = 0;
			by = 0;
			bz = 1;
		} else if (face.getAxis() == Direction.Axis.X) {
			ax = 0;
			ay = 1;
			az = 0;
			bx = 0;
			by = 0;
			bz = 1;
		} else {
			ax = 1;
			ay = 0;
			az = 0;
			bx = 0;
			by = 1;
			bz = 0;
		}
		samples.add(faceCenter.add(ax * offset, ay * offset, az * offset));
		samples.add(faceCenter.add(-ax * offset, ay * offset, az * offset));
		samples.add(faceCenter.add(ax * offset, ay * offset, -az * offset));
		samples.add(faceCenter.add(-ax * offset, ay * offset, -az * offset));
		samples.add(faceCenter.add(ax * offset, by * offset, az * offset));
		samples.add(faceCenter.add(-ax * offset, by * offset, az * offset));
		samples.add(faceCenter.add(ax * offset, by * offset, -az * offset));
		samples.add(faceCenter.add(-ax * offset, by * offset, -az * offset));
		return samples;
	}

	private double reachDistance(LocalPlayer player) {
		return Math.min(range.getValue(), player.blockInteractionRange());
	}

	private String reachText(LocalPlayer player) {
		return String.format(java.util.Locale.ROOT, "%.2f", reachDistance(player));
	}

	// ------------------------------------------------------------------
	// Targets
	// ------------------------------------------------------------------

	/**
	 * Finds the closest librarian that can still be trained.
	 */
	private Villager findTargetVillager(ClientLevel level, LocalPlayer player) {
		double reach = range.getValue();
		Vec3 eye = player.getEyePosition();
		AABB box = player.getBoundingBox().inflate(reach);
		List<Villager> villagers = level.getEntitiesOfClass(Villager.class, box, entity -> true);
		Villager best = null;
		double bestDistance = Double.MAX_VALUE;
		int experienced = 0;
		for (Villager candidate : villagers) {
			if (!candidate.isAlive() || candidate.isRemoved()) {
				continue;
			}
			if (candidate.getBoundingBox().distanceToSqr(eye) > reach * reach) {
				continue;
			}
			if (!candidate.getVillagerData().profession().is(VillagerProfession.LIBRARIAN)) {
				continue;
			}
			if (candidate.getVillagerData().level() != 1) {
				continue;
			}
			if (candidate.getVillagerXp() > 0 || experiencedVillagers.contains(candidate.getUUID())) {
				experienced++;
				continue;
			}
			double distance = candidate.distanceToSqr(player);
			if (distance < bestDistance) {
				bestDistance = distance;
				best = candidate;
			}
		}
		experiencedCount = experienced;
		return best;
	}

	/**
	 * Finds the lectern the villager uses as a job site.
	 */
	private BlockPos findTargetLectern(ClientLevel level, LocalPlayer player, Villager villager) {
		double reach = range.getValue();
		Vec3 eye = player.getEyePosition();
		BlockPos center = villager.blockPosition();
		int radius = (int) Math.ceil(reach);
		BlockPos best = null;
		double bestDistance = Double.MAX_VALUE;
		for (int x = -radius; x <= radius; x++) {
			for (int y = -radius; y <= radius; y++) {
				for (int z = -radius; z <= radius; z++) {
					BlockPos pos = center.offset(x, y, z);
					if (!level.getBlockState(pos).is(Blocks.LECTERN)) {
						continue;
					}
					Vec3 middle = new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
					if (eye.distanceToSqr(middle) > reach * reach) {
						continue;
					}
					double distance = villager.distanceToSqr(middle);
					if (distance < bestDistance) {
						bestDistance = distance;
						best = pos.immutable();
					}
				}
			}
		}
		return best;
	}

	/**
	 * Describes why the villager is not a librarian yet.
	 */
	private String librarianProblem(Villager villager) {
		Holder<VillagerProfession> profession = villager.getVillagerData().profession();
		if (profession.is(VillagerProfession.NITWIT)) {
			return "This villager is a nitwit and can never become a librarian.";
		}
		if (profession.is(VillagerProfession.LIBRARIAN)) {
			if (villager.getVillagerData().level() > 1) {
				return "This villager is already a level " + villager.getVillagerData().level()
						+ " librarian and can not be trained.";
			}
			return null;
		}
		if (profession.is(VillagerProfession.NONE)) {
			return "The villager has no job yet, this is likely a pathing issue, make sure the villager can walk to the "
					+ "lectern.";
		}
		return "This villager is a " + professionName(profession) + " and can not become a librarian.";
	}

	/**
	 * True when the villager can still pick up a lectern.
	 */
	private boolean canBecomeLibrarian(Villager villager) {
		Holder<VillagerProfession> profession = villager.getVillagerData().profession();
		return profession.is(VillagerProfession.NONE);
	}

	private boolean isLibrarian(Villager villager) {
		return villager != null && villager.getVillagerData().profession().is(VillagerProfession.LIBRARIAN);
	}

	private String professionName(Holder<VillagerProfession> profession) {
		return profession.value().name().getString();
	}

	// ------------------------------------------------------------------
	// Interacting with the villager
	// ------------------------------------------------------------------

	private void openTradeScreen(Minecraft client, LocalPlayer player) {
		if (actionDelay > 0 || villager == null) {
			return;
		}
		double reach = range.getValue();
		if (player.distanceToSqr(villager) > reach * reach) {
			chat(player, "Villager is out of range. Consider trapping the villager so it doesn't wander away.");
			disable();
			return;
		}
		Vec3 target = villager.getBoundingBox().getCenter();
		faceTarget(client, player, target);
		EntityHitResult hitResult = new EntityHitResult(villager, target);
		InteractionResult result = client.gameMode.interactAt(player, villager, hitResult, InteractionHand.MAIN_HAND);
		if (!result.consumesAction()) {
			result = client.gameMode.interact(player, villager, InteractionHand.MAIN_HAND);
		}
		if (result.consumesAction()) {
			swingInteract(client, player);
		}
		actionDelay = 4;
	}

	private void closeTradeScreen(LocalPlayer player) {
		player.closeContainer();
		actionDelay = 4;
	}

	// ------------------------------------------------------------------
	// Tools, sneaking and facing
	// ------------------------------------------------------------------

	/**
	 * Selects the fastest tool that still has enough durability left.
	 */
	private void equipBestTool(Minecraft client, LocalPlayer player, BlockState blockState) {
		Inventory inventory = player.getInventory();
		double repair = repairMode.getValue();
		int best = -1;
		float bestSpeed = -1.0f;
		for (int slot = 0; slot < inventory.getSelectionSize(); slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (stack.isEmpty()) {
				continue;
			}
			if (repair > 0 && stack.isDamageableItem() && stack.getMaxDamage() - stack.getDamageValue() <= repair) {
				continue;
			}
			float speed = stack.getDestroySpeed(blockState);
			if (speed > bestSpeed) {
				bestSpeed = speed;
				best = slot;
			}
		}
		if (best < 0) {
			for (int slot = 0; slot < inventory.getSelectionSize(); slot++) {
				ItemStack stack = inventory.getItem(slot);
				if (!stack.isEmpty() && !stack.isDamageableItem()) {
					best = slot;
					break;
				}
			}
		}
		if (best >= 0 && best != inventory.getSelectedSlot()) {
			inventory.setSelectedSlot(best);
			client.getConnection().send(new ServerboundSetCarriedItemPacket(best));
		}
	}

	/**
	 * Makes sure a lectern is in the selected hotbar slot. The lectern is taken from the
	 * main inventory with a swap when it is not in the hotbar yet.
	 */
	private void ensureLecternInHand(Minecraft client, LocalPlayer player) {
		Inventory inventory = player.getInventory();
		for (int slot = 0; slot < inventory.getSelectionSize(); slot++) {
			if (inventory.getItem(slot).is(net.minecraft.world.item.Items.LECTERN)) {
				if (slot != inventory.getSelectedSlot()) {
					inventory.setSelectedSlot(slot);
					client.getConnection().send(new ServerboundSetCarriedItemPacket(slot));
				}
				return;
			}
		}
		for (int slot = inventory.getSelectionSize(); slot < inventory.getContainerSize(); slot++) {
			if (inventory.getItem(slot).is(net.minecraft.world.item.Items.LECTERN)) {
				int hotbar = inventory.getSelectedSlot();
				client.gameMode.handleInventoryMouseClick(0, slot, hotbar, ClickType.SWAP, player);
				return;
			}
		}
		chat(player, "No lectern in your inventory.");
		disable();
	}

	private void setSneaking(Minecraft client, boolean value) {
		if (value == sneaking) {
			return;
		}
		if (value) {
			sneakWasDown = client.options.keyShift.isDown();
			sneaking = true;
			client.options.keyShift.setDown(true);
		} else {
			sneaking = false;
			client.options.keyShift.setDown(sneakWasDown);
		}
	}

	/**
	 * Turns the player towards the given point.
	 */
	private void faceTarget(Minecraft client, LocalPlayer player, Vec3 target) {
		String mode = faceTarget.getMode();
		if (mode.equals("Off")) {
			return;
		}
		Vec3 eye = player.getEyePosition();
		double dx = target.x - eye.x;
		double dy = target.y - eye.y;
		double dz = target.z - eye.z;
		double horizontal = Math.sqrt(dx * dx + dz * dz);
		float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
		float pitch = (float) -Math.toDegrees(Math.atan2(dy, horizontal));
		if (mode.equals("Client-side") || mode.equals("Both")) {
			player.setYRot(yaw);
			player.setXRot(pitch);
		}
		if (mode.equals("Server-side") || mode.equals("Both")) {
			sendLook(client, player, yaw, pitch);
		}
	}

	/**
	 * Sends the rotation to the server without turning the camera.
	 */
	private void sendLook(Minecraft client, LocalPlayer player, float yaw, float pitch) {
		if (lastSentYaw == yaw && lastSentPitch == pitch) {
			return;
		}
		lastSentYaw = yaw;
		lastSentPitch = pitch;
		client.getConnection().send(new ServerboundMovePlayerPacket.PosRot(player.getX(), player.getY(), player.getZ(),
				yaw, pitch, player.onGround(), player.horizontalCollision));
	}

	private void swingAttack(Minecraft client, LocalPlayer player) {
		String mode = attackSwing.getMode();
		if (mode.equals("Off")) {
			return;
		}
		if (mode.equals("Server-side")) {
			client.getConnection().send(new ServerboundSwingPacket(InteractionHand.MAIN_HAND));
			return;
		}
		player.swing(InteractionHand.MAIN_HAND);
	}

	private void swingInteract(Minecraft client, LocalPlayer player) {
		String mode = interactSwing.getMode();
		if (mode.equals("Off")) {
			return;
		}
		if (mode.equals("Server-side")) {
			client.getConnection().send(new ServerboundSwingPacket(InteractionHand.MAIN_HAND));
			return;
		}
		player.swing(InteractionHand.MAIN_HAND);
	}

	// ------------------------------------------------------------------
	// Helpers
	// ------------------------------------------------------------------

	private void chat(LocalPlayer player, String message) {
		if (player == null) {
			return;
		}
		player.displayClientMessage(Component.literal("[AutoLibrarian] " + message), false);
	}

	private void cleanup() {
		Minecraft client = Minecraft.getInstance();
		if (client.gameMode != null) {
			client.gameMode.stopDestroyBlock();
		}
		if (sneaking) {
			setSneaking(client, false);
		}
		if (client.player != null && selectedSlotBefore >= 0) {
			Inventory inventory = client.player.getInventory();
			if (inventory.getSelectedSlot() != selectedSlotBefore) {
				inventory.setSelectedSlot(selectedSlotBefore);
				client.getConnection().send(new ServerboundSetCarriedItemPacket(selectedSlotBefore));
			}
		}
		selectedSlotBefore = -1;
		state = State.NORMAL;
		villager = null;
		jobSite = null;
		actionDelay = 0;
		retryDelay = 0;
		stuckTicks = 0;
		gapTicks = 0;
		experiencedCount = 0;
		lastReason = "";
		experiencedVillagers.clear();
		lastSentYaw = Float.NaN;
		lastSentPitch = Float.NaN;
	}

	/** A book offer of the villager. */
	private record Offer(String id, int level, int price, String name, String levelName) {
	}

	/** The point of the lectern that is looked at and the side that is hit. */
	private record BreakParams(Vec3 hitPos, Direction side) {
	}
}
