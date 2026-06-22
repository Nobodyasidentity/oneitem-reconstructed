package com.oneitem.tweak.behavior;

import com.oneitem.util.Advancements;
import java.util.Random;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public class DamageDealerBehavior implements TweakBehavior {
   private static final float OVERKILL_THRESHOLD = 100.0F;
   private static final int SNARK_THRESHOLD_HARDER = 250;
   private static final String[] SNARKY_REGULAR = new String[]{
      "That's such overkill, wow",
      "Save some for the rest of us!",
      "Whoa! Big number!",
      "...is that legal?",
      "Easy there, champ",
      "That's a serious thwack",
      "Did you really need to do that?",
      "Yikes. Yikes!"
   };
   private static final String[] SNARKY_EXTREME = new String[]{
      "Excuse me, what?", "How. HOW.", "I'm calling the manager", "Touch grass after that one", "That mob did NOT deserve that"
   };
   private final Random rng = new Random();

   @Override
   public void onDamageDealt(ServerPlayer player, ItemStack stack, LivingEntity victim, DamageSource source, float damage) {
      if (!(damage <= 0.0F)) {
         if (player.level() instanceof ServerLevel level) {
            MinecraftServer var15 = level.getServer();
            Advancements.awardTweak(player, "damage_dealer");
            int rounded = Math.round(damage);
            MutableComponent name = Component.literal(player.getName().getString()).setStyle(Style.EMPTY.withColor(TextColor.fromRgb(16772761)).withBold(true));
            MutableComponent message = Component.literal(" just dealt ")
               .append(Component.literal(String.valueOf(rounded)).setStyle(Style.EMPTY.withColor(TextColor.fromRgb(16746564)).withBold(true)))
               .append(Component.literal(" damage!"));
            MutableComponent line = name.copy().append(message).setStyle(Style.EMPTY.withColor(TextColor.fromRgb(16763938)));
            var15.getPlayerList().broadcastSystemMessage(line, false);
            if (damage > 100.0F) {
               String[] pool = damage > 250.0F ? SNARKY_EXTREME : SNARKY_REGULAR;
               String snark = pool[this.rng.nextInt(pool.length)];
               Component snarkLine = Component.literal(snark).setStyle(Style.EMPTY.withColor(TextColor.fromRgb(16737962)).withItalic(true));
               var15.getPlayerList().broadcastSystemMessage(snarkLine, false);
            }
         }
      }
   }
}
