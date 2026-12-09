package xiabis.modpack.toolbox.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.toml.TomlFormat;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraftforge.fml.loading.FMLPaths;
import xiabis.modpack.toolbox.XmtMod;

/**
 * Gameplay values that modpacks may want to rebalance, read from {@code config/xmt_config/*.toml}.
 *
 * <p>Every file is written with its documented defaults the first time it is missing, so a pack
 * author can edit a self-describing file instead of hunting for the numbers in code. Values are
 * read until the server starts; an entry outside its allowed range is reported and replaced by the
 * built-in default rather than silently producing an unusable item.
 */
public final class XmtConfig {
    /** Directory below the game's {@code config} folder. */
    public static final String DIRECTORY = "xmt_config";

    // ---------------------------------------------------------------- defaults
    private static final double DEF_WEAPON_DAMAGE_PER_MOD = 1.0D;
    private static final double DEF_WEAPON_ATTACK_SPEED = 418.0D;
    private static final int DEF_WEAPON_LOOTING = 15;
    private static final double DEF_WEAPON_REACH = 4.0D;

    private static final double DEF_TOOL_ATTACK_DAMAGE = 4.18D;
    private static final double DEF_TOOL_ATTACK_SPEED = 418.0D;
    private static final int DEF_TOOL_BREAK_TICKS = 6;
    private static final int DEF_TOOL_FORTUNE = 15;
    private static final double DEF_TOOL_SPELL_POWER = 20.0D;
    private static final double DEF_TOOL_COOLDOWN = 5.0D;
    private static final int DEF_TOOL_MAX_MANA = 5_000;
    private static final double DEF_TOOL_MANA_REGEN = 5.0D;
    private static final double DEF_TOOL_REACH = 5.0D;

    private static final boolean DEF_POISON_CONSUME = true;
    private static final boolean DEF_POISON_REQUIRE_DURATION = false;
    private static final int DEF_POISON_MIN_SECONDS = 30;

    private static final int DEF_GENERATOR_RATE = 4_096;
    private static final int DEF_GREENHOUSE_PERIOD = 20;
    private static final int DEF_GREENHOUSE_FE = 1_000;
    private static final int DEF_GREENHOUSE_WATER = 1_000;
    private static final int DEF_TOTEM_USES = 256;
    private static final int DEF_TANK_FULL = 8_000;
    private static final int DEF_CELL_FULL = 8_000;

    // ------------------------------------------------------------------ values
    private static double weaponDamagePerMod = DEF_WEAPON_DAMAGE_PER_MOD;
    private static double weaponAttackSpeed = DEF_WEAPON_ATTACK_SPEED;
    private static int weaponLootingLevel = DEF_WEAPON_LOOTING;
    private static double weaponEntityReach = DEF_WEAPON_REACH;

    private static double toolAttackDamage = DEF_TOOL_ATTACK_DAMAGE;
    private static double toolAttackSpeed = DEF_TOOL_ATTACK_SPEED;
    private static int toolBreakTicks = DEF_TOOL_BREAK_TICKS;
    private static int toolFortuneLevel = DEF_TOOL_FORTUNE;
    private static double toolSpellPower = DEF_TOOL_SPELL_POWER;
    private static double toolCooldownReduction = DEF_TOOL_COOLDOWN;
    private static int toolMaxMana = DEF_TOOL_MAX_MANA;
    private static double toolManaRegen = DEF_TOOL_MANA_REGEN;
    private static double toolBlockReach = DEF_TOOL_REACH;

    private static boolean poisonConsumeEffects = DEF_POISON_CONSUME;
    private static boolean poisonRequireDuration = DEF_POISON_REQUIRE_DURATION;
    private static int poisonMinDurationSeconds = DEF_POISON_MIN_SECONDS;

    private static int generatorRate = DEF_GENERATOR_RATE;
    private static int greenhousePeriodTicks = DEF_GREENHOUSE_PERIOD;
    private static int greenhouseFePerCycle = DEF_GREENHOUSE_FE;
    private static int greenhouseWaterPerCycle = DEF_GREENHOUSE_WATER;
    private static int totemMaxUses = DEF_TOTEM_USES;
    private static int fluidTankFullAmount = DEF_TANK_FULL;
    private static int infinityCellFullAmount = DEF_CELL_FULL;

    private XmtConfig() {
    }

    // ------------------------------------------------------------- accessors
    public static double weaponDamagePerMod() { return weaponDamagePerMod; }
    public static double weaponAttackSpeed() { return weaponAttackSpeed; }
    public static int weaponLootingLevel() { return weaponLootingLevel; }
    public static double weaponEntityReach() { return weaponEntityReach; }

    public static double toolAttackDamage() { return toolAttackDamage; }
    public static double toolAttackSpeed() { return toolAttackSpeed; }
    public static int toolBreakTicks() { return toolBreakTicks; }
    public static int toolFortuneLevel() { return toolFortuneLevel; }
    public static double toolSpellPower() { return toolSpellPower; }
    public static double toolCooldownReduction() { return toolCooldownReduction; }
    public static int toolMaxMana() { return toolMaxMana; }
    public static double toolManaRegen() { return toolManaRegen; }
    public static double toolBlockReach() { return toolBlockReach; }

    public static boolean poisonConsumeEffects() { return poisonConsumeEffects; }
    public static boolean poisonRequireDuration() { return poisonRequireDuration; }
    public static int poisonMinDurationSeconds() { return poisonMinDurationSeconds; }

    public static int generatorRate() { return generatorRate; }
    public static int greenhousePeriodTicks() { return greenhousePeriodTicks; }
    public static int greenhouseFePerCycle() { return greenhouseFePerCycle; }
    public static int greenhouseWaterPerCycle() { return greenhouseWaterPerCycle; }
    public static int totemMaxUses() { return totemMaxUses; }
    public static int fluidTankFullAmount() { return fluidTankFullAmount; }
    public static int infinityCellFullAmount() { return infinityCellFullAmount; }

    // -------------------------------------------------------------- loading
    /** Reads every file, creating missing ones with their defaults. Safe to call more than once. */
    public static synchronized void load() {
        Path directory;
        try {
            directory = FMLPaths.CONFIGDIR.get().resolve(DIRECTORY);
            Files.createDirectories(directory);
        } catch (IOException | RuntimeException exception) {
            XmtMod.LOGGER.error("Could not create the {} directory, mod values stay at their defaults: {}",
                    DIRECTORY, exception.toString());
            return;
        }

        CommentedConfig weapon = read(directory, "omni_weapon.toml", WEAPON_DEFAULTS);
        weaponDamagePerMod = positiveDouble(weapon, "omni_weapon.toml", "attack_damage_per_mod", DEF_WEAPON_DAMAGE_PER_MOD);
        weaponAttackSpeed = positiveDouble(weapon, "omni_weapon.toml", "attack_speed", DEF_WEAPON_ATTACK_SPEED);
        weaponLootingLevel = positiveInt(weapon, "omni_weapon.toml", "looting_level", DEF_WEAPON_LOOTING);
        weaponEntityReach = positiveDouble(weapon, "omni_weapon.toml", "entity_reach_bonus", DEF_WEAPON_REACH);

        CommentedConfig tool = read(directory, "omni_tool.toml", TOOL_DEFAULTS);
        toolAttackDamage = positiveDouble(tool, "omni_tool.toml", "attack_damage", DEF_TOOL_ATTACK_DAMAGE);
        toolAttackSpeed = positiveDouble(tool, "omni_tool.toml", "attack_speed", DEF_TOOL_ATTACK_SPEED);
        toolBreakTicks = positiveInt(tool, "omni_tool.toml", "break_time_ticks", DEF_TOOL_BREAK_TICKS);
        toolFortuneLevel = positiveInt(tool, "omni_tool.toml", "fortune_level", DEF_TOOL_FORTUNE);
        toolSpellPower = positiveDouble(tool, "omni_tool.toml", "spell_power_bonus", DEF_TOOL_SPELL_POWER);
        toolCooldownReduction = positiveDouble(tool, "omni_tool.toml", "spell_cooldown_reduction", DEF_TOOL_COOLDOWN);
        toolMaxMana = positiveInt(tool, "omni_tool.toml", "max_mana_bonus", DEF_TOOL_MAX_MANA);
        toolManaRegen = positiveDouble(tool, "omni_tool.toml", "mana_regen_bonus", DEF_TOOL_MANA_REGEN);
        toolBlockReach = positiveDouble(tool, "omni_tool.toml", "block_reach_bonus", DEF_TOOL_REACH);

        CommentedConfig poison = read(directory, "magic_poison_bottle.toml", POISON_DEFAULTS);
        poisonConsumeEffects = bool(poison, "magic_poison_bottle.toml", "consume_effects", DEF_POISON_CONSUME);
        poisonRequireDuration = bool(poison, "magic_poison_bottle.toml", "require_duration", DEF_POISON_REQUIRE_DURATION);
        poisonMinDurationSeconds = positiveInt(poison, "magic_poison_bottle.toml", "min_duration_seconds",
                DEF_POISON_MIN_SECONDS);

        CommentedConfig generator = read(directory, "omni_generator.toml", GENERATOR_DEFAULTS);
        generatorRate = positiveInt(generator, "omni_generator.toml", "generation_rate", DEF_GENERATOR_RATE);

        CommentedConfig greenhouse = read(directory, "omni_greenhouse.toml", GREENHOUSE_DEFAULTS);
        greenhousePeriodTicks = positiveInt(greenhouse, "omni_greenhouse.toml", "period_ticks", DEF_GREENHOUSE_PERIOD);
        greenhouseFePerCycle = positiveInt(greenhouse, "omni_greenhouse.toml", "fe_per_cycle", DEF_GREENHOUSE_FE);
        greenhouseWaterPerCycle = positiveInt(greenhouse, "omni_greenhouse.toml", "water_per_cycle", DEF_GREENHOUSE_WATER);

        CommentedConfig totem = read(directory, "advanced_totem.toml", TOTEM_DEFAULTS);
        totemMaxUses = atLeastTwo(totem, "advanced_totem.toml", "max_uses", DEF_TOTEM_USES);

        CommentedConfig tank = read(directory, "omni_fluid_tank.toml", TANK_DEFAULTS);
        fluidTankFullAmount = positiveInt(tank, "omni_fluid_tank.toml", "full_amount", DEF_TANK_FULL);

        CommentedConfig cell = read(directory, "infinity_fluid_cell.toml", CELL_DEFAULTS);
        infinityCellFullAmount = positiveInt(cell, "infinity_fluid_cell.toml", "full_amount", DEF_CELL_FULL);

        XmtMod.LOGGER.info("Loaded mod values from {}", directory);
    }

    private static CommentedConfig read(Path directory, String name, String defaults) {
        Path file = directory.resolve(name);
        try {
            if (Files.notExists(file)) {
                Files.writeString(file, defaults, StandardCharsets.UTF_8);
            }
            return TomlFormat.instance().createParser().parse(Files.readString(file, StandardCharsets.UTF_8));
        } catch (IOException | RuntimeException exception) {
            XmtMod.LOGGER.error("Could not read {}, using built-in defaults: {}", file, exception.toString());
            return TomlFormat.instance().createParser().parse(defaults);
        }
    }

    private static void missing(String file, String key, Object fallback) {
        XmtMod.LOGGER.warn("{} has no '{}', using the default {}", file, key, fallback);
    }

    private static void invalid(String file, String key, Object actual, Object fallback) {
        XmtMod.LOGGER.warn("{}: '{}' = {} is outside the allowed range, using the default {}",
                file, key, actual, fallback);
    }

    private static double positiveDouble(CommentedConfig config, String file, String key, double fallback) {
        Object raw = config.get(key);
        if (raw == null) {
            missing(file, key, fallback);
            return fallback;
        }
        // TOML integers arrive as Long, so any Number has to be accepted.
        if (!(raw instanceof Number number)) {
            invalid(file, key, raw, fallback);
            return fallback;
        }
        double value = number.doubleValue();
        if (!(value > 0.0D) || Double.isNaN(value) || Double.isInfinite(value)) {
            invalid(file, key, raw, fallback);
            return fallback;
        }
        return value;
    }

    private static int positiveInt(CommentedConfig config, String file, String key, int fallback) {
        return integer(config, file, key, fallback, 1);
    }

    private static int atLeastTwo(CommentedConfig config, String file, String key, int fallback) {
        return integer(config, file, key, fallback, 2);
    }

    private static int integer(CommentedConfig config, String file, String key, int fallback, int minimum) {
        Object raw = config.get(key);
        if (raw == null) {
            missing(file, key, fallback);
            return fallback;
        }
        if (!(raw instanceof Number number)) {
            invalid(file, key, raw, fallback);
            return fallback;
        }
        double value = number.doubleValue();
        if (value != Math.rint(value) || value < minimum || value > Integer.MAX_VALUE) {
            invalid(file, key, raw, fallback);
            return fallback;
        }
        return (int) value;
    }

    private static boolean bool(CommentedConfig config, String file, String key, boolean fallback) {
        Object raw = config.get(key);
        if (raw == null) {
            missing(file, key, fallback);
            return fallback;
        }
        if (raw instanceof Boolean value) {
            return value;
        }
        invalid(file, key, raw, fallback);
        return fallback;
    }

    // ----------------------------------------------------- file contents
    private static final String HEADER = """
            # xiabi's modpack toolbox - mod values
            # 修改后需要重启服务端（或重新进入单人世界）才会生效。
            # 数值必须落在注释说明的范围内；无效条目会在日志中提示并回退到默认值。
            # Values are applied when the server starts; invalid entries fall back to the default.

            """;

    private static final String WEAPON_DEFAULTS = HEADER + """
            # 每安装一个模组提供的攻击力（默认 1.0，必须 > 0）
            # Attack damage per installed mod (default 1.0, must be > 0)
            attack_damage_per_mod = 1.0

            # 攻击速度（默认 418.0，必须 > 0）
            # Attack speed (default 418.0, must be > 0)
            attack_speed = 418.0

            # 抢夺等级（默认 15，必须 > 0 的整数）
            # Looting level (default 15, integer > 0)
            looting_level = 15

            # 额外实体触及距离（默认 4.0，必须 > 0）
            # Extra entity interaction range (default 4.0, must be > 0)
            entity_reach_bonus = 4.0
            """;

    private static final String TOOL_DEFAULTS = HEADER + """
            # 默认攻击力（默认 4.18，必须 > 0）
            attack_damage = 4.18

            # 默认攻击速度（默认 418.0，必须 > 0）
            attack_speed = 418.0

            # 破坏一个方块所需时间，单位 game tick（默认 6，必须 > 0 的整数）
            # Time to break one block in game ticks (default 6, integer > 0)
            break_time_ticks = 6

            # 时运模式等级（默认 15，必须 > 0 的整数）
            fortune_level = 15

            # 铁魔法法术强度加成（默认 20.0，必须 > 0）
            # Iron's Spellbooks spell power bonus (default 20.0, must be > 0)
            spell_power_bonus = 20.0

            # 铁魔法法术冷却缩减加成（默认 5.0，必须 > 0；5.0 表示 +500%）
            # Iron's Spellbooks cooldown reduction (default 5.0, must be > 0; 5.0 means +500%)
            spell_cooldown_reduction = 5.0

            # 铁魔法法力值上限加成（默认 5000，必须 > 0 的整数）
            max_mana_bonus = 5000

            # 铁魔法法力值恢复速度加成（默认 5.0，必须 > 0；5.0 表示 +500%）
            mana_regen_bonus = 5.0

            # 扩展方块触及距离（默认 5.0，必须 > 0）
            block_reach_bonus = 5.0
            """;

    private static final String POISON_DEFAULTS = HEADER + """
            # 标记成功后是否消耗玩家身上对应的效果（默认 true）
            # Consume the matching effect after it has been marked (default true)
            consume_effects = true

            # 是否只标记剩余时长足够的效果（默认 false）
            # Only mark effects whose remaining duration is long enough (default false)
            require_duration = false

            # 上面一项开启时生效的最小时长，单位秒（默认 30，必须 > 0 的整数）
            # Minimum remaining duration in seconds, only used when require_duration = true (default 30)
            min_duration_seconds = 30
            """;

    private static final String GENERATOR_DEFAULTS = HEADER + """
            # 每 tick 发电量（默认 4096，必须 > 0 的整数）
            # FE generated per tick (default 4096, integer > 0)
            generation_rate = 4096
            """;

    private static final String GREENHOUSE_DEFAULTS = HEADER + """
            # 生产一次所需的 tick（默认 20，必须 > 0 的整数）
            period_ticks = 20

            # 生产一次消耗的 FE（默认 1000，必须 > 0 的整数）
            fe_per_cycle = 1000

            # 生产一次消耗的水，单位 mB（默认 1000，必须 > 0 的整数）
            water_per_cycle = 1000
            """;

    private static final String TOTEM_DEFAULTS = HEADER + """
            # 强化不死图腾的最大使用次数（默认 256，必须 > 1 的整数）
            # Maximum number of uses (default 256, integer > 1)
            max_uses = 256
            """;

    private static final String TANK_DEFAULTS = HEADER + """
            # 判定为"装满"（无限）所需的流体量，单位 mB（默认 8000，必须 > 0 的整数）
            # Fluid amount in mB needed to count as full/infinite (default 8000, integer > 0)
            full_amount = 8000
            """;

    private static final String CELL_DEFAULTS = HEADER + """
            # 无限多流体元件判定为"装满"（无限）所需的流体量，单位 mB（默认 8000，必须 > 0 的整数）
            # Fluid amount in mB needed for the infinity fluid cell to count as full (default 8000)
            full_amount = 8000
            """;
}
