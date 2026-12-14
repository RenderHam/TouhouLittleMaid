package com.github.tartaricacid.touhoulittlemaid.client;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.MaidEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Vanilla humanoid model + the four reference 64x64 skins (UV layout matches exactly). */
@Environment(EnvType.CLIENT)
public class MaidEntityRenderer extends MobRenderer<MaidEntity, HumanoidModel<MaidEntity>> {
    private static final ResourceLocation[] TEXTURES = {
            texture("nazrin"), texture("tewi_inaba"), texture("kazami_yuka"), texture("saigyouji_yuyuko")
    };

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(TouhouLittleMaid.MOD_ID, "textures/entity/maid/" + name + ".png");
    }

    public MaidEntityRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(MaidEntity maid) {
        return TEXTURES[maid.getVariant()];
    }

    @Override
    protected void setupRotations(MaidEntity maid, PoseStack poseStack, float ageInTicks, float yaw, float partialTicks) {
        super.setupRotations(maid, poseStack, ageInTicks, yaw, partialTicks);
        if (maid.isOrderedToSit()) {
            poseStack.translate(0.0F, -0.3F, 0.0F);
        }
    }
}
