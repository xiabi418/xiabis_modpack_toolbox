package xiabis.modpack.toolbox.fuel;

public enum FuelFeed {
    RAW, CHEMICAL;
    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
    public String translationKey() { return "gui.xiabis_modpack_toolbox.nuclear_fuel.feed." + id(); }
    public static FuelFeed byId(String id) { return valueOf(id.toUpperCase(java.util.Locale.ROOT)); }
}
