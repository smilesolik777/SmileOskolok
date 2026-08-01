package com.smileproxyprivate.smileoskolok;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.decoration.InteractionEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class EntityHighlightRenderer {
    
    // Флаг включения/выключения подсветки
    public static boolean enabled = true;
    
    public static void render(WorldRenderContext context) {
        // Проверяем, включена ли подсветка
        if (!enabled) return;
        
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null) return;
        
        MatrixStack matrices = context.matrixStack();
        Camera camera = context.camera();
        Vec3d cameraPos = camera.getPos();
        
        matrices.push();
        
        // Настройка рендеринга для правильного отображения
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.lineWidth(3.0f);
        
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        
        boolean foundAny = false;
        
        // Проходим по всем сущностям в мире
        for (Entity entity : client.world.getEntities()) {
            if (entity == null || entity == client.player) continue;
            
            // Подсвечиваем ВСЕ InteractionEntity для отладки
            if (entity instanceof InteractionEntity) {
                foundAny = true;
                Box box = entity.getBoundingBox().expand(0.5);
                
                double x1 = box.minX - cameraPos.x;
                double y1 = box.minY - cameraPos.y;
                double z1 = box.minZ - cameraPos.z;
                double x2 = box.maxX - cameraPos.x;
                double y2 = box.maxY - cameraPos.y;
                double z2 = box.maxZ - cameraPos.z;
                
                // Зелёный бокс для всех interaction
                drawBox(matrices, buffer, x1, y1, z1, x2, y2, z2, 0.0f, 1.0f, 0.0f, 1.0f);
            }
        }
        
        if (foundAny) {
            BufferRenderer.drawWithGlobalProgram(buffer.end());
        }
        
        RenderSystem.lineWidth(1.0f);
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        
        matrices.pop();
    }
    
    private static boolean shouldHighlight(Entity entity) {
        // ГЛАВНОЕ: Проверяем Interaction entities (осколки используют этот тип!)
        if (entity instanceof InteractionEntity interaction) {
            // Interaction entity используется для осколков
            // Проверяем ближайшие Item Display entities в радиусе 1 блока
            Vec3d pos = interaction.getPos();
            for (Entity nearby : entity.getWorld().getOtherEntities(entity, 
                    Box.of(pos, 2.0, 2.0, 2.0))) {
                if (nearby instanceof DisplayEntity.ItemDisplayEntity itemDisplay) {
                    if (ShardDetection.isShardItem(itemDisplay.getItemStack())) {
                        return true;
                    }
                }
            }
            
            // Также проверяем по кастомному имени самого interaction
            if (ShardDetection.nameMatches(interaction, ShardDetection.SHARD_KEYWORDS)) {
                return true;
            }
            
            // Если рядом нет осколка, НЕ подсвечиваем
            return false;
        }
        
        // Проверяем Item Display entities с точными NBT данными
        if (entity instanceof DisplayEntity.ItemDisplayEntity itemDisplay) {
            if (ShardDetection.isShardItem(itemDisplay.getItemStack())) {
                return true;
            }
        }
        
        // Fallback: проверяем Armor Stands с кастомными именами
        if (entity instanceof ArmorStandEntity armorStand) {
            if (ShardDetection.nameMatches(armorStand, ShardDetection.VALUABLE_KEYWORDS)) {
                return true;
            }
            
            // Проверяем предметы в руках armor stand
            if (ShardDetection.containsShardItem(armorStand.getHandItems())) {
                return true;
            }
        }
        
        // Общая проверка по кастомному имени для любых сущностей
        return ShardDetection.nameMatches(entity, ShardDetection.VALUABLE_KEYWORDS);
    }
    
    private static void drawBox(MatrixStack matrices, BufferBuilder buffer, 
                                double x1, double y1, double z1, 
                                double x2, double y2, double z2,
                                float r, float g, float b, float a) {
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        
        // Нижняя грань
        line(matrix, buffer, x1, y1, z1, x2, y1, z1, r, g, b, a);
        line(matrix, buffer, x2, y1, z1, x2, y1, z2, r, g, b, a);
        line(matrix, buffer, x2, y1, z2, x1, y1, z2, r, g, b, a);
        line(matrix, buffer, x1, y1, z2, x1, y1, z1, r, g, b, a);
        
        // Верхняя грань
        line(matrix, buffer, x1, y2, z1, x2, y2, z1, r, g, b, a);
        line(matrix, buffer, x2, y2, z1, x2, y2, z2, r, g, b, a);
        line(matrix, buffer, x2, y2, z2, x1, y2, z2, r, g, b, a);
        line(matrix, buffer, x1, y2, z2, x1, y2, z1, r, g, b, a);
        
        // Вертикальные линии
        line(matrix, buffer, x1, y1, z1, x1, y2, z1, r, g, b, a);
        line(matrix, buffer, x2, y1, z1, x2, y2, z1, r, g, b, a);
        line(matrix, buffer, x2, y1, z2, x2, y2, z2, r, g, b, a);
        line(matrix, buffer, x1, y1, z2, x1, y2, z2, r, g, b, a);
    }
    
    // Добавляет одну линию (два вершины) в буфер
    private static void line(Matrix4f matrix, BufferBuilder buffer,
                             double x1, double y1, double z1,
                             double x2, double y2, double z2,
                             float r, float g, float b, float a) {
        buffer.vertex(matrix, (float)x1, (float)y1, (float)z1).color(r, g, b, a);
        buffer.vertex(matrix, (float)x2, (float)y2, (float)z2).color(r, g, b, a);
    }
}
