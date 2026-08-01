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
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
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
        
        Tessellator tessellator = Tessellator.getInstance();
        
        matrices.push();
        
        // Настройка рендеринга для правильного отображения
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.lineWidth(3.0f);
        
        try {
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
            } else {
                // Буфер остался бы в состоянии построения и сломал бы следующий кадр
                tessellator.clear();
            }
        } catch (Exception e) {
            // Исключение из колбэка рендера уронило бы клиент, поэтому оно
            // логируется, подсветка отключается, а состояние восстанавливается ниже
            enabled = false;
            tessellator.clear();
            SmileOskolok.LOGGER.error("Failed to render shard highlight, disabling it", e);
            
            client.player.sendMessage(
                Text.literal("§cПодсветка осколков отключена из-за ошибки, подробности в логе"),
                false
            );
        } finally {
            RenderSystem.lineWidth(1.0f);
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.disableBlend();
            
            matrices.pop();
        }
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
                    ItemStack stack = itemDisplay.getItemStack();
                    if (isShardItem(stack)) {
                        return true;
                    }
                }
            }
            
            // Также проверяем по кастомному имени самого interaction
            String name = customNameOrNull(interaction);
            if (name != null && (name.contains("осколок") || name.contains("shard"))) {
                return true;
            }
            
            // Если рядом нет осколка, НЕ подсвечиваем
            return false;
        }
        
        // Проверяем Item Display entities с точными NBT данными
        if (entity instanceof DisplayEntity.ItemDisplayEntity itemDisplay) {
            ItemStack stack = itemDisplay.getItemStack();
            if (isShardItem(stack)) {
                return true;
            }
        }
        
        // Fallback: проверяем Armor Stands с кастомными именами
        if (entity instanceof ArmorStandEntity armorStand) {
            String name = customNameOrNull(armorStand);
            if (name != null &&
                (name.contains("осколок") || name.contains("shard") ||
                 name.contains("золот") || name.contains("gold") ||
                 name.contains("алмаз") || name.contains("diamond"))) {
                return true;
            }
            
            // Проверяем предметы в руках armor stand
            for (ItemStack stack : armorStand.getHandItems()) {
                if (isShardItem(stack)) {
                    return true;
                }
            }
        }
        
        // Общая проверка по кастомному имени для любых сущностей
        String customName = customNameOrNull(entity);
        if (customName != null &&
            (customName.contains("осколок") || customName.contains("shard") ||
             customName.contains("золот") || customName.contains("gold") ||
             customName.contains("алмаз") || customName.contains("diamond"))) {
            return true;
        }
        
        return false;
    }
    
    private static String customNameOrNull(Entity entity) {
        Text customName = entity.getCustomName();
        return customName == null ? null : customName.getString().toLowerCase();
    }
    
    // Вспомогательный метод для проверки, является ли предмет осколком
    private static boolean isShardItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        
        // В Minecraft 1.21.4+ используется система компонентов
        net.minecraft.component.type.CustomModelDataComponent customModelData = 
            stack.get(net.minecraft.component.DataComponentTypes.CUSTOM_MODEL_DATA);
        if (customModelData != null) {
            // CustomModelDataComponent - это record с полем value
            // Алмазный осколок: diamond с CustomModelData = 1
            if (stack.isOf(Items.DIAMOND)) {
                return true; // Временно подсвечиваем все алмазы для отладки
            }
            
            // Золотой осколок: gold_ingot с CustomModelData = 1
            if (stack.isOf(Items.GOLD_INGOT)) {
                return true; // Временно подсвечиваем все золотые слитки для отладки
            }
        }
        
        return false;
    }
    
    private static void drawBox(MatrixStack matrices, BufferBuilder buffer, 
                                double x1, double y1, double z1, 
                                double x2, double y2, double z2,
                                float r, float g, float b, float a) {
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        
        // Нижняя грань
        buffer.vertex(matrix, (float)x1, (float)y1, (float)z1).color(r, g, b, a);
        buffer.vertex(matrix, (float)x2, (float)y1, (float)z1).color(r, g, b, a);
        
        buffer.vertex(matrix, (float)x2, (float)y1, (float)z1).color(r, g, b, a);
        buffer.vertex(matrix, (float)x2, (float)y1, (float)z2).color(r, g, b, a);
        
        buffer.vertex(matrix, (float)x2, (float)y1, (float)z2).color(r, g, b, a);
        buffer.vertex(matrix, (float)x1, (float)y1, (float)z2).color(r, g, b, a);
        
        buffer.vertex(matrix, (float)x1, (float)y1, (float)z2).color(r, g, b, a);
        buffer.vertex(matrix, (float)x1, (float)y1, (float)z1).color(r, g, b, a);
        
        // Верхняя грань
        buffer.vertex(matrix, (float)x1, (float)y2, (float)z1).color(r, g, b, a);
        buffer.vertex(matrix, (float)x2, (float)y2, (float)z1).color(r, g, b, a);
        
        buffer.vertex(matrix, (float)x2, (float)y2, (float)z1).color(r, g, b, a);
        buffer.vertex(matrix, (float)x2, (float)y2, (float)z2).color(r, g, b, a);
        
        buffer.vertex(matrix, (float)x2, (float)y2, (float)z2).color(r, g, b, a);
        buffer.vertex(matrix, (float)x1, (float)y2, (float)z2).color(r, g, b, a);
        
        buffer.vertex(matrix, (float)x1, (float)y2, (float)z2).color(r, g, b, a);
        buffer.vertex(matrix, (float)x1, (float)y2, (float)z1).color(r, g, b, a);
        
        // Вертикальные линии
        buffer.vertex(matrix, (float)x1, (float)y1, (float)z1).color(r, g, b, a);
        buffer.vertex(matrix, (float)x1, (float)y2, (float)z1).color(r, g, b, a);
        
        buffer.vertex(matrix, (float)x2, (float)y1, (float)z1).color(r, g, b, a);
        buffer.vertex(matrix, (float)x2, (float)y2, (float)z1).color(r, g, b, a);
        
        buffer.vertex(matrix, (float)x2, (float)y1, (float)z2).color(r, g, b, a);
        buffer.vertex(matrix, (float)x2, (float)y2, (float)z2).color(r, g, b, a);
        
        buffer.vertex(matrix, (float)x1, (float)y1, (float)z2).color(r, g, b, a);
        buffer.vertex(matrix, (float)x1, (float)y2, (float)z2).color(r, g, b, a);
    }
}
