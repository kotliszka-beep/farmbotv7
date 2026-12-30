package dev.farmhand.mixin;

import dev.farmhand.FarmHand;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Stops vanilla from cancelling the bot's block breaking when the attack key is not held. */
@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void farmhand$keepMining(boolean down, CallbackInfo ci) {
        if (FarmHand.BOT.isMining()) ci.cancel();
    }
}
