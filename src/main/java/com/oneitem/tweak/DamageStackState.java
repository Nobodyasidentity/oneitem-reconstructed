package com.oneitem.tweak;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record DamageStackState(int stacks, long lastKillTimeMs) {
   public static final DamageStackState EMPTY = new DamageStackState(0, 0L);
   public static final Codec<DamageStackState> CODEC = RecordCodecBuilder.create(
      instance -> instance.group(
            Codec.INT.fieldOf("stacks").forGetter(DamageStackState::stacks),
            Codec.LONG.fieldOf("last_kill_time_ms").forGetter(DamageStackState::lastKillTimeMs)
         )
         .apply(instance, DamageStackState::new)
   );
   public static final StreamCodec<RegistryFriendlyByteBuf, DamageStackState> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT, DamageStackState::stacks, ByteBufCodecs.VAR_LONG, DamageStackState::lastKillTimeMs, DamageStackState::new
   );
}
