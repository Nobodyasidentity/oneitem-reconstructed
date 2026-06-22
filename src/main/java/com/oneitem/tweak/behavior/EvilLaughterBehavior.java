package com.oneitem.tweak.behavior;

import com.oneitem.init.OneItemModSounds;
import com.oneitem.util.Advancements;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

public class EvilLaughterBehavior implements TweakBehavior {
   private static final int COOLDOWN_TICKS = 10;
   private static final ConcurrentMap<UUID, Long> LAST_LAUGH_BY_PLAYER = new ConcurrentHashMap<>();

   public static void onPlayerDisconnect(UUID playerId) {
      LAST_LAUGH_BY_PLAYER.remove(playerId);
   }

   @Override
   public void onAttack(ServerPlayer player, ItemStack stack, Entity target) {
      if (player.level() instanceof ServerLevel level) {
         long var15 = level.getGameTime();
         Long last = LAST_LAUGH_BY_PLAYER.get(player.getUUID());
         if (last == null || var15 - last >= 10L) {
            LAST_LAUGH_BY_PLAYER.put(player.getUUID(), var15);
            Advancements.awardTweak(player, "evil_laughter");
            float pitch = 0.9F + level.getRandom().nextFloat() * 0.25F;
            level.playSound(null, target.blockPosition(), OneItemModSounds.EVIL_LAUGH, SoundSource.HOSTILE, 1.0F, pitch);
            double cx = target.getX();
            double cy = target.getY() + target.getBbHeight() * 0.5;
            double cz = target.getZ();
            level.sendParticles(ParticleTypes.SMOKE, cx, cy, cz, 10, 0.4, 0.4, 0.4, 0.05);
            level.sendParticles(ParticleTypes.WITCH, cx, cy, cz, 6, 0.3, 0.3, 0.3, 0.05);
         }
      }
   }
}
