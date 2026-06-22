package com.oneitem.init;

import com.oneitem.entity.AmethystShardEntity;
import com.oneitem.entity.PartialCowEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.animal.cow.Cow;

public class OneItemModEntities {
   public static EntityType<PartialCowEntity> PARTIAL_COW;
   public static EntityType<AmethystShardEntity> AMETHYST_SHARD;

   public static void load() {
      ResourceKey<EntityType<?>> partialCowKey = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("oneitem", "partial_cow"));
      PARTIAL_COW = (EntityType<PartialCowEntity>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE, partialCowKey, Builder.of(PartialCowEntity::new, MobCategory.CREATURE).sized(0.9F, 1.4F).build(partialCowKey)
      );
      FabricDefaultAttributeRegistry.register(PARTIAL_COW, Cow.createAttributes());
      ResourceKey<EntityType<?>> shardKey = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("oneitem", "amethyst_shard"));
      AMETHYST_SHARD = (EntityType<AmethystShardEntity>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         shardKey,
         Builder.of(AmethystShardEntity::new, MobCategory.MISC).sized(0.4F, 0.4F).clientTrackingRange(16).updateInterval(2).build(shardKey)
      );
   }
}
