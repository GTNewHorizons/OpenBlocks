package openblocks.common;

import cpw.mods.fml.common.Loader;

public final class ModPresence {

    private ModPresence() {}

    public static final boolean ADVENTURE_BACKPACK = Loader.isModLoaded("adventurebackpack");
    public static final boolean BAUBLES = Loader.isModLoaded("Baubles");
    public static final boolean COSMETIC_ARMOR = Loader.isModLoaded("cosmeticarmorreworked");
    public static final boolean ET_FUTURUM = Loader.isModLoaded("etfuturum");
    public static final boolean GALACTICRAFT = Loader.isModLoaded("GalacticraftCore");
    public static final boolean JOURNEYMAP_WAYPOINT_API = Loader.isModLoaded("journeymap")
            && isClassPresent("journeymap.api.waypoint.WaypointApi");
    public static final boolean MC_BACKPACK = Loader.isModLoaded("Backpack");
    public static final boolean TCONSTRUCT = Loader.isModLoaded("TConstruct");

    @SuppressWarnings("SameParameterValue")
    private static boolean isClassPresent(String className) {
        try {
            Class.forName(className, false, ModPresence.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }
}
