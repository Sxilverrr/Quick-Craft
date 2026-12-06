package com.sxilverr.quickcraft.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.sxilverr.quickcraft.mixin.GuiGraphicsAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix3x2fStack;
import org.joml.Vector2f;
import org.jspecify.annotations.Nullable;
//? if <26.2 {
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
//?}

public class IconPip extends PictureInPictureRenderer<IconPip.State> {
    private static final BlockDisplayContext DISPLAY_CONTEXT = BlockDisplayContext.create();
    private final BlockModelRenderState blockModel = new BlockModelRenderState();

    public record State(@Nullable EntityRenderState entity, @Nullable BlockState block, float offsetX, float offsetY,
                        float tilt, float yaw, int x0, int y0, int x1, int y1, float scale,
                        @Nullable ScreenRectangle scissorArea, @Nullable ScreenRectangle bounds)
            implements PictureInPictureRenderState {
    }

    //? if <26.2 {
    public IconPip(MultiBufferSource.BufferSource buffers) {
        super(buffers);
    }

    @Override
    protected void renderToTexture(State state, PoseStack pose) {
        Minecraft mc = Minecraft.getInstance();
        mc.gameRenderer.getLighting().setupFor(lighting(state));
        FeatureRenderDispatcher features = mc.gameRenderer.getFeatureRenderDispatcher();
        try {
            draw(state, pose, features.getSubmitNodeStorage());
            features.renderAllFeatures();
        } catch (Throwable ignored) {
            features.getSubmitNodeStorage().clear();
        }
    }
    //?} else {
    /*@Override
    protected void renderToTexture(State state, PoseStack pose, SubmitNodeCollector collector) {
        Minecraft.getInstance().gameRenderer.lighting().setupFor(lighting(state));
        try {
            draw(state, pose, collector);
        } catch (Throwable ignored) {
        }
    }
    *///?}

    private static Lighting.Entry lighting(State state) {
        return state.entity() != null ? Lighting.Entry.ENTITY_IN_UI : Lighting.Entry.ITEMS_3D;
    }

    static void submit(GuiGraphicsExtractor graphics, @Nullable EntityRenderState entity, @Nullable BlockState block,
                       float x, float y, float scale, float radius, float tilt, float yaw) {
        Matrix3x2fStack pose = graphics.pose();
        Vector2f center = pose.transformPosition(new Vector2f(x, y));
        float screenScale = scale * (float) Math.hypot(pose.m00(), pose.m01());
        int reach = Mth.ceil(radius * screenScale);
        ScreenRectangle scissor = graphics.textRenderer().defaultParameters().scissor();
        ScreenRectangle area = new ScreenRectangle(Mth.floor(center.x) - reach, Mth.floor(center.y) - reach, reach * 2 + 1, reach * 2 + 1)
                .intersection(new ScreenRectangle(0, 0, graphics.guiWidth(), graphics.guiHeight()));
        if (area != null && scissor != null) area = area.intersection(scissor);
        if (area == null || area.width() <= 0 || area.height() <= 0) return;
        ((GuiGraphicsAccessor) graphics).quickcraft$guiRenderState().addPicturesInPictureState(new State(entity, block,
                center.x - (area.left() + area.right()) / 2.0F, center.y - (area.top() + area.bottom()) / 2.0F, tilt, yaw,
                area.left(), area.top(), area.right(), area.bottom(), screenScale, scissor, area));
    }

    @Override
    public Class<State> getRenderStateClass() {
        return State.class;
    }

    @Override
    protected float getTranslateY(int height, int guiScale) {
        return height / 2.0F;
    }

    private void draw(State state, PoseStack pose, SubmitNodeCollector collector) {
        Minecraft mc = Minecraft.getInstance();
        pose.translate(state.offsetX() / state.scale(), state.offsetY() / state.scale(), 0.0F);
        pose.mulPose(Axis.XP.rotationDegrees(180.0F + state.tilt()));
        pose.mulPose(Axis.YP.rotationDegrees(state.yaw()));
        if (state.entity() != null) {
            mc.getEntityRenderDispatcher().submit(state.entity(), new CameraRenderState(), 0.0D, 0.0D, 0.0D, pose, collector);
        } else if (state.block() != null) {
            pose.translate(-0.5F, -0.5F, -0.5F);
            new BlockModelResolver(mc.getModelManager()).update(blockModel, state.block(), DISPLAY_CONTEXT);
            blockModel.submit(pose, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
        }
    }

    @Override
    protected String getTextureLabel() {
        return "quickcraft_icon";
    }
}
