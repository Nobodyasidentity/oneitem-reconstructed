package com.oneitem.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.oneitem.OneItemMod;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

@Environment(EnvType.CLIENT)
public final class MaskedAmethystTextures {
   private static final Identifier AMETHYST_TEXTURE = Identifier.fromNamespaceAndPath("minecraft", "textures/block/amethyst_block.png");
   private static final Map<Identifier, Identifier> CACHE = new HashMap<>();

   private MaskedAmethystTextures() {
   }

   public static Identifier getOrCreate(Identifier original) {
      if ("oneitem".equals(original.getNamespace()) && original.getPath().startsWith("cursed/")) {
         return original;
      }

      Identifier cached = CACHE.get(original);
      if (cached != null) {
         return cached;
      }

      Identifier generated = tryGenerate(original);
      if (generated == null) {
         return original;
      }

      CACHE.put(original, generated);
      return generated;
   }

   private static Identifier tryGenerate(Identifier original) {
      NativeImage origImage = loadOriginalOwned(original);
      if (origImage == null) {
         return null;
      }

      NativeImage amethystImage;
      try {
         amethystImage = loadResourceImage(Minecraft.getInstance().getResourceManager(), AMETHYST_TEXTURE);
      } catch (IOException e) {
         OneItemMod.LOGGER.warn("Curse overlay: failed to load amethyst texture {}", AMETHYST_TEXTURE, e);
         origImage.close();
         return null;
      }

      NativeImage masked = new NativeImage(origImage.getWidth(), origImage.getHeight(), false);
      int amethystW = amethystImage.getWidth();
      int amethystH = amethystImage.getHeight();

      for (int y = 0; y < origImage.getHeight(); y++) {
         for (int x = 0; x < origImage.getWidth(); x++) {
            int origPixel = origImage.getPixel(x, y);
            int origAlpha = origPixel >> 24 & 0xFF;
            if (origAlpha == 0) {
               masked.setPixel(x, y, 0);
            } else {
               int amePixel = amethystImage.getPixel(x % amethystW, y % amethystH);
               int ameRgb = amePixel & 16777215;
               masked.setPixel(x, y, origAlpha << 24 | ameRgb);
            }
         }
      }

      origImage.close();
      amethystImage.close();
      Identifier dynId = Identifier.fromNamespaceAndPath("oneitem", "cursed/" + sanitize(original));
      DynamicTexture dynTex = new DynamicTexture(() -> "oneitem/cursed:" + original, masked);
      Minecraft.getInstance().getTextureManager().register(dynId, dynTex);
      return dynId;
   }

   private static NativeImage loadOriginalOwned(Identifier original) {
      ResourceManager rm = Minecraft.getInstance().getResourceManager();
      Optional<Resource> opt = rm.getResource(original);
      if (opt.isPresent()) {
         try (InputStream is = opt.get().open()) {
            return NativeImage.read(is);
         } catch (IOException e) {
            OneItemMod.LOGGER.warn("Curse overlay: failed to read resource texture {}", original, e);
         }
      }

      if (Minecraft.getInstance().getTextureManager().getTexture(original) instanceof DynamicTexture dyn) {
         NativeImage live = dyn.getPixels();
         if (live != null) {
            NativeImage copy = new NativeImage(live.getWidth(), live.getHeight(), false);
            copy.copyFrom(live);
            return copy;
         }
      }

      return null;
   }

   private static NativeImage loadResourceImage(ResourceManager rm, Identifier id) throws IOException {
      Optional<Resource> opt = rm.getResource(id);
      if (opt.isEmpty()) {
         throw new IOException("Resource not found: " + id);
      }

      try (InputStream is = opt.get().open()) {
         return NativeImage.read(is);
      }
   }

   private static String sanitize(Identifier id) {
      return id.getNamespace() + "_" + id.getPath().replace('/', '_').replace('.', '_');
   }
}
