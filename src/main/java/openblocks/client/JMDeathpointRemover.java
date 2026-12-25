package openblocks.client;

import java.util.Collection;
import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentText;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import journeymap.api.waypoint.IWaypoint;
import journeymap.api.waypoint.WaypointApi;
import openblocks.Config;

@SideOnly(Side.CLIENT)
public class JMDeathpointRemover {

    // OpenBlocks timestamps the grave on the server whereas Journeymap creates the waypoint on the client
    // when the client player isDead, which is set 20 ticks later + network latency,
    // see EntityLivingBase#onDeathUpdate. So both the timestamp and location may differ.
    private static final long MAX_DEATH_TIME_DIFFERENCE_MS = 5000;

    public void removeMatchingDeathpoint(UUID ownerID, int dimension, long deathTime, int x, int z) {
        EntityPlayer player = Minecraft.getMinecraft().thePlayer;
        if (player == null || !Config.clearJMDeathpoint) {
            return;
        }
        if (!player.getGameProfile().getId().equals(ownerID)) {
            return;
        }
        final Collection<? extends IWaypoint> waypoints = WaypointApi.getAll();
        if (waypoints == null) {
            return;
        }

        IWaypoint closest = null;
        long closestTimeDifference = MAX_DEATH_TIME_DIFFERENCE_MS;
        for (final IWaypoint waypoint : waypoints) {
            if (!waypoint.isDeathPoint() || waypoint.getCreationTime() <= 0 || !waypoint.isInDimension(dimension)) {
                continue;
            }
            int dx = waypoint.getX() - x;
            int dz = waypoint.getZ() - z;
            final int graveSearchRange = Config.graveSpawnRange + 2;
            if (dx * dx + dz * dz > graveSearchRange * graveSearchRange) {
                continue;
            }
            final int JOURNEYMAP_DEATHPOINT_CREATION_DELAY = 20 * 50;
            long timeDifference = Math
                    .abs((waypoint.getCreationTime() - JOURNEYMAP_DEATHPOINT_CREATION_DELAY) - deathTime);
            if (timeDifference <= closestTimeDifference) {
                closest = waypoint;
                closestTimeDifference = timeDifference;
            }
        }

        if (closest != null && WaypointApi.remove(closest)) {
            player.addChatMessage(new ChatComponentText("Cleared deathpoint " + closest.getName()));
        }
    }

}
