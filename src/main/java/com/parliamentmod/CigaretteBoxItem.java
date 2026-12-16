package com.parliamentmod;

import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;

/**
 * Parliament Schachtel: funktioniert wie ein Bündel, nimmt aber nur Parliament-Zigaretten auf.
 * Da die Zigarette bis 20 stapelt, ist die Schachtel mit genau 20 Zigaretten voll.
 */
public class CigaretteBoxItem extends BundleItem {
	public CigaretteBoxItem(Properties properties) {
		super(properties);
	}

	private static boolean isForeign(ItemStack stack) {
		return !stack.isEmpty() && !stack.is(ParliamentMod.PARLIAMENT);
	}

	// Schachtel in der Hand, Klick auf einen Slot.
	@Override
	public boolean overrideStackedOnOther(ItemStack box, Slot slot, ClickAction action, Player player) {
		if (isForeign(slot.getItem())) {
			return false;
		}
		return super.overrideStackedOnOther(box, slot, action, player);
	}

	// Anderes Item in der Hand, Klick auf die Schachtel.
	@Override
	public boolean overrideOtherStackedOnMe(ItemStack box, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access) {
		if (isForeign(other)) {
			return false;
		}
		return super.overrideOtherStackedOnMe(box, other, slot, action, player, access);
	}
}
