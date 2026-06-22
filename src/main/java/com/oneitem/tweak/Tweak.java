package com.oneitem.tweak;

import java.util.List;
import net.minecraft.resources.Identifier;

public record Tweak(Identifier id, String displayName, String commenter, int color, List<Identifier> appliesTo) {
   public static final int DEFAULT_COLOR = 13404415;

   public boolean appliesTo(Identifier itemId) {
      return this.appliesTo.isEmpty() || this.appliesTo.contains(itemId);
   }
}
