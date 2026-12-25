package openblocks.client;

import net.minecraft.client.Minecraft;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.gameevent.TickEvent.Phase;
import openblocks.OpenBlocks;

public class ClientTickHandler {

    @SubscribeEvent
    public void onRenderTickStart(TickEvent.RenderTickEvent evt) {
        if (evt.phase == Phase.START && Minecraft.getMinecraft().theWorld != null) {
            OpenBlocks.proxy.getHangGliderManager().updateGliders();
        }
    }
}
