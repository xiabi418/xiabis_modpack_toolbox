package xiabis.modpack.toolbox.fuel;

public enum FuelMode {
    FISSILE("fissile", "mekanism:fissile_fuel", false),
    NAQUADAH_URANIUM("naquadah_uranium", "mekanism_extras:naquadah_uranium_fuel", false),
    RICH_NAQUADAH("rich_naquadah", "mekanism_extras:rich_naquadah_fuel", true),
    RICH_URANIUM("rich_uranium", "mekanism_extras:rich_uranium_fuel", true);

    private final String id;
    private final String chemical;
    private final boolean liquid;
    FuelMode(String id, String chemical, boolean liquid) { this.id = id; this.chemical = chemical; this.liquid = liquid; }
    public String id() { return id; }
    public String chemical() { return chemical; }
    public boolean supportsLiquid() { return liquid; }
    public boolean requiresExtras() { return this != FISSILE; }
    public String translationKey() { return "gui.xiabis_modpack_toolbox.nuclear_fuel.mode." + id; }
    public static FuelMode byId(String id) {
        for (FuelMode mode : values()) if (mode.id.equals(id)) return mode;
        throw new IllegalArgumentException("Unknown nuclear fuel mode: " + id);
    }
}
