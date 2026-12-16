package com.parliamentmod;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.level.Level;

/**
 * Parliament Schachtel: funktioniert wie ein Bündel, nimmt aber nur Parliament-Zigaretten auf.
 * Da die Zigarette bis 20 stapelt, ist die Schachtel mit genau 20 Zigaretten voll.
 * Jeder Rechtsklick nimmt genau eine Zigarette heraus.
 */
public class CigaretteBoxItem extends BundleItem {
	public CigaretteBoxItem(Properties properties) {
		super(properties);
	}

	private static boolean isForeign(ItemStack stack) {
		return !stack.isEmpty() && !stack.is(ParliamentMod.PARLIAMENT);
	}

	/** Nimmt eine Zigarette aus der Schachtel. Gibt ItemStack.EMPTY zurück, wenn sie leer ist. */
	public static ItemStack takeOne(ItemStack box) {
		BundleContents contents = box.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY);
		if (contents.isEmpty()) {
			return ItemStack.EMPTY;
		}
		List<ItemStackTemplate> items = new ArrayList<>(contents.items());
		int index = items.size() - 1;
		ItemStackTemplate template = items.get(index);
		if (template.count() <= 1) {
			items.remove(index);
		} else {
			items.set(index, new ItemStackTemplate(template.item(), template.count() - 1, template.components()));
		}
		box.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(items));
		return template.create().copyWithCount(1);
	}

	// Schachtel in der Hand (Welt): Rechtsklick gibt eine Zigarette ins Inventar.
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack box = player.getItemInHand(hand);
		if (!(level instanceof ServerLevel)) {
			BundleContents contents = box.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY);
			return contents.isEmpty() ? InteractionResult.FAIL : InteractionResult.SUCCESS;
		}
		ItemStack one = takeOne(box);
		if (one.isEmpty()) {
			return InteractionResult.FAIL;
		}
		player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8f, 1.0f);
		// Legt sie ins Inventar, bei vollem Inventar wird sie fallen gelassen.
		player.getInventory().placeItemBackInInventory(one, Prediction.SERVER_ONLY);
		return InteractionResult.SUCCESS;
	}

	// Schachtel am Mauszeiger, Klick auf einen Slot.
	@Override
	public boolean overrideStackedOnOther(ItemStack box, Slot slot, ClickAction action, Player player) {
		ItemStack target = slot.getItem();
		if (isForeign(target)) {
			return false;
		}
		if (action == ClickAction.SECONDARY && target.isEmpty()) {
			ItemStack one = takeOne(box);
			if (!one.isEmpty()) {
				slot.safeInsert(one);
				player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8f, 1.0f);
			}
			return true;
		}
		return super.overrideStackedOnOther(box, slot, action, player);
	}

	// Klick auf die Schachtel im Inventar.
	@Override
	public boolean overrideOtherStackedOnMe(ItemStack box, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access) {
		if (isForeign(other)) {
			return false;
		}
		if (action == ClickAction.SECONDARY && other.isEmpty()) {
			// Leerer Mauszeiger + Rechtsklick: eine Zigarette auf den Mauszeiger.
			ItemStack one = takeOne(box);
			if (!one.isEmpty()) {
				access.set(one);
				player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8f, 1.0f);
			}
			return true;
		}
		if (action == ClickAction.SECONDARY && other.is(ParliamentMod.PARLIAMENT) && other.getCount() < other.getMaxStackSize()) {
			// Zigarette am Mauszeiger + Rechtsklick: noch eine dazu nehmen.
			ItemStack one = takeOne(box);
			if (!one.isEmpty()) {
				other.grow(1);
				player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8f, 1.0f);
			}
			return true;
		}
		return super.overrideOtherStackedOnMe(box, other, slot, action, player, access);
	}
}
