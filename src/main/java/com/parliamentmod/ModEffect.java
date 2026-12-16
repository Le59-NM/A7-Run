package com.parliamentmod;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Anzeige-Effekt. Die eigentliche Logik (Stufen, Schaden, Nebenwirkungen) steckt in
 * {@link AddictionHandler}, damit Milch die Sucht nicht heilen kann.
 */
public class ModEffect extends MobEffect {
	public ModEffect(MobEffectCategory category, int color) {
		super(category, color);
	}
}
