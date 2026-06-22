package com.oneitem.mixin.client;

import com.oneitem.client.access.ModelPartChildrenAccessor;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Environment(EnvType.CLIENT)
@Mixin(ModelPart.class)
public abstract class ModelPartChildrenMixin implements ModelPartChildrenAccessor {
   @Shadow
   @Final
   private Map<String, ModelPart> children;

   @Override
   public Map<String, ModelPart> oneitem$getChildren() {
      return this.children;
   }
}
