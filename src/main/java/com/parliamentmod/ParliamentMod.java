package com.parliamentmod;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;

public class ParliamentMod implements ModInitializer {
	public static final String MOD_ID = "parliament";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	/** Zigaretten pro Schachtel. Die Zigarette stapelt bis 20, damit genau 20 in eine Schachtel passen. */
	public static final int CIGARETTES_PER_BOX = 20;

	// ---- Effekte ----
	public static final Holder<MobEffect> RAUCHER = registerEffect("raucher", new ModEffect(MobEffectCategory.HARMFUL, 0x8A8A8A));
	public static final Holder<MobEffect> KREBS = registerEffect("krebs", new ModEffect(MobEffectCategory.HARMFUL, 0x5A0A12));

	// ---- Items ----
	/** Füllt 5 Hungerbalken (= 10 Hungerpunkte), kann auch mit vollem Hunger geraucht werden. */
	public static final FoodProperties CIGARETTE_FOOD = new FoodProperties.Builder()
			.nutrition(10)
			.saturationModifier(0.3f)
			.alwaysEdible()
			.build();

	public static final Consumable CIGARETTE_CONSUMABLE = Consumables.defaultFood()
			.consumeSeconds(2.0f)
			.animation(ItemUseAnimation.TOOT_HORN)
			.sound(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.CAMPFIRE_CRACKLE))
			.hasConsumeParticles(false)
			.build();

	public static final Item PARLIAMENT = registerItem("parliament",
			key -> new CigaretteItem(new Item.Properties().setId(key).stacksTo(CIGARETTES_PER_BOX).food(CIGARETTE_FOOD, CIGARETTE_CONSUMABLE)));

	public static final Item PARLIAMENT_SCHACHTEL = registerItem("parliament_schachtel",
			key -> new CigaretteBoxItem(new Item.Properties().setId(key).stacksTo(1).component(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY)));

	@Override
	public void onInitialize() {
		AddictionHandler.register();

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(output -> {
			output.accept(PARLIAMENT);
			output.accept(fullBox());
		});

		LOGGER.info("Parliament geladen. Rauchen ist tödlich.");
	}

	/** Eine volle Schachtel mit 20 Zigaretten. */
	public static ItemStack fullBox() {
		ItemStack box = new ItemStack(PARLIAMENT_SCHACHTEL);
		box.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(List.of(new ItemStackTemplate(PARLIAMENT, CIGARETTES_PER_BOX))));
		return box;
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	private static Holder<MobEffect> registerEffect(String name, MobEffect effect) {
		return Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, id(name), effect);
	}

	private static Item registerItem(String name, java.util.function.Function<ResourceKey<Item>, Item> factory) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(key));
	}
}
