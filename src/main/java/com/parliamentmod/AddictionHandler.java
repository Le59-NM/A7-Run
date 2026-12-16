package com.parliamentmod;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/**
 * Logik des Effekts Raucher (Sucht in 3 Stufen) und Krebs.
 *
 * <ul>
 *   <li>Stufe 1: direkt nach der Zigarette, 10 Minuten. Zufällig 1 Herz Schaden, maximal 15 Mal.</li>
 *   <li>Stufe 2: nach 10 Minuten bis Minute 30 (20 Minuten). Langsamkeit, Schwäche und
 *       zufällig 1 Herz Schaden, maximal 30 Mal.</li>
 *   <li>Stufe 3: danach, für immer. Alles von oben plus Abbaulähmung und Übelkeit.
 *       Schaden ohne Obergrenze.</li>
 * </ul>
 *
 * Eine Zigarette setzt auf Stufe 1 zurück. Wer einmal geraucht hat, wird die Sucht nie wieder los.
 * Der Zustand wird am Spieler gespeichert, deshalb hilft Milch nicht.
 */
public final class AddictionHandler {
	public static final AttachmentType<AddictionState> STATE = AttachmentRegistry.create(
			ParliamentMod.id("addiction"),
			builder -> builder.persistent(AddictionState.CODEC).copyOnDeath());

	public static final int SECOND = 20;
	public static final int MINUTE = 60 * SECOND;

	public static final int STAGE_1_TICKS = 10 * MINUTE;
	public static final int STAGE_2_TICKS = 20 * MINUTE;
	public static final int STAGE_1_MAX_HITS = 15;
	public static final int STAGE_2_MAX_HITS = 30;

	/** Chance pro Sekunde auf 1 Herz Schaden. 2,5 % ergibt im Schnitt 15 Treffer in 10 Minuten. */
	public static final float HIT_CHANCE_PER_SECOND = 0.025f;
	/** Chance, beim Rauchen Krebs zu bekommen (0,1 %). */
	public static final float CANCER_CHANCE = 0.001f;
	/** Krebs: einmal pro Minute ein halbes Herz maximale Leben weniger, bis nur noch ein halbes Herz übrig ist. */
	public static final int CANCER_INTERVAL = MINUTE;
	public static final Identifier CANCER_MODIFIER = ParliamentMod.id("krebs");

	public static final float ONE_HEART = 2.0f;

	private AddictionHandler() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(AddictionHandler::tick);

		// Krebs endet mit dem Tod (die maximalen Leben kommen zurück), die Sucht bleibt.
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
			AddictionState state = newPlayer.getAttached(STATE);
			if (!alive && state != null && state.cancer()) {
				newPlayer.setAttached(STATE, new AddictionState(state.stage(), state.ticks(), state.hits(), false, 0));
				newPlayer.removeEffect(ParliamentMod.KREBS);
			}
			applyCancerLoss(newPlayer, alive && state != null ? state.cancerLoss() : 0);
		});
	}

	/** Wird aufgerufen, wenn der Spieler eine Zigarette fertig geraucht hat. */
	public static void onSmoke(ServerPlayer player) {
		AddictionState old = player.getAttached(STATE);
		boolean cancer = old != null && old.cancer();

		if (!cancer && player.getRandom().nextFloat() < CANCER_CHANCE) {
			cancer = true;
		}

		int cancerLoss = old != null ? old.cancerLoss() : 0;
		player.setAttached(STATE, new AddictionState(1, 0, 0, cancer, cancerLoss));

		// Raucher sofort auf Stufe 1 (10 Minuten) setzen.
		player.removeEffect(ParliamentMod.RAUCHER);
		player.removeEffect(MobEffects.SLOWNESS);
		player.removeEffect(MobEffects.WEAKNESS);
		player.removeEffect(MobEffects.MINING_FATIGUE);
		player.removeEffect(MobEffects.NAUSEA);
		player.addEffect(new MobEffectInstance(ParliamentMod.RAUCHER, STAGE_1_TICKS, 0, false, false, true));
		if (cancer) {
			showEffect(player, ParliamentMod.KREBS, MobEffectInstance.INFINITE_DURATION, 0);
		}
	}

	private static void tick(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			AddictionState state = player.getAttached(STATE);
			if (state == null || (state.stage() == 0 && !state.cancer())) {
				continue;
			}
			AddictionState next = tickPlayer(player, state);
			if (!next.equals(state)) {
				player.setAttached(STATE, next);
			}
		}
	}

	private static AddictionState tickPlayer(ServerPlayer player, AddictionState state) {
		int stage = state.stage();
		int ticks = state.ticks() + 1;
		int hits = state.hits();
		int cancerLoss = state.cancerLoss();

		// Stufenwechsel
		if (stage == 1 && ticks >= STAGE_1_TICKS) {
			stage = 2;
			ticks = 0;
			hits = 0;
		} else if (stage == 2 && ticks >= STAGE_2_TICKS) {
			stage = 3;
			ticks = 0;
			hits = 0;
		}
		if (stage == 3) {
			// Stufe 3 hält ewig, der Zähler wird nicht gebraucht.
			ticks = 0;
		}

		ServerLevel level = (ServerLevel) player.level();

		// Einmal pro Sekunde: Effekte auffrischen und Schaden würfeln.
		if (player.tickCount % SECOND == 0) {
			if (stage >= 1) {
				int remaining = switch (stage) {
					case 1 -> STAGE_1_TICKS - ticks;
					case 2 -> STAGE_2_TICKS - ticks;
					default -> MobEffectInstance.INFINITE_DURATION;
				};
				showEffect(player, ParliamentMod.RAUCHER, remaining, stage - 1);

				if (stage >= 2) {
					sideEffect(player, MobEffects.SLOWNESS, 3 * SECOND);
					sideEffect(player, MobEffects.WEAKNESS, 3 * SECOND);
				}
				if (stage >= 3) {
					sideEffect(player, MobEffects.MINING_FATIGUE, 3 * SECOND);
					sideEffect(player, MobEffects.NAUSEA, 10 * SECOND);
				}

				int maxHits = switch (stage) {
					case 1 -> STAGE_1_MAX_HITS;
					case 2 -> STAGE_2_MAX_HITS;
					default -> Integer.MAX_VALUE;
				};
				if (hits < maxHits && player.getRandom().nextFloat() < HIT_CHANCE_PER_SECOND) {
					player.hurtServer(level, player.damageSources().magic(), ONE_HEART);
					hits++;
				}
			}

			if (state.cancer()) {
				showEffect(player, ParliamentMod.KREBS, MobEffectInstance.INFINITE_DURATION, 0);
				// Modifikator auch nach dem Einloggen wieder setzen.
				applyCancerLoss(player, cancerLoss);
			}
		}

		// Krebs tötet nicht selbst: er senkt nur die maximalen Leben bis auf ein halbes Herz.
		if (state.cancer() && player.tickCount % CANCER_INTERVAL == 0) {
			int maxLoss = (int) Math.ceil(baseMaxHealth(player)) - 1;
			if (cancerLoss < maxLoss) {
				cancerLoss++;
				applyCancerLoss(player, cancerLoss);
			}
		}

		return new AddictionState(stage, ticks, hits, state.cancer(), cancerLoss);
	}

	private static double baseMaxHealth(ServerPlayer player) {
		AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
		return maxHealth == null ? 20.0 : maxHealth.getBaseValue();
	}

	/** Setzt den Krebs-Abzug auf die maximalen Leben (1 = halbes Herz). */
	private static void applyCancerLoss(ServerPlayer player, int loss) {
		AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
		if (maxHealth == null) {
			return;
		}
		if (loss <= 0) {
			maxHealth.removeModifier(CANCER_MODIFIER);
			return;
		}
		AttributeModifier current = maxHealth.getModifier(CANCER_MODIFIER);
		if (current == null || current.amount() != -loss) {
			maxHealth.addOrUpdateTransientModifier(new AttributeModifier(CANCER_MODIFIER, -loss, AttributeModifier.Operation.ADD_VALUE));
		}
		if (player.getHealth() > player.getMaxHealth()) {
			player.setHealth(player.getMaxHealth());
		}
	}

	/** Zeigt den Effekt an, falls er fehlt (z.B. nach Milch) oder die Stufe nicht stimmt. */
	private static void showEffect(ServerPlayer player, Holder<MobEffect> effect, int duration, int amplifier) {
		MobEffectInstance current = player.getEffect(effect);
		if (current == null || current.getAmplifier() != amplifier) {
			if (current != null) {
				player.removeEffect(effect);
			}
			player.addEffect(new MobEffectInstance(effect, duration, amplifier, false, false, true));
		}
	}

	private static void sideEffect(ServerPlayer player, Holder<MobEffect> effect, int duration) {
		MobEffectInstance current = player.getEffect(effect);
		if (current == null || current.getDuration() < SECOND * 2 && !current.isInfiniteDuration()) {
			player.addEffect(new MobEffectInstance(effect, duration, 0, true, false, true));
		}
	}
}
