package com.oneitem.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

@Environment(EnvType.CLIENT)
public class AmethystShardRenderState extends EntityRenderState {
   public float yRot;
   public float xRot;
}
