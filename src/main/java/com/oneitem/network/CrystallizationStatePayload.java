package com.oneitem.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public record CrystallizationStatePayload(int entityId, int stage) implements CustomPacketPayload {
   public static final Type<CrystallizationStatePayload> TYPE = new Type(Identifier.fromNamespaceAndPath("oneitem", "crystallization_state"));
   public static final StreamCodec<FriendlyByteBuf, CrystallizationStatePayload> STREAM_CODEC = CustomPacketPayload.codec(
      CrystallizationStatePayload::write, CrystallizationStatePayload::read
   );

   private static CrystallizationStatePayload read(FriendlyByteBuf buf) {
      return new CrystallizationStatePayload(buf.readVarInt(), buf.readVarInt());
   }

   private void write(FriendlyByteBuf buf) {
      buf.writeVarInt(this.entityId);
      buf.writeVarInt(this.stage);
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
