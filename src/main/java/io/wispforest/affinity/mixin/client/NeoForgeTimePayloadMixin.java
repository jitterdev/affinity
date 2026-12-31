package io.wispforest.affinity.mixin.client;

import io.wispforest.affinity.misc.CelestialZoomer;
import io.wispforest.affinity.misc.CompatMixin;
import io.wispforest.affinity.worldgen.AffinityWorldgen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.chunk.EmptyChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.Objects;

@CompatMixin("neoforge")
@Mixin(targets = "net.neoforged.neoforge.network.handlers.ClientPayloadHandler")
public class NeoForgeTimePayloadMixin {

    @Unique
    private static ClientWorld affinity$lastWorld = null;

    @ModifyArg(
            method = "handle(Lnet/neoforged/neoforge/network/payload/ClientboundCustomSetTimePayload;Lnet/neoforged/neoforge/network/handling/IPayloadContext;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/world/ClientWorld;setTimeOfDay(J)V")
    )
    private static long itIsAlwaysNightyNight(long serverTimeOfDay) {
        var client = MinecraftClient.getInstance();
        var world = client.world;
        var player = client.player;
        if (world == null || player == null) return serverTimeOfDay;
        if (world.getChunk(player.getBlockPos()) instanceof EmptyChunk) return serverTimeOfDay;

        CelestialZoomer.serverTimeOfDay = serverTimeOfDay;

        var isInWispForest = Objects.equals(world.getBiome(player.getBlockPos()).getKey().orElse(null), AffinityWorldgen.WISP_FOREST_KEY);
        if (isInWispForest) {
            var forestTime = (Math.abs(serverTimeOfDay) / 24000) * -24000 - 18000;

            if (affinity$lastWorld != world) {
                world.setTimeOfDay(forestTime);
            }

            CelestialZoomer.enableOffset(forestTime);
        } else if (CelestialZoomer.offsetEnabled()) {
            CelestialZoomer.disableOffset();
        }

        affinity$lastWorld = world;
        return CelestialZoomer.offsetEnabled() ? world.getTimeOfDay() : serverTimeOfDay;
    }
}
