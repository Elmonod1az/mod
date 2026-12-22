package com.habilidades.mixin;

import com.habilidades.core.Skill;
import com.habilidades.mc.Bonus;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {
    @Inject(method = "getBlockBreakingSpeed", at = @At("RETURN"), cancellable = true)
    private void rpg$speed(BlockState state, CallbackInfoReturnable<Float> cir) {
        PlayerEntity player = (PlayerEntity) (Object) this;
        Item tool = player.getMainHandStack().getItem();
        Skill s = tool instanceof PickaxeItem ? Skill.MINERIA : tool instanceof ShovelItem ? Skill.EXCAVACION
                : tool instanceof AxeItem ? Skill.TALA : null;
        if (s != null) cir.setReturnValue(cir.getReturnValueF() * (1f + 0.10f * Bonus.of(player, s)));
    }

    @ModifyVariable(method = "addExhaustion", at = @At("HEAD"), argsOnly = true)
    private float rpg$exhaustion(float amount) {
        return amount * (1f - 0.10f * Bonus.of((PlayerEntity) (Object) this, Skill.RESISTENCIA));
    }
}
