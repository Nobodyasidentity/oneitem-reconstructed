package com.oneitem.init;

import com.oneitem.menu.SuggestionInfuserMenu;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

public class OneItemModMenus {
   public static MenuType<SuggestionInfuserMenu> SUGGESTION_INFUSER;

   public static void load() {
      SUGGESTION_INFUSER = (MenuType<SuggestionInfuserMenu>)Registry.register(
         BuiltInRegistries.MENU,
         Identifier.fromNamespaceAndPath("oneitem", "suggestion_infuser"),
         new MenuType(SuggestionInfuserMenu::new, FeatureFlags.DEFAULT_FLAGS)
      );
   }
}
