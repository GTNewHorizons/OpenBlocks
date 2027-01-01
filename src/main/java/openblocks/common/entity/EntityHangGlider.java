package openblocks.common.entity;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.gen.NoiseGeneratorPerlin;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.elytra.IElytraPlayer;
import io.netty.buffer.ByteBuf;
import openblocks.Config;
import openblocks.common.IVarioController;
import openblocks.common.ModPresence;
import openblocks.common.Vario;
import openblocks.common.item.ItemHangGlider;
import openmods.Log;
import openmods.OpenMods;
import xonin.backhand.api.core.BackhandUtils;

public class EntityHangGlider extends Entity implements IEntityAdditionalSpawnData {

    public static final int THERMAL_HEIGTH_MIN = 70;
    public static final int THERMAL_HEIGTH_OPT = 110;
    public static final int THERMAL_HEIGTH_MAX = 136;
    public static final int THERMAL_STRONG_BONUS_HEIGTH = 100;

    public static final double VSPEED_NORMAL = -0.052;
    public static final double VSPEED_FAST = -0.176;
    public static final double VSPEED_MIN = -0.32;
    public static final double VSPEED_MAX = 0.4;

    private static final int TICKS_PER_VARIO_UPDATE = 4;

    public static final int FREQ_MIN = 300;
    public static final int FREQ_AVG = 600;
    public static final int FREQ_MAX = 2000;

    public static final int BEEP_RATE_AVG = 4;
    public static final int BEEP_RATE_MAX = 24;

    private static final int PROPERTY_DEPLOYED = 17;

    private static final boolean isBackhandLoaded = Loader.isModLoaded("backhand");

    private static final Map<EntityPlayer, EntityHangGlider> clientGliders = new HashMap<>();
    private static final Map<EntityPlayer, EntityHangGlider> serverGliders = new HashMap<>();

    private static final HashSet<Integer> noThermalRiseDimensions = new HashSet<>();

    private IVarioController varioControl = IVarioController.NULL;

    private static Map<EntityPlayer, EntityHangGlider> gliders(World world) {
        return world.isRemote ? clientGliders : serverGliders;
    }

    public static boolean isEntityHoldingGlider(Entity player) {
        EntityHangGlider glider = gliders(player.worldObj).get(player);
        return glider != null;
    }

    public static boolean isGliderDeployed(Entity player) {
        EntityHangGlider glider = gliders(player.worldObj).get(player);
        return glider != null && glider.isDeployed();
    }

    public static EntityHangGlider getEntityHangGlider(Entity player) {
        return gliders(player.worldObj).get(player);
    }

    private static boolean isGliderValid(EntityPlayer player, EntityHangGlider glider) {
        if (player == null || player.isDead || glider == null || glider.isDead) return false;

        ItemStack held = player.getHeldItem();
        if (isBackhandLoaded) {
            ItemStack offhand = BackhandUtils.getOffhandItem(player);
            if (offhand != null && offhand.getItem() instanceof ItemHangGlider) {
                held = offhand;
            }
        }

        if (held == null || !(held.getItem() instanceof ItemHangGlider)) return false;
        if (player.isRiding()) return false;
        return player.worldObj.provider.dimensionId == glider.worldObj.provider.dimensionId;
    }

    @SideOnly(Side.CLIENT)
    public static void updateGliders(World worldObj) {
        List<Map.Entry<EntityPlayer, EntityHangGlider>> gliders = new ArrayList<>(clientGliders.entrySet());

        for (Map.Entry<EntityPlayer, EntityHangGlider> e : gliders) {
            EntityPlayer player = e.getKey();
            EntityHangGlider glider = e.getValue();
            if (clientGliders.get(player) != glider) continue;

            if (isGliderValid(player, glider)) {
                glider.fixPositions(player, true);
            } else {
                if (clientGliders.get(player) == glider) {
                    clientGliders.remove(player);
                }

                glider.setDeadUnsafe();
            }
        }
    }

    private EntityPlayer player;
    private final NoiseGeneratorPerlin noiseGen;
    private int ticksSinceLastVarioUpdate = 0;
    private double verticalMotionSinceLastVarioUpdate = 0;
    private double lastMotionY = 0;
    private boolean deployedLastTick;

    public EntityHangGlider(World world) {
        super(world);
        this.ignoreFrustumCheck = true;
        this.noiseGen = new NoiseGeneratorPerlin(new Random(world.getCurrentDate().get(Calendar.DAY_OF_YEAR)), 2);

        if (noThermalRiseDimensions.isEmpty()) {
            for (int dimensionID : Config.hanggliderNoThermalLiftDimensions) {
                noThermalRiseDimensions.add(dimensionID);
            }
        }
    }

    public EntityHangGlider(World world, EntityPlayer player) {
        this(world);
        this.player = player;
    }

    @Override
    public void readSpawnData(ByteBuf data) {
        int playerId = data.readInt();

        Entity e = worldObj.getEntityByID(playerId);

        if (e instanceof EntityPlayer) {
            player = (EntityPlayer) e;
            gliders(worldObj).put(player, this);

            if (OpenMods.proxy.isClientPlayer(player)) varioControl = Vario.instance.acquire();

        } else {
            setDead();
        }
    }

    @Override
    public void writeSpawnData(ByteBuf data) {
        if (player == null) {
            Log.warn("Got glider without player id (%s)", this);
            data.writeInt(-42);
        } else {
            data.writeInt(player.getEntityId());
            gliders(worldObj).put(player, this);
        }
    }

    @Override
    protected void entityInit() {
        this.dataWatcher.addObject(PROPERTY_DEPLOYED, (byte) 1);
    }

    public boolean isDeployed() {
        return this.dataWatcher.getWatchableObjectByte(PROPERTY_DEPLOYED) == 1;
    }

    private static boolean isElytraFlying(EntityPlayer player) {
        return ModPresence.ET_FUTURUM && player instanceof IElytraPlayer
                && ((IElytraPlayer) player).etfu$isElytraFlying();
    }

    private static boolean stopElytraFlying(EntityPlayer player) {
        if (ModPresence.ET_FUTURUM && player instanceof IElytraPlayer) {
            ((IElytraPlayer) player).etfu$setElytraFlying(false);
            return true;
        }
        return false;
    }

    @Override
    public void onUpdate() {
        if (!isGliderValid(player, this)) {
            setDead();
        }

        if (isDead) {
            gliders(worldObj).remove(player, this);
            return;
        }

        if (worldObj.isRemote && clientGliders.get(player) != this) return;

        varioControl.keepAlive();

        // Prevent EFR Elytra from being deployed at the same time as the glider
        boolean elytraFlying = isElytraFlying(player);
        if (elytraFlying && deployedLastTick) {
            if (stopElytraFlying(player)) elytraFlying = false;
        }

        boolean isDeployed = !player.onGround && !player.isInWater()
                && !player.isPlayerSleeping()
                && !player.isRiding()
                && !elytraFlying;

        deployedLastTick = isDeployed;

        if (!worldObj.isRemote) {
            this.dataWatcher.updateObject(PROPERTY_DEPLOYED, (byte) (isDeployed ? 1 : 0));
            fixPositions(player, false);
        }

        if (isDeployed) {
            if (player.motionY < lastMotionY) {

                final double noise = getNoise();
                final double vspeed = (noise >= 0 ? VSPEED_MAX : -VSPEED_MIN);

                final double horizontalSpeed;
                final double verticalSpeed;
                if (player.isSneaking()) {
                    horizontalSpeed = 0.1;
                    verticalSpeed = Math.max((VSPEED_FAST + noise * vspeed), VSPEED_MIN);
                } else {
                    horizontalSpeed = 0.03;
                    verticalSpeed = Math.max((VSPEED_NORMAL + noise * vspeed), VSPEED_MIN);
                }

                player.motionY = verticalSpeed;
                motionY = verticalSpeed;
                lastMotionY = verticalSpeed;

                if (varioControl.isValid()) {
                    ticksSinceLastVarioUpdate++;
                    verticalMotionSinceLastVarioUpdate += verticalSpeed; // * 1 tick, for unit freaks
                    if (ticksSinceLastVarioUpdate > TICKS_PER_VARIO_UPDATE) {
                        updateVario(verticalMotionSinceLastVarioUpdate / TICKS_PER_VARIO_UPDATE);
                        ticksSinceLastVarioUpdate = 0;
                        verticalMotionSinceLastVarioUpdate = 0;
                    }
                }

                double x = Math.cos(Math.toRadians(player.rotationYawHead + 90)) * horizontalSpeed;
                double z = Math.sin(Math.toRadians(player.rotationYawHead + 90)) * horizontalSpeed;
                player.motionX += x;
                player.motionZ += z;
                player.fallDistance = 0f; // Don't like getting hurt :( -- Mikee, probably
            }
        } else {
            if (varioControl.isValid()) {
                varioControl.setFrequencies(0, 0);
                ticksSinceLastVarioUpdate = 0;
                verticalMotionSinceLastVarioUpdate = 0;
            }
        }

    }

    private void updateVario(double vspeed) {
        if (vspeed <= 0) {
            vspeed = Math.max(VSPEED_MIN, vspeed);
            double freq = (vspeed - VSPEED_MIN) / Math.abs(VSPEED_MIN) * (FREQ_AVG - FREQ_MIN) + FREQ_MIN;
            varioControl.setFrequencies(freq, 0);
        } else {
            vspeed = Math.min(VSPEED_MAX, vspeed);
            double freq = vspeed / Math.abs(VSPEED_MAX) * (FREQ_MAX - FREQ_AVG) + FREQ_AVG;
            double beepfreq = vspeed / Math.abs(VSPEED_MAX) * (BEEP_RATE_MAX - BEEP_RATE_AVG) + BEEP_RATE_AVG;
            varioControl.setFrequencies(freq, beepfreq);
        }
    }

    public EntityPlayer getPlayer() {
        return player;
    }

    /**
     * Light the glider like its player. The glider sits at the player's head, so its own light sample point ends up
     * inside the block above when flying under a ceiling, which renders it black.
     */
    @Override
    @SideOnly(Side.CLIENT)
    public int getBrightnessForRender(float partialTicks) {
        if (player != null) return player.getBrightnessForRender(partialTicks);
        return super.getBrightnessForRender(partialTicks);
    }

    public double getNoise() {
        double noise = noiseGen.func_151601_a((float) player.posX / 20f, (float) player.posZ / 20f) / 4d;
        final boolean weak = noise <= 0.7;

        if (Config.hanggliderEnableRain && weak && worldObj.isRaining() && player.isWet()) {
            final BiomeGenBase biome = worldObj.getBiomeGenForCoords((int) player.posX, (int) player.posZ);

            // Apparently rainfall == 0 doesn't actually mean no rain
            // (see, for instance, Twilight Forest's Oak Savanna biome).
            // So this is a roundabout way of getting the value of the
            // protected BiomeGenBase var 'enableRain' without messing with reflection.
            final boolean canRain = !biome.getEnableSnow() && biome.canSpawnLightningBolt();
            return canRain ? -0.5 : 0;
        }

        if (!Config.hanggliderEnableThermal || noThermalRiseDimensions.contains(player.dimension)) {
            return 0;
        }

        final int bonus = weak ? 0 : THERMAL_STRONG_BONUS_HEIGTH;

        noise *= Math.min(
                (Math.max((player.posY - THERMAL_HEIGTH_MIN), 0d) / (THERMAL_HEIGTH_OPT - THERMAL_HEIGTH_MIN)),
                1d);
        noise *= Math.min(
                (Math.max((THERMAL_HEIGTH_MAX + bonus - player.posY), 0d)
                        / (THERMAL_HEIGTH_MAX - THERMAL_HEIGTH_OPT + bonus / 4)),
                1d);

        int worldTime = (int) (worldObj.getWorldTime() % 24000);
        noise *= Math.min((worldTime / 1000d), 1);
        noise *= Math.min((Math.max((12000 - worldTime), 0) / 1000d), 1);

        return noise;
    }

    @Override
    public void setDead() {
        gliders(worldObj).remove(player, this);
        setDeadUnsafe();
    }

    private void setDeadUnsafe() {
        super.setDead();

        if (varioControl.isValid()) {
            varioControl.kill();
            varioControl.release();
            ticksSinceLastVarioUpdate = 0;
            verticalMotionSinceLastVarioUpdate = 0;
        }
    }

    private void fixPositions(EntityPlayer thePlayer, boolean localPlayer) {
        this.lastTickPosX = prevPosX = player.prevPosX;
        this.lastTickPosY = prevPosY = player.prevPosY;
        this.lastTickPosZ = prevPosZ = player.prevPosZ;

        this.posX = player.posX;
        this.posY = player.posY;
        this.posZ = player.posZ;

        setPosition(posX, posY, posZ);
        this.prevRotationYaw = player.prevRenderYawOffset;
        this.rotationYaw = player.renderYawOffset;

        this.prevRotationPitch = player.prevRotationPitch;
        this.rotationPitch = player.rotationPitch;

        if (!localPlayer) {
            this.posY += 1.2;
            this.prevPosY += 1.2;
            this.lastTickPosY += 1.2;
        }

        this.motionX = this.posX - this.prevPosX;
        this.motionY = this.posY - this.prevPosY;
        this.motionZ = this.posZ - this.prevPosZ;
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound nbttagcompound) {}

    @Override
    protected void writeEntityToNBT(NBTTagCompound nbttagcompound) {}

    @Override
    public boolean writeToNBTOptional(NBTTagCompound p_70039_1_) {
        return false;
    }

}
