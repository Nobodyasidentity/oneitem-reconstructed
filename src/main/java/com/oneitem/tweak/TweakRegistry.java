package com.oneitem.tweak;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.oneitem.OneItemMod;
import java.io.BufferedReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.resources.Identifier;

public final class TweakRegistry {
   private static final Map<Identifier, Tweak> TWEAKS = new LinkedHashMap<>();
   private static boolean loaded = false;

   private TweakRegistry() {
   }

   public static void bootstrap() {
      if (!loaded) {
         loaded = true;
         Optional<ModContainer> mod = FabricLoader.getInstance().getModContainer("oneitem");
         if (mod.isEmpty()) {
            OneItemMod.LOGGER.warn("Could not locate mod container; no tweaks loaded.");
         } else {
            Optional<Path> dir = mod.get().findPath("assets/oneitem/sword_tweaks");
            if (dir.isEmpty()) {
               OneItemMod.LOGGER.info("No sword_tweaks directory found in mod resources.");
            } else {
               try (Stream<Path> stream = Files.walk(dir.get())) {
                  stream.filter(p -> p.getFileName().toString().endsWith(".json")).sorted().forEach(TweakRegistry::loadOne);
               } catch (Exception e) {
                  OneItemMod.LOGGER.error("Failed to walk sword_tweaks directory", e);
               }

               OneItemMod.LOGGER.info("Loaded {} sword tweak(s).", TWEAKS.size());
            }
         }
      }
   }

   private static void loadOne(Path path) {
      String fileName = path.getFileName().toString();
      String idPath = fileName.substring(0, fileName.length() - ".json".length());
      Identifier id = Identifier.fromNamespaceAndPath("oneitem", idPath);

      try (BufferedReader reader = Files.newBufferedReader(path)) {
         JsonElement root = JsonParser.parseReader(reader);
         if (root.isJsonObject()) {
            JsonObject obj = root.getAsJsonObject();
            String name = obj.has("name") ? obj.get("name").getAsString() : idPath;
            String commenter = obj.has("commenter") ? obj.get("commenter").getAsString() : "Unknown";
            int color = obj.has("color") ? parseColor(obj.get("color").getAsString()) : 13404415;
            List<Identifier> appliesTo = parseAppliesTo(obj, id);
            TWEAKS.put(id, new Tweak(id, name, commenter, color, appliesTo));
         } else {
            OneItemMod.LOGGER.warn("Tweak {} is not a JSON object; skipping.", id);
         }
      } catch (Exception e) {
         OneItemMod.LOGGER.error("Failed to load tweak {}", id, e);
      }
   }

   private static List<Identifier> parseAppliesTo(JsonObject obj, Identifier tweakId) {
      if (!obj.has("applies_to")) {
         return List.of();
      }

      JsonElement el = obj.get("applies_to");
      if (!el.isJsonArray()) {
         return List.of();
      }

      JsonArray arr = el.getAsJsonArray();
      List<Identifier> out = new ArrayList<>(arr.size());

      for (JsonElement entry : arr) {
         Identifier parsed = Identifier.tryParse(entry.getAsString());
         if (parsed != null) {
            out.add(parsed);
         } else {
            OneItemMod.LOGGER.warn("Tweak {} has invalid applies_to entry: {}", tweakId, entry);
         }
      }

      return List.copyOf(out);
   }

   private static int parseColor(String value) {
      String hex = value.startsWith("#") ? value.substring(1) : value;

      try {
         return Integer.parseInt(hex, 16);
      } catch (NumberFormatException e) {
         return 13404415;
      }
   }

   public static Collection<Tweak> all() {
      return TWEAKS.values();
   }

   public static Optional<Tweak> get(Identifier id) {
      return Optional.ofNullable(TWEAKS.get(id));
   }

   public static boolean contains(Identifier id) {
      return TWEAKS.containsKey(id);
   }
}
