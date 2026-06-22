package com.oneitem.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public record CameraShakePayload(float intensity, int durationMs) implements CustomPacketPayload {
   public static final Type<CameraShakePayload> TYPE = new Type(Identifier.fromNamespaceAndPath("oneitem", "camera_shake"));
   public static final StreamCodec<FriendlyByteBuf, CameraShakePayload> STREAM_CODEC = CustomPacketPayload.codec(
      CameraShakePayload::write, CameraShakePayload::read
   );

   private static CameraShakePayload read(FriendlyByteBuf buf) {
      return new CameraShakePayload(buf.readFloat(), buf.readVarInt());
   }

   private void write(FriendlyByteBuf buf) {
      buf.writeFloat(this.intensity);
      buf.writeVarInt(this.durationMs);
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
