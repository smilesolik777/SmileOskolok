package com.smileproxyprivate.smileoskolok;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;

public class SmileOskolokClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Регистрируем рендеринг подсветки
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            EntityHighlightRenderer.render(context);
        });
        
        // Регистрируем клавишу переключения
        KeyBindings.register();
    }
}
