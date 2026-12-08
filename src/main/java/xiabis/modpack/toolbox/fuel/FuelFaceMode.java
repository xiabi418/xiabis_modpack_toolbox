package xiabis.modpack.toolbox.fuel;

public enum FuelFaceMode {
    DISABLED, INPUT_ITEMS, INPUT_FLUID, INPUT_CHEMICAL, INPUT_ENERGY, INPUT_ALL,
    OUTPUT_CHEMICAL, OUTPUT_FLUID, OUTPUT_ALL;
    public boolean items() { return this == INPUT_ITEMS || this == INPUT_ALL; }
    public boolean fluid() { return this == INPUT_FLUID || this == INPUT_ALL; }
    public boolean chemical() { return this == INPUT_CHEMICAL || this == INPUT_ALL; }
    public boolean energy() { return this == INPUT_ENERGY || this == INPUT_ALL; }
    public boolean chemicalOutput() { return this == OUTPUT_CHEMICAL || this == OUTPUT_ALL; }
    public boolean fluidOutput() { return this == OUTPUT_FLUID || this == OUTPUT_ALL; }
    public FuelFaceMode next(int direction) { return values()[Math.floorMod(ordinal() + direction, values().length)]; }
    public String translationKey() { return "gui.xiabis_modpack_toolbox.nuclear_fuel.face." + name().toLowerCase(java.util.Locale.ROOT); }
    public static FuelFaceMode byIndex(int index) { return values()[Math.floorMod(index, values().length)]; }
}
