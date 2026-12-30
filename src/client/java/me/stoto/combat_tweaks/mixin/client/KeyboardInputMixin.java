package me.stoto.combat_tweaks.mixin.client;

import me.stoto.combat_tweaks.client.ClientStaminaState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 0 állóképességnél a billentyűállapotból kiveszi az ugrást és a sprintet, így a szerver nem húzza vissza a játékost. */
@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin {

    @Inject(method = "tick", at = @At("TAIL"))
    private void combat_tweaks$blockWhenExhausted(CallbackInfo ci) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.input != (Object) this || !ClientStaminaState.isEmpty()
                || player.isCreative() || player.isSpectator()) {
            return;
        }
        Input keys = player.input.keyPresses;
        if (keys.jump() || keys.sprint()) {
            player.input.keyPresses = new Input(keys.forward(), keys.backward(), keys.left(), keys.right(),
                    false, keys.shift(), false);
        }
    }
}
