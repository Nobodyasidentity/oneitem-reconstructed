package com.oneitem.tweak;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

public record AppliedTweaks(List<Identifier> tweaks) {
   public static final AppliedTweaks EMPTY = new AppliedTweaks(Collections.emptyList());
   public static final Codec<AppliedTweaks> CODEC = RecordCodecBuilder.create(
      instance -> instance.group(Identifier.CODEC.listOf().fieldOf("tweaks").forGetter(AppliedTweaks::tweaks)).apply(instance, AppliedTweaks::new)
   );
   public static final StreamCodec<RegistryFriendlyByteBuf, AppliedTweaks> STREAM_CODEC = StreamCodec.composite(
      Identifier.STREAM_CODEC.apply(ByteBufCodecs.list()), AppliedTweaks::tweaks, AppliedTweaks::new
   );

   public boolean has(Identifier id) {
      return this.tweaks.contains(id);
   }

   public AppliedTweaks plus(Identifier id) {
      if (this.tweaks.contains(id)) {
         return this;
      }

      List<Identifier> next = new ArrayList<>(this.tweaks);
      next.add(id);
      return new AppliedTweaks(List.copyOf(next));
   }

   public AppliedTweaks minus(Identifier id) {
      if (!this.tweaks.contains(id)) {
         return this;
      }

      List<Identifier> next = new ArrayList<>(this.tweaks);
      next.remove(id);
      return new AppliedTweaks(List.copyOf(next));
   }
}
