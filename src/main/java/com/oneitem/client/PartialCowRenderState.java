package com.oneitem.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.entity.state.CowRenderState;

@Environment(EnvType.CLIENT)
public class PartialCowRenderState extends CowRenderState {
   public int textureVariant;
}
