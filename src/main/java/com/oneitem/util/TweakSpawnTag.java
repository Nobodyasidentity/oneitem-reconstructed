package com.oneitem.util;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

public final class TweakSpawnTag {
   public static final AttachmentType<Boolean> ATTACHMENT = AttachmentRegistry.createPersistent(
      Identifier.fromNamespaceAndPath("oneitem", "tweak_spawned"), Codec.BOOL
   );

   private TweakSpawnTag() {
   }

   public static void init() {
      if (ATTACHMENT == null) {
         throw new IllegalStateException("attachment failed to register");
      }
   }

   public static void mark(Entity entity) {
      entity.setAttached(ATTACHMENT, Boolean.TRUE);
   }

   public static boolean isMarked(Entity entity) {
      return entity.hasAttached(ATTACHMENT);
   }
}
