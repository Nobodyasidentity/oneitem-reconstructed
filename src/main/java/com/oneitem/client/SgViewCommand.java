package com.oneitem.client;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.oneitem.tweak.Tweak;
import com.oneitem.tweak.TweakRegistry;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

@Environment(EnvType.CLIENT)
public final class SgViewCommand {
   private static final String PREFIX = "[sgview] ";
   private static final SuggestionProvider<FabricClientCommandSource> TWEAK_SUGGESTIONS = (ctx, builder) -> {
      String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);

      for (Tweak tweak : TweakRegistry.all()) {
         String path = tweak.id().getPath();
         if (path.toLowerCase(Locale.ROOT).startsWith(remaining)) {
            builder.suggest(path);
         }
      }

      return builder.buildFuture();
   };

   private SgViewCommand() {
   }

   public static void register() {
      ClientCommandRegistrationCallback.EVENT
         .register(
            (ClientCommandRegistrationCallback)(dispatcher, buildContext) -> dispatcher.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)ClientCommands.literal("sgview")
                           .then(ClientCommands.literal("all").executes(ctx -> {
                              TweakViewFilter.showAll();
                              feedback((FabricClientCommandSource)ctx.getSource(), "Showing all tweaks.");
                              return 1;
                           })))
                        .then(ClientCommands.literal("none").executes(ctx -> {
                           TweakViewFilter.showNone();
                           feedback((FabricClientCommandSource)ctx.getSource(), "Cleared the tweak list.");
                           return 1;
                        })))
                     .then(
                        ClientCommands.literal("show")
                           .then(
                              ClientCommands.argument("tweak", StringArgumentType.word())
                                 .suggests(TWEAK_SUGGESTIONS)
                                 .executes(ctx -> showTweak((FabricClientCommandSource)ctx.getSource(), StringArgumentType.getString(ctx, "tweak")))
                           )
                     ))
                  .then(
                     ClientCommands.literal("hide")
                        .then(
                           ClientCommands.argument("tweak", StringArgumentType.word())
                              .suggests(TWEAK_SUGGESTIONS)
                              .executes(ctx -> hideTweak((FabricClientCommandSource)ctx.getSource(), StringArgumentType.getString(ctx, "tweak")))
                        )
                  )
            )
         );
   }

   private static int showTweak(FabricClientCommandSource source, String arg) {
      Tweak tweak = resolve(arg);
      if (tweak == null) {
         source.sendError(Component.literal("[sgview] Unknown tweak: " + arg));
         return 0;
      } else {
         boolean added = TweakViewFilter.show(tweak.id());
         String verb = added ? "Now showing: " : "Already showing: ";
         feedback(source, verb + tweak.displayName() + " (" + TweakViewFilter.visibleCount() + " total)");
         return 1;
      }
   }

   private static int hideTweak(FabricClientCommandSource source, String arg) {
      Tweak tweak = resolve(arg);
      if (tweak == null) {
         source.sendError(Component.literal("[sgview] Unknown tweak: " + arg));
         return 0;
      } else {
         boolean removed = TweakViewFilter.hide(tweak.id());
         String verb = removed ? "Hid: " : "Already hidden: ";
         feedback(source, verb + tweak.displayName() + " (" + TweakViewFilter.visibleCount() + " showing)");
         return 1;
      }
   }

   private static Tweak resolve(String arg) {
      Tweak byPath = TweakRegistry.get(Identifier.fromNamespaceAndPath("oneitem", arg)).orElse(null);
      if (byPath != null) {
         return byPath;
      }

      Identifier full = Identifier.tryParse(arg);
      return full == null ? null : TweakRegistry.get(full).orElse(null);
   }

   private static void feedback(FabricClientCommandSource source, String message) {
      source.sendFeedback(Component.literal("[sgview] " + message));
   }
}
