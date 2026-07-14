package com.hsmourait.lockaim;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

@EventBusSubscriber(modid = LockAim.MODID, value = Dist.CLIENT)
public class LockAimKeyMapping {
    public static final String KEY_CATEGORY = "key.categories.lock_aim";
    public static final String KEY_NAME = "key.lock_aim.lock";

    private static final KeyMapping AIM_KEY = new KeyMapping(
            KEY_NAME,
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_X,
            KEY_CATEGORY
    );

    public static KeyMapping get() {
        return AIM_KEY;
    }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(AIM_KEY);
    }
}