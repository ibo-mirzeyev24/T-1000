package com.t1000.mixin;

import com.t1000.T1000Client;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayerEntity.class)
public abstract class AbstractClientPlayerMixin {

    @Inject(method = "getSkinTexture", at = @At("HEAD"), cancellable = true)
    private void t1000$skin(CallbackInfoReturnable<Identifier> cir) {
        AbstractClientPlayerEntity self = (AbstractClientPlayerEntity) (Object) this;
        if (T1000Client.isT1000(self.getUuid())) {
            cir.setReturnValue(T1000Client.TEXTURE);
        }
    }

    @Inject(method = "getModel", at = @At("HEAD"), cancellable = true)
    private void t1000$model(CallbackInfoReturnable<String> cir) {
        AbstractClientPlayerEntity self = (AbstractClientPlayerEntity) (Object) this;
        if (T1000Client.isT1000(self.getUuid())) {
            cir.setReturnValue("default");
        }
    }
}
