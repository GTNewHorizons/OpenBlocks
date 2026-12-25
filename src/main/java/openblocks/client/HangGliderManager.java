package openblocks.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraftforge.event.world.WorldEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import openblocks.common.entity.EntityHangGlider;

public class HangGliderManager {

    private final Map<Integer, EntityHangGlider> glidersByPlayerId = new HashMap<>();

    public void register(Entity player, EntityHangGlider glider) {
        glidersByPlayerId.put(player.getEntityId(), glider);
    }

    public void unregister(Entity player, EntityHangGlider glider) {
        // Entity.equals only compares entity ids, so Map.remove(key, value) could drop a replacement glider
        if (getGlider(player) == glider) {
            glidersByPlayerId.remove(player.getEntityId());
        }
    }

    @SubscribeEvent
    public void onRenderTickStart(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START && Minecraft.getMinecraft().theWorld != null) {
            updateGliders();
        }
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (event.world.isRemote) {
            removeGliders(event.world);
        }
    }

    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        // event is fired from the network thread
        Minecraft.getMinecraft().func_152344_a(this::clear);
    }

    private void updateGliders() {
        for (final EntityHangGlider glider : new ArrayList<>(glidersByPlayerId.values())) {
            glider.followPlayer();
        }
    }

    private void removeGliders(World world) {
        for (final EntityHangGlider glider : new ArrayList<>(glidersByPlayerId.values())) {
            if (glider.worldObj == world) glider.setDead();
        }
    }

    private void clear() {
        for (final EntityHangGlider glider : new ArrayList<>(glidersByPlayerId.values())) {
            glider.setDead();
        }
        glidersByPlayerId.clear();
    }

    public EntityHangGlider getGlider(Entity player) {
        return glidersByPlayerId.get(player.getEntityId());
    }
}
