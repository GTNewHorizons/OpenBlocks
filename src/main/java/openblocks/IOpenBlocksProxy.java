package openblocks;

import net.minecraft.util.IIcon;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;

import openblocks.client.HangGliderManager;
import openblocks.client.renderer.HeightMapRenderer;
import openmods.api.IProxy;

public interface IOpenBlocksProxy extends IProxy {

    int getParticleSettings();

    void spawnLiquidSpray(World worldObj, Fluid fluid, double x, double y, double z, float scale, float gravity,
            Vec3 velocity);

    void spawnParticleSpray(World worldObj, IIcon icon, double x, double y, double z, float scale, float gravity,
            Vec3 velocity);

    /** Client only, null on a dedicated server. */
    HangGliderManager getHangGliderManager();

    /** Client only, null on a dedicated server. */
    HeightMapRenderer getHeightMapRenderer();
}
