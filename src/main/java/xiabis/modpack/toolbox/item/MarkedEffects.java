package xiabis.modpack.toolbox.item;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;

/**
 * The potion flask stores the effects the player marked while sneaking. Every entry keeps the
 * strongest amplifier that has been marked so far; re-marking the same effect at the same or a
 * lower level does not change anything.
 */
public record MarkedEffects(List<MarkedEffect> entries) {
    public static final int MAX_ENTRIES = 16;
    public static final MarkedEffects EMPTY = new MarkedEffects(List.of());

    public MarkedEffects {
        entries = List.copyOf(entries);
    }

    public boolean isEmpty() {
        return this.entries.isEmpty();
    }

    public Optional<MarkedEffect> find(Holder<MobEffect> effect) {
        return this.entries.stream().filter(entry -> entry.effect().equals(effect)).findFirst();
    }

    /**
     * Adds the given effect, or upgrades an already marked entry when {@code level} is higher.
     * Returns {@code this} when nothing changed.
     */
    public MarkedEffects mark(Holder<MobEffect> effect, int level) {
        if (level <= 0) {
            return this;
        }
        List<MarkedEffect> copy = new ArrayList<>(this.entries);
        Optional<MarkedEffect> existing = this.find(effect);
        if (existing.isPresent()) {
            MarkedEffect entry = existing.get();
            if (entry.level() >= level) {
                return this;
            }
            copy.set(copy.indexOf(entry), new MarkedEffect(effect, level));
            return new MarkedEffects(copy);
        }
        if (copy.size() >= MAX_ENTRIES) {
            return this;
        }
        copy.add(new MarkedEffect(effect, level));
        return new MarkedEffects(copy);
    }

    /** Marked effects sorted by their translation key so the tooltip order is stable. */
    public List<MarkedEffect> sorted() {
        return this.entries.stream()
                .sorted(Comparator.comparing(entry -> entry.effect().value().getDescriptionId()))
                .toList();
    }

    /** Writes the marked effects into NBT, replacing the 1.21.1 data-component codec. */
    public CompoundTag save() {
        ListTag list = new ListTag();
        for (MarkedEffect entry : this.entries) {
            ResourceLocation id = BuiltInRegistries.MOB_EFFECT.getKey(entry.effect().value());
            if (id == null) {
                continue;
            }
            CompoundTag tag = new CompoundTag();
            tag.putString("effect", id.toString());
            tag.putInt("level", entry.level());
            list.add(tag);
        }
        CompoundTag out = new CompoundTag();
        out.put("entries", list);
        return out;
    }

    public static MarkedEffects load(CompoundTag tag) {
        ListTag list = tag.getList("entries", Tag.TAG_COMPOUND);
        List<MarkedEffect> entries = new ArrayList<>(list.size());
        for (int index = 0; index < list.size(); index++) {
            CompoundTag entry = list.getCompound(index);
            ResourceLocation id;
            try {
                id = new ResourceLocation(entry.getString("effect"));
            } catch (RuntimeException invalid) {
                continue;
            }
            Optional<Holder.Reference<MobEffect>> effect = BuiltInRegistries.MOB_EFFECT.getHolder(id);
            int level = Math.max(1, Math.min(256, entry.getInt("level")));
            effect.ifPresent(holder -> entries.add(new MarkedEffect(holder, level)));
        }
        return entries.isEmpty() ? EMPTY : new MarkedEffects(entries);
    }

    public record MarkedEffect(Holder<MobEffect> effect, int level) {
    }
}
