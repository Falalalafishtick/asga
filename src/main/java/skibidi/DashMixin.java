package skibidi;

import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.HandSwingC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Server-side ability: every player on this server gets it. */
@Mixin(ServerPlayNetworkHandler.class)
public class DashMixin {
    @Shadow public ServerPlayerEntity player;

    @Unique private static final int COOLDOWN_TICKS = 40; // 20 ticks = 1 second
    @Unique private int nextDash;
    @Unique private int ignoreUntil;

    // Using, placing, mining and dropping also swing the hand, so skip those swings.
    @Inject(method = "onPlayerInteractItem", at = @At("TAIL"))
    private void winddash$use(PlayerInteractItemC2SPacket packet, CallbackInfo ci) {
        ignoreUntil = player.age + 5;
    }

    @Inject(method = "onPlayerInteractBlock", at = @At("TAIL"))
    private void winddash$useBlock(PlayerInteractBlockC2SPacket packet, CallbackInfo ci) {
        ignoreUntil = player.age + 5;
    }

    @Inject(method = "onPlayerAction", at = @At("TAIL"))
    private void winddash$action(PlayerActionC2SPacket packet, CallbackInfo ci) {
        ignoreUntil = player.age + 5;
    }

    @Inject(method = "onHandSwing", at = @At("TAIL"))
    private void winddash$dash(HandSwingC2SPacket packet, CallbackInfo ci) {
        // A respawned player starts again at age 0
        if (nextDash > player.age + COOLDOWN_TICKS) nextDash = 0;
        if (ignoreUntil > player.age + 5) ignoreUntil = 0;

        if (!Module.WIND_DASH.on) return;
        if (packet.getHand() != Hand.MAIN_HAND || player.isSpectator()) return;
        if (!player.getMainHandStack().isOf(Items.WIND_CHARGE)) return;
        if (player.age < nextDash || player.age < ignoreUntil) return;
        nextDash = player.age + COOLDOWN_TICKS;

        Vec3d look = player.getRotationVector();
        player.setVelocity(look.x * 1.3, 0.35 + Math.max(look.y, 0) * 0.5, look.z * 1.3);
        player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
    }
}
