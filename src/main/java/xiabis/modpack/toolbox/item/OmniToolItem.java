package xiabis.modpack.toolbox.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.common.ForgeMod;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import xiabis.modpack.toolbox.XmtMod;
import xiabis.modpack.toolbox.compat.ApotheosisCompat;
import xiabis.modpack.toolbox.compat.IronsCompat;
import xiabis.modpack.toolbox.compat.StaffCompat;
import xiabis.modpack.toolbox.compat.WrenchCompat;
import xiabis.modpack.toolbox.config.XmtConfig;
import xiabis.modpack.toolbox.util.ItemData;
import xiabis.modpack.toolbox.util.ItemDelegates;
import xiabis.modpack.toolbox.util.KeyHints;
import xiabis.modpack.toolbox.util.ToolComponents;

public class OmniToolItem extends Item {
    public static final int DURABILITY = 79_900;

    private static final UUID DAMAGE_ID = id("omni_tool_attack_damage");
    private static final UUID SPEED_ID = id("omni_tool_attack_speed");
    private static final UUID BLOCK_RANGE_ID = id("omni_tool_block_range");
    private static final UUID SPELL_POWER_ID = id("omni_tool_spell_power");
    private static final UUID MAX_MANA_ID = id("omni_tool_max_mana");
    private static final UUID COOLDOWN_ID = id("omni_tool_cooldown_reduction");
    private static final UUID MANA_REGEN_ID = id("omni_tool_mana_regen");

    private static UUID id(String path) {
        return UUID.nameUUIDFromBytes(path.getBytes(StandardCharsets.UTF_8));
    }

    public OmniToolItem(Properties properties) {
        super(properties);
    }

    public static ToolMode mode(ItemStack stack) {
        return ToolMode.byOrdinal(ItemData.toolMode(stack));
    }

    public static boolean silkMode(ItemStack stack) {
        return ItemData.silkMode(stack);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        if (slot == EquipmentSlot.MAINHAND) {
            builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(DAMAGE_ID,
                    "omni_tool_attack_damage", XmtConfig.toolAttackDamage() - 1.0D,
                    AttributeModifier.Operation.ADDITION));
            builder.put(Attributes.ATTACK_SPEED, new AttributeModifier(SPEED_ID,
                    "omni_tool_attack_speed", XmtConfig.toolAttackSpeed() - 4.0D,
                    AttributeModifier.Operation.ADDITION));
            builder.put(ForgeMod.BLOCK_REACH.get(), new AttributeModifier(BLOCK_RANGE_ID,
                    "omni_tool_block_range", XmtConfig.toolBlockReach(),
                    AttributeModifier.Operation.ADDITION));
        }
        if (slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND) {
            addIronsAttributes(builder);
        }
        return builder.build();
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.xiabis_modpack_toolbox.open_config", KeyHints.toolMenu()));
    }

    /**
     * Adds the Iron's Spellbooks bonuses as regular item attribute modifiers, so the vanilla
     * "When in main hand / either hand" tooltip renders them without any custom text.
     */
    private static void addIronsAttributes(ImmutableMultimap.Builder<Attribute, AttributeModifier> builder) {
        if (!IronsCompat.available()) {
            return;
        }
        Attribute spellPower = IronsCompat.spellPower();
        if (spellPower != null) {
            builder.put(spellPower, new AttributeModifier(SPELL_POWER_ID, "omni_tool_spell_power",
                    XmtConfig.toolSpellPower(), AttributeModifier.Operation.ADDITION));
        }
        Attribute maxMana = IronsCompat.maxMana();
        if (maxMana != null) {
            // Max mana is a flat attribute (base 100), so a plain +5000 is what we want.
            builder.put(maxMana, new AttributeModifier(MAX_MANA_ID, "omni_tool_max_mana",
                    XmtConfig.toolMaxMana(), AttributeModifier.Operation.ADDITION));
        }
        Attribute cooldownReduction = IronsCompat.cooldownReduction();
        if (cooldownReduction != null) {
            builder.put(cooldownReduction, new AttributeModifier(COOLDOWN_ID, "omni_tool_cooldown_reduction",
                    XmtConfig.toolCooldownReduction(), AttributeModifier.Operation.MULTIPLY_BASE));
        }
        Attribute manaRegen = IronsCompat.manaRegen();
        if (manaRegen != null) {
            builder.put(manaRegen, new AttributeModifier(MANA_REGEN_ID, "omni_tool_mana_regen",
                    XmtConfig.toolManaRegen(), AttributeModifier.Operation.MULTIPLY_BASE));
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide) {
            applyState(stack, level.registryAccess());
        }
    }

    /** Rebuilds the model state and enchantments when the stored mode changed. */
    public static void applyState(ItemStack stack, net.minecraft.core.RegistryAccess access) {
        ToolMode mode = mode(stack);
        boolean silk = silkMode(stack);
        int wanted = mode.customModelData(silk);
        CompoundTag tag = stack.getOrCreateTag();
        boolean upToDate = tag.getInt("CustomModelData") == wanted && ItemData.stateApplied(stack);
        if (upToDate) {
            return;
        }
        tag.putInt("CustomModelData", wanted);
        tag.putBoolean("Unbreakable", true);
        applyEnchantments(stack, silk);
        ApotheosisCompat.applyDefaults(stack);
        ItemData.setStateApplied(stack, true);
    }

    @SuppressWarnings("deprecation")
    private static void applyEnchantments(ItemStack stack, boolean silk) {
        Enchantment fortune = Enchantments.BLOCK_FORTUNE;
        Enchantment silkTouch = Enchantments.SILK_TOUCH;
        java.util.Map<Enchantment, Integer> enchantments = new java.util.HashMap<>(
                EnchantmentHelper.getEnchantments(stack));
        enchantments.put(fortune, silk ? 0 : XmtConfig.toolFortuneLevel());
        enchantments.put(silkTouch, silk ? 1 : 0);
        enchantments.values().removeIf(value -> value <= 0);
        EnchantmentHelper.setEnchantments(enchantments, stack);
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ToolAction action) {
        ToolMode mode = mode(stack);
        if (action == ToolActions.PICKAXE_DIG) {
            return mode.has(ToolMode.PICKAXE);
        }
        if (action == ToolActions.SHOVEL_DIG || action == ToolActions.SHOVEL_FLATTEN) {
            return mode.has(ToolMode.SHOVEL);
        }
        if (action == ToolActions.AXE_DIG || action == ToolActions.AXE_STRIP
                || action == ToolActions.AXE_SCRAPE || action == ToolActions.AXE_WAX_OFF) {
            return mode.has(ToolMode.AXE);
        }
        if (action == ToolActions.HOE_DIG || action == ToolActions.HOE_TILL) {
            return mode.has(ToolMode.HOE);
        }
        if (action == ToolActions.SHEARS_DIG || action == ToolActions.SHEARS_HARVEST
                || action == ToolActions.SHEARS_CARVE || action == ToolActions.SHEARS_DISARM) {
            return mode.has(ToolMode.SHEARS);
        }
        if (action == ToolActions.SWORD_DIG) {
            return mode.has(ToolMode.SHEARS) || mode.has(ToolMode.AXE);
        }
        if (action == ToolActions.SHIELD_BLOCK) {
            return mode.has(ToolMode.SHIELD);
        }
        return super.canPerformAction(stack, action);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ToolMode mode = mode(stack);
        // Staff first: casting a selected spell must win over blocking, otherwise "all" mode could
        // never cast. If the cast does nothing, fall through to the shield.
        if (mode.has(ToolMode.STAFF) && StaffCompat.cast(level, player, hand).consumesAction()) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (mode.has(ToolMode.SHIELD) && !player.isSecondaryUseActive()) {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        ItemStack stack = context.getItemInHand();
        ToolMode mode = mode(stack);
        InteractionResult result = InteractionResult.PASS;
        if (player.isSecondaryUseActive() && mode.has(ToolMode.HOE)) {
            result = ItemDelegates.delegateOn(context, Items.IRON_HOE);
        } else if (mode.has(ToolMode.SHOVEL)) {
            result = ItemDelegates.delegateOn(context, Items.IRON_SHOVEL);
        }
        if (!result.consumesAction() && mode.has(ToolMode.HOE)) {
            result = ItemDelegates.delegateOn(context, Items.IRON_HOE);
        }
        if (!result.consumesAction() && mode.has(ToolMode.AXE)) {
            result = ItemDelegates.delegateOn(context, Items.IRON_AXE);
        }
        if (!result.consumesAction() && mode.has(ToolMode.SHEARS)) {
            result = ItemDelegates.delegateOn(context, Items.SHEARS);
        }
        if (!result.consumesAction() && mode.has(ToolMode.WRENCH)) {
            result = WrenchCompat.wrench(context);
        }
        if (!result.consumesAction() && mode.has(ToolMode.STAFF)) {
            result = StaffCompat.cast(context.getLevel(), player, context.getHand());
        }
        return result;
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        float speed = super.getDestroySpeed(stack, state);
        return speed > 1.0F ? speed : ToolComponents.MINING_SPEED;
    }

    /**
     * Everything that needs a tool drops for this item.
     *
     * <p>1.20.1 asks {@code isCorrectToolForDrops(BlockState)} when deciding drops, while the
     * two-argument form is only the Forge extension point. Both have to answer, otherwise the
     * vanilla default of {@code false} wins and nothing drops.
     */
    @Override
    public boolean isCorrectToolForDrops(BlockState state) {
        return true;
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return true;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return mode(stack).has(ToolMode.SHIELD) ? UseAnim.BLOCK : UseAnim.NONE;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72_000;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return true;
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return true;
    }

    @Override
    public int getEnchantmentValue() {
        return 30;
    }
}
