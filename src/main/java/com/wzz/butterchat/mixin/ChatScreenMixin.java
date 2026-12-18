// Modified for the Minecraft 1.21.1 Fabric port.
package com.wzz.butterchat.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin extends Screen {
    @Unique private long butterchat$opened;
    @Unique private long butterchat$closing;
    @Unique private boolean butterchat$posePushed;
    @Unique private static final long BUTTERCHAT_DURATION = 300;
    protected ChatScreenMixin(Component title) { super(title); }

    @Inject(method = "init", at = @At("TAIL"))
    private void butterchat$init(CallbackInfo ci) {
        butterchat$opened = System.currentTimeMillis();
        butterchat$closing = 0;
    }

    @Redirect(method = "keyPressed", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V", ordinal = 0))
    private void butterchat$close(Minecraft client, Screen next) {
        if (next == null) {
            if (butterchat$closing == 0) butterchat$closing = System.currentTimeMillis();
        } else client.setScreen(next);
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void butterchat$renderStart(GuiGraphics graphics, int x, int y, float tick, CallbackInfo ci) {
        long now = System.currentTimeMillis();
        if (butterchat$closing != 0 && now - butterchat$closing >= BUTTERCHAT_DURATION) {
            if (minecraft != null) minecraft.setScreen(null);
            ci.cancel();
            return;
        }
        float progress = butterchat$closing == 0
            ? Mth.clamp((float)(now - butterchat$opened) / BUTTERCHAT_DURATION, 0, 1)
            : 1 - Mth.clamp((float)(now - butterchat$closing) / BUTTERCHAT_DURATION, 0, 1);
        float eased = butterchat$closing == 0 ? butterchat$out(progress) : progress * progress;
        var pose = graphics.pose();
        pose.pushPose();
        butterchat$posePushed = true;
        pose.translate(width / 2f, height, 0);
        float scale = 0.9f + 0.1f * eased;
        pose.scale(scale, scale, 1);
        pose.translate(-width / 2f, -height + (1 - eased) * 30, 0);
        RenderSystem.setShaderColor(1, 1, 1, Mth.clamp(eased, 0, 1));
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void butterchat$renderEnd(GuiGraphics graphics, int x, int y, float tick, CallbackInfo ci) {
        if (butterchat$posePushed) {
            graphics.pose().popPose();
            butterchat$posePushed = false;
            RenderSystem.setShaderColor(1, 1, 1, 1);
        }
    }

    @Unique private static float butterchat$out(float x) {
        float c = 1.70158f;
        return 1 + (c + 1) * (float)Math.pow(x - 1, 3) + c * (float)Math.pow(x - 1, 2);
    }
}
