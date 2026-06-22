package com.oneitem.tweak.behavior;

import com.oneitem.init.OneItemModEffects;
import com.oneitem.util.Advancements;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public class CurseOfAmethystBehavior implements TweakBehavior {
   private static final int CURSE_DURATION_TICKS = 2400;

   @Override
   public void onAttack(ServerPlayer player, ItemStack stack, Entity target) {
      if (target instanceof LivingEntity living) {
         if (player.level() instanceof ServerLevel) {
            living.addEffect(new MobEffectInstance(OneItemModEffects.CURSE_OF_AMETHYST, 2400, 0, false, true, true));
            Advancements.awardTweak(player, "curse_of_amethyst");
         }
      }
   }
}
