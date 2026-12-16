package com.parliamentmod;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Parliament: eine rauchbare Zigarette. */
public class CigaretteItem extends Item {
	public CigaretteItem(Properties properties) {
		super(properties);
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
		if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
			AddictionHandler.onSmoke(player);
			serverLevel.sendParticles(ParticleTypes.SMOKE,
					player.getX(), player.getEyeY(), player.getZ(),
					12, 0.2, 0.1, 0.2, 0.02);
		}
		return super.finishUsingItem(stack, level, entity);
	}
}
