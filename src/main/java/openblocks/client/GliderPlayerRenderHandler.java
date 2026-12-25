package openblocks.client;

import net.minecraft.client.entity.AbstractClientPlayer;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import openblocks.OpenBlocks;
import openblocks.common.entity.EntityHangGlider;
import openmods.renderer.PlayerBodyRenderEvent;

public class GliderPlayerRenderHandler {

    @SubscribeEvent
    public void onPlayerBodyRender(PlayerBodyRenderEvent evt) {
        final AbstractClientPlayer player = evt.player;
        final EntityHangGlider glider = OpenBlocks.clientProxy().getHangGliderManager().getGlider(player);
        if (glider != null && glider.isDeployed()) {
            player.limbSwing = 0f;
            player.prevLimbSwingAmount = 0f;
            player.limbSwingAmount = 0f;
            GL11.glRotatef(75, -1, 0, 0);
        }
    }
}
