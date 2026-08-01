package com.smileproxyprivate.smileoskolok;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class KeyBindings {
    
    private static KeyBinding toggleHighlight;
    
    public static void register() {
        toggleHighlight = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.smileoskolok.toggle",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_Z,
            "category.smileoskolok"
        ));
        
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            KeyBinding keyBinding = toggleHighlight;
            if (keyBinding == null) return;
            
            while (keyBinding.wasPressed()) {
                EntityHighlightRenderer.enabled = !EntityHighlightRenderer.enabled;
                
                if (client.player != null) {
                    String status = EntityHighlightRenderer.enabled ? "включена" : "выключена";
                    client.player.sendMessage(
                        Text.literal("§aПодсветка осколков " + status), 
                        true
                    );
                }
            }
        });
    }
}
