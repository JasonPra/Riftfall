package org.Azkerash.riftfall.corpse;

import net.minecraft.nbt.CompoundTag;

/** One authoritative representation; stale bodies and stale interactions cannot transfer loot. */
public final class CorpsePlacement {
    public enum Form {
        MOVING,
        SETTLED,
        CARRIED,
        RETIRED
    }

    private Form form;
    private String holder;
    private long revision;

    public CorpsePlacement(Form form, String holder) {
        if (holder.isBlank())
            throw new IllegalArgumentException("A corpse needs a physical holder");
        this.form = form;
        this.holder = holder;
    }

    public Form form() {
        return form;
    }

    public String holder() {
        return holder;
    }

    public long revision() {
        return revision;
    }

    public boolean matches(Form expected, String owner, long version) {
        return form != Form.RETIRED
                && form == expected
                && holder.equals(owner)
                && revision == version;
    }

    public boolean move(Form expected, String owner, long version, Form next, String destination) {
        if (destination.isBlank() || !matches(expected, owner, version)) return false;
        form = next;
        holder = destination;
        revision++;
        return true;
    }

    public CompoundTag save() {
        var tag = new CompoundTag();
        tag.putString("Form", form.name());
        tag.putString("Holder", holder);
        tag.putLong("Revision", revision);
        return tag;
    }

    public static CorpsePlacement load(CompoundTag tag) {
        var result =
                new CorpsePlacement(Form.valueOf(tag.getString("Form")), tag.getString("Holder"));
        result.revision = tag.getLong("Revision");
        return result;
    }
}
