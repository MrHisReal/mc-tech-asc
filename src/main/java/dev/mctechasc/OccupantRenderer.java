package dev.mctechasc;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = ComputerUpload.ID, value = Dist.CLIENT)
final class OccupantRenderer extends HumanoidMobRenderer<OccupantBody, PlayerModel<OccupantBody>> {
    private final PlayerModel<OccupantBody> wide;
    private final PlayerModel<OccupantBody> slim;

    private OccupantRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        wide = model;
        slim = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        addLayer(new HumanoidArmorLayer<>(this, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), context.getModelManager()));
    }

    @SubscribeEvent
    static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ComputerUpload.BODY.get(), OccupantRenderer::new);
    }

    private static PlayerSkin skin(OccupantBody body) {
        UUID owner = body.ownerId();
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        PlayerInfo info = connection == null || owner == null ? null : connection.getPlayerInfo(owner);
        return info == null ? DefaultPlayerSkin.get(owner == null ? body.getUUID() : owner) : info.getSkin();
    }

    @Override
    public void render(OccupantBody body, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        model = skin(body).model() == PlayerSkin.Model.SLIM ? slim : wide;
        super.render(body, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(OccupantBody body) {
        return skin(body).texture();
    }
}
