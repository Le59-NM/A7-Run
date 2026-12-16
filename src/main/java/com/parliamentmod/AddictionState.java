package com.parliamentmod;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Suchtzustand eines Spielers.
 *
 * @param stage  0 = nie geraucht, 1-3 = Stufe des Effekts Raucher
 * @param ticks  Ticks seit Beginn der aktuellen Stufe
 * @param hits   Schadens-Treffer in der aktuellen Stufe
 * @param cancer ob der Spieler Krebs hat
 */
public record AddictionState(int stage, int ticks, int hits, boolean cancer) {
	public static final AddictionState NONE = new AddictionState(0, 0, 0, false);

	public static final Codec<AddictionState> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.fieldOf("stage").forGetter(AddictionState::stage),
			Codec.INT.fieldOf("ticks").forGetter(AddictionState::ticks),
			Codec.INT.fieldOf("hits").forGetter(AddictionState::hits),
			Codec.BOOL.fieldOf("cancer").forGetter(AddictionState::cancer)
	).apply(i, AddictionState::new));
}
