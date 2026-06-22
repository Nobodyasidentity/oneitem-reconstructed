package com.oneitem.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public record ApplyTweakPayload(Identifier tweakId) implements CustomPacketPayload {
   public static final Type<ApplyTweakPayload> TYPE = new Type(Identifier.fromNamespaceAndPath("oneitem", "apply_tweak"));
   public static final StreamCodec<FriendlyByteBuf, ApplyTweakPayload> STREAM_CODEC = CustomPacketPayload.codec(
      ApplyTweakPayload::write, ApplyTweakPayload::read
   );

   private static ApplyTweakPayload read(FriendlyByteBuf buf) {
      return new ApplyTweakPayload(buf.readIdentifier());
   }

   private void write(FriendlyByteBuf buf) {
      buf.writeIdentifier(this.tweakId);
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
