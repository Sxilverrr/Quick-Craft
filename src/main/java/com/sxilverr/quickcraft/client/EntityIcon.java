package com.sxilverr.quickcraft.client;

import com.sxilverr.quickcraft.config.QuickCraftClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public final class EntityIcon {
    private static final long SPIN_PERIOD_MS = 15000L;
    private static final long ANIM_TICK_INTERVAL_MS = 50L;
    private static final float WALK_ANIM_SPEED = 0.6F;
    private static final float TILT_DEGREES = 15.0F;

    private static final Map<Identifier, Holder> CACHE = new HashMap<>();
    private static Level cacheLevel;

    private EntityIcon() {
    }

    private static final class Holder {
        Entity entity;
        long lastAnimTickMs;
    }

    private static Holder holder(Identifier entityId) {
        Level level = Minecraft.getInstance().level;
        if (level == null) return null;
        if (cacheLevel != level) {
            cacheLevel = level;
            CACHE.clear();
        }
        return CACHE.computeIfAbsent(entityId, id -> {
            Holder holder = new Holder();
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
            if (type != null) {
                try {
                    holder.entity = type.create(level, EntitySpawnReason.LOAD);
                    if (holder.entity != null) holder.entity.setId(-1 - CACHE.size());
                } catch (Throwable ignored) {
                }
            }
            return holder;
        });
    }

    public static void render(GuiGraphicsExtractor graphics, int x, int y, int w, int h, Identifier entityId) {
        Holder holder = entityId == null ? null : holder(entityId);
        EntityRenderState state = holder == null || holder.entity == null ? null : extract(holder);
        if (state == null) {
            fallback(graphics, x, y, w, h, entityId);
            return;
        }
        Entity entity = holder.entity;
        float bbHeight = Math.max(entity.getBbHeight(), 0.1F);
        float bbWidth = Math.max(entity.getBbWidth(), 0.1F);
        float scale = Math.min(h / bbHeight, w / bbWidth);
        float yaw = QuickCraftClientConfig.entitySpin()
                ? (System.currentTimeMillis() % SPIN_PERIOD_MS) / (float) SPIN_PERIOD_MS * 360.0F * (float) QuickCraftClientConfig.entitySpinSpeed()
                : 0.0F;
        IconPip.submit(graphics, state, null, x + w / 2.0F, y + h / 2.0F + bbHeight * scale / 2.0F, scale,
                Math.max(bbHeight, bbWidth) * 1.5F, TILT_DEGREES, yaw);
    }

    private static EntityRenderState extract(Holder holder) {
        advance(holder);
        try {
            EntityRenderState state = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(holder.entity).createRenderState(holder.entity, 1.0F);
            state.lightCoords = LightCoordsUtil.FULL_BRIGHT;
            state.shadowPieces.clear();
            state.outlineColor = 0;
            return state;
        } catch (Throwable t) {
            return null;
        }
    }

    private static void advance(Holder holder) {
        boolean idle = QuickCraftClientConfig.entityIdle();
        boolean walk = QuickCraftClientConfig.entityWalk();
        if (!idle && !walk) return;
        long now = System.currentTimeMillis();
        if (holder.lastAnimTickMs == 0L) {
            holder.lastAnimTickMs = now;
            return;
        }
        long elapsed = now - holder.lastAnimTickMs;
        if (elapsed < ANIM_TICK_INTERVAL_MS) return;
        long ticks;
        if (elapsed > ANIM_TICK_INTERVAL_MS * 4L) {
            ticks = 1L;
            holder.lastAnimTickMs = now;
        } else {
            ticks = elapsed / ANIM_TICK_INTERVAL_MS;
            holder.lastAnimTickMs += ticks * ANIM_TICK_INTERVAL_MS;
        }
        LivingEntity living = holder.entity instanceof LivingEntity le ? le : null;
        for (long i = 0; i < ticks; i++) {
            if (idle) holder.entity.tickCount++;
            if (walk && living != null) living.walkAnimation.update(WALK_ANIM_SPEED, 1.0F, 1.0F);
        }
    }

    private static void fallback(GuiGraphicsExtractor graphics, int x, int y, int w, int h, Identifier entityId) {
        EntityType<?> type = entityId == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(entityId).orElse(null);
        Item egg = type == null ? Items.SPAWNER : SpawnEggItem.byId(type).map(holder -> holder.value()).orElse(Items.SPAWNER);
        graphics.fakeItem(new ItemStack(egg), x + (w - 16) / 2, y + (h - 16) / 2);
    }
}
