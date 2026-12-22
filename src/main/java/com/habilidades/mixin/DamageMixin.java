package com.habilidades.mixin;

import com.habilidades.core.Skill;
import com.habilidades.mc.Bonus;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.SwordItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** PlayerEntity redefine applyDamage, por eso se apunta a las dos clases. */
@Mixin({LivingEntity.class, PlayerEntity.class})
public abstract class DamageMixin {
    @ModifyVariable(method = "applyDamage", at = @At("HEAD"), argsOnly = true)
    private float rpg$damage(float amount, DamageSource source) {
        float result = amount;
        if (source.getAttacker() instanceof PlayerEntity) {
            PlayerEntity attacker = (PlayerEntity) source.getAttacker();
            Skill s = null;
            if (source.isProjectile()) {
                if (source.getSource() instanceof PersistentProjectileEntity && !(source.getSource() instanceof TridentEntity)) s = Skill.ARQUERIA;
            } else if (attacker.getMainHandStack().getItem() instanceof SwordItem) s = Skill.ESPADAS;
            else if (attacker.getMainHandStack().getItem() instanceof AxeItem) s = Skill.HACHAS;
            else if (attacker.getMainHandStack().isEmpty()) s = Skill.CUERPO_A_CUERPO;
            if (s != null) result *= 1f + 0.05f * Bonus.of(attacker, s);
        }
        if ((Object) this instanceof PlayerEntity) {
            result *= 1f - 0.05f * Bonus.of((PlayerEntity) (Object) this, Skill.DEFENSA);
        }
        return result;
    }
}
