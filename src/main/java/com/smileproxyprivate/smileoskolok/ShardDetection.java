package com.smileproxyprivate.smileoskolok;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/**
 * Общие утилиты для распознавания осколков и совпадений по кастомным именам.
 * Собирает в одном месте логику, которая раньше дублировалась в разных проверках.
 */
public final class ShardDetection {

    /** Ключевые слова, однозначно указывающие на осколок. */
    public static final String[] SHARD_KEYWORDS = {"осколок", "shard"};

    /** Расширенный набор ключевых слов для ценных сущностей (осколки, золото, алмазы). */
    public static final String[] VALUABLE_KEYWORDS = {
        "осколок", "shard", "золот", "gold", "алмаз", "diamond"
    };

    private ShardDetection() {
    }

    /** Проверяет, содержит ли строка хотя бы одно из ключевых слов (без учёта регистра). */
    public static boolean containsAny(String haystack, String... keywords) {
        if (haystack == null) {
            return false;
        }
        String lower = haystack.toLowerCase();
        for (String keyword : keywords) {
            if (lower.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    /** Проверяет кастомное имя сущности на совпадение с любым из ключевых слов. */
    public static boolean nameMatches(Entity entity, String... keywords) {
        if (entity == null || !entity.hasCustomName()) {
            return false;
        }
        return containsAny(entity.getCustomName().getString(), keywords);
    }

    /** Проверяет, является ли предмет осколком. */
    public static boolean isShardItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }

        // В Minecraft 1.21.4+ используется система компонентов
        CustomModelDataComponent customModelData = stack.get(DataComponentTypes.CUSTOM_MODEL_DATA);
        if (customModelData != null) {
            // Алмазный осколок: diamond с CustomModelData = 1
            // Золотой осколок: gold_ingot с CustomModelData = 1
            return stack.isOf(Items.DIAMOND) || stack.isOf(Items.GOLD_INGOT);
        }

        return false;
    }

    /** Проверяет, есть ли среди предметов хотя бы один осколок. */
    public static boolean containsShardItem(Iterable<ItemStack> stacks) {
        if (stacks == null) {
            return false;
        }
        for (ItemStack stack : stacks) {
            if (isShardItem(stack)) {
                return true;
            }
        }
        return false;
    }
}
