package xiabis.modpack.toolbox.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.fml.ModList;
import xiabis.modpack.toolbox.compat.ApotheosisCompat;
import xiabis.modpack.toolbox.config.XmtConfig;
import xiabis.modpack.toolbox.util.ItemData;

/**
 * Universal weapon: sword sweeping, axe shield-breaking and bow/crossbow style shooting.
 *
 * <p>1.20.1 has no mace, so the falling smash from the 1.21 build is intentionally absent here.
 */
public class OmniWeaponItem extends Item {
    public static final int DURABILITY = 32_500;
    /** Vanilla bow reaches full power after 20 ticks; quick charge shortens it. */
    public static final int BASE_CHARGE_TICKS = 20;

    private static final UUID DAMAGE_ID = id("omni_weapon_attack_damage");
    private static final UUID SPEED_ID = id("omni_weapon_attack_speed");
    private static final UUID ENTITY_RANGE_ID = id("omni_weapon_entity_range");

    private static UUID id(String path) {
        return UUID.nameUUIDFromBytes(path.getBytes(StandardCharsets.UTF_8));
    }

    private static final java.util.Set<String> BUILTIN_MODS = java.util.Set.of("minecraft", "forge", "java", "fml");

    public OmniWeaponItem(Properties properties) {
        super(properties);
    }

    /** Attack damage equals the amount of installed mods times the configured multiplier. */
    public static double attackDamage() {
        return modCount() * XmtConfig.weaponDamagePerMod();
    }

    public static int modCount() {
        ModList modList = ModList.get();
        if (modList == null) {
            return 1;
        }
        long mods = modList.getMods().stream()
                .filter(info -> !BUILTIN_MODS.contains(info.getModId()))
                .count();
        return (int) Math.max(1L, mods);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || ItemData.stateApplied(stack)) {
            return;
        }
        stack.getOrCreateTag().putBoolean("Unbreakable", true);
        seedEnchantments(stack);
        ApotheosisCompat.applyDefaults(stack);
        ItemData.setStateApplied(stack, true);
    }

    private static void seedEnchantments(ItemStack stack) {
        Enchantment looting = BuiltInRegistries.ENCHANTMENT.getOrThrow(Enchantments.MOB_LOOTING);
        Map<Enchantment, Integer> enchantments = new HashMap<>(EnchantmentHelper.getEnchantments(stack));
        enchantments.put(looting, XmtConfig.weaponLootingLevel());
        EnchantmentHelper.setEnchantments(enchantments, stack);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) {
            return super.getDefaultAttributeModifiers(slot);
        }
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(DAMAGE_ID, "omni_weapon_attack_damage",
                Math.max(0.0D, attackDamage() - 1.0D), AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.ATTACK_SPEED, new AttributeModifier(SPEED_ID, "omni_weapon_attack_speed",
                XmtConfig.weaponAttackSpeed() - 4.0D, AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(ENTITY_RANGE_ID,
                "omni_weapon_entity_range", XmtConfig.weaponEntityReach(), AttributeModifier.Operation.ADDITION));
        return builder.build();
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ToolAction action) {
        if (action == ToolActions.SWORD_DIG || action == ToolActions.SWORD_SWEEP) {
            return true;
        }
        if (action == ToolActions.AXE_STRIP || action == ToolActions.AXE_SCRAPE
                || action == ToolActions.AXE_WAX_OFF) {
            return true;
        }
        return super.canPerformAction(stack, action);
    }

    @Override
    public boolean canDisableShield(ItemStack stack, ItemStack shield, LivingEntity entity, LivingEntity attacker) {
        return true;
    }

    /** Right click draws like a bow when the player has ammo. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (findAmmo(player).isEmpty()) {
            return InteractionResultHolder.pass(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72_000;
    }

    /** Ticks needed for a full draw, shortened by quick charge (like a crossbow). */
    public static int fullChargeTicks(ItemStack stack) {
        int quickCharge = EnchantmentHelper.getItemEnchantmentLevel(
                BuiltInRegistries.ENCHANTMENT.getOrThrow(Enchantments.QUICK_CHARGE), stack);
        return Math.max(3, BASE_CHARGE_TICKS - 5 * quickCharge);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player)) {
            return;
        }
        int used = this.getUseDuration(stack) - timeLeft;
        float charge = Math.min(1.0F, (float) used / (float) fullChargeTicks(stack));
        float power = (charge * charge + 2.0F * charge) / 3.0F;
        if (power < 0.1F) {
            return;
        }
        ItemStack ammo = findAmmo(player);
        if (ammo.isEmpty() || !(level instanceof ServerLevel serverLevel)) {
            return;
        }

        float spread = EnchantmentHelper.processProjectileSpread(serverLevel, stack, player, 0.0F);
        int arrows = spread > 0.0F ? 3 : 1;
        float step = arrows == 1 ? 0.0F : 2.0F * spread / (float) (arrows - 1);
        float start = (float) ((arrows - 1) % 2) * step / 2.0F;
        float sign = 1.0F;
        double modBonus = Math.max(0.0D, attackDamage() - 1.0D) * 0.5D;
        for (int i = 0; i < arrows; i++) {
            float offset = start + sign * (float) ((i + 1) / 2) * step;
            sign = -sign;
            ItemStack projectile = ammo.copyWithCount(1);
            AbstractArrow arrow = projectile.getItem() instanceof ArrowItem arrowItem
                    ? arrowItem.createArrow(serverLevel, projectile, player)
                    : new net.minecraft.world.entity.projectile.Arrow(serverLevel, player, projectile);
            arrow.shootFromRotation(player, player.getXRot(), player.getYRot() + offset, 0.0F, power * 3.0F, 1.0F);
            if (charge >= 1.0F) {
                arrow.setCritArrow(true);
            }
            if (modBonus > 0.0D) {
                arrow.setBaseDamage(arrow.getBaseDamage() + modBonus);
            }
            serverLevel.addFreshEntity(arrow);
        }
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT,
                SoundSource.PLAYERS, 1.0F,
                1.0F / (serverLevel.getRandom().nextFloat() * 0.4F + 1.2F) + power * 0.5F);
        if (!player.getAbilities().instabuild) {
            ammo.shrink(1);
        }
    }

    /** Looks for any arrow in the inventory (the weapon is not a vanilla bow). */
    private static ItemStack findAmmo(Player player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack candidate = player.getInventory().getItem(slot);
            if (candidate.getItem() instanceof ArrowItem) {
                return candidate;
            }
        }
        return player.getAbilities().instabuild ? new ItemStack(Items.ARROW) : ItemStack.EMPTY;
    }

    /** Sword interaction only: cobwebs at 15x, sword-efficient blocks at 1.5x, nothing else. */
    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        if (state.is(Blocks.COBWEB)) {
            return 15.0F;
        }
        return state.is(BlockTags.SWORD_EFFICIENT) ? 1.5F : 1.0F;
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return state.is(Blocks.COBWEB) || state.is(BlockTags.SWORD_EFFICIENT)
                || !state.requiresCorrectToolForDrops();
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
