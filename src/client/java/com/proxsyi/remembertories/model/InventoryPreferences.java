package com.proxsyi.remembertories.model;

import java.util.*;

public final class InventoryPreferences {
    public static final int OFFHAND = 36;
    public static final int SLOT_COUNT = 41;
    public enum Mode { AUTO, INSTANT, DELAYED }
    public enum Condition { ALWAYS, PRESENT, ABSENT }

    public record Layout(String name, List<ItemSpec> slots, boolean enabled) {
        public Layout {
            name = Objects.requireNonNull(name).trim();
            if (name.isEmpty() || name.length() > 64 || (slots.size() != 37 && slots.size() != SLOT_COUNT))
                throw new IllegalArgumentException("Invalid layout");
            var expanded = new ArrayList<>(slots);
            while (expanded.size() < SLOT_COUNT) expanded.add(ItemSpec.EMPTY);
            slots = List.copyOf(expanded);
        }
    }

    public record Rule(ItemSpec item, Condition condition, String trigger, List<Integer> slots) {
        public Rule {
            Objects.requireNonNull(item);
            Objects.requireNonNull(condition);
            Objects.requireNonNull(trigger);
            Objects.requireNonNull(slots);
            if (item.empty() || (condition != Condition.ALWAYS && trigger.isBlank()) ||
                    slots.isEmpty() || slots.stream().anyMatch(i -> i < 0 || i >= SLOT_COUNT)
                    || new HashSet<>(slots).size() != slots.size())
                throw new IllegalArgumentException("Invalid preferred-slot rule");
            slots = List.copyOf(slots);
        }

        public boolean applies(List<String> inventory) {
            return switch (condition) {
                case ALWAYS -> true;
                case PRESENT -> inventory.contains(trigger);
                case ABSENT -> !inventory.contains(trigger);
            };
        }
    }

    public boolean enabled = false;
    public boolean ghosts = true;
    public Mode mode = Mode.AUTO;
    public int delayTicks = 5;
    // Zero is a legacy sentinel: configurations with one delay migrate to a fixed range.
    public int delayMaxTicks = 0;
    public boolean visibleSort = false;

    public int delayMinTicks() { return Math.clamp(delayTicks, 2, 40); }
    public int delayMaxTicks() {
        return delayMaxTicks <= 0 ? delayMinTicks() : Math.clamp(delayMaxTicks, delayMinTicks(), 40);
    }
    public void setDelayRange(int minimum, int maximum) {
        delayTicks = Math.clamp(minimum, 2, 40);
        delayMaxTicks = Math.clamp(maximum, delayTicks, 40);
    }
    /** A deterministic range, not randomized or simulated player input. */
    public int delayForStep(long step) {
        int min=delayMinTicks(), max=delayMaxTicks();
        return min+(int)Math.floorMod(step,(long)max-min+1);
    }
    public List<Layout> layouts = new ArrayList<>();
    public List<Rule> rules = new ArrayList<>();
    public Set<Integer> lockedSlots = new HashSet<>();

    public void normalize() {
        if (mode == null) mode = Mode.AUTO;
        setDelayRange(delayMinTicks(), delayMaxTicks());
        if (layouts == null) layouts = new ArrayList<>();
        if (rules == null) rules = new ArrayList<>();
        if (lockedSlots == null) lockedSlots = new HashSet<>();
        layouts = new ArrayList<>(layouts.stream().filter(Objects::nonNull).limit(100).toList());
        rules = new ArrayList<>(rules.stream().filter(Objects::nonNull).limit(100).toList());
        lockedSlots.removeIf(i -> i == null || i < 0 || i >= SLOT_COUNT);
    }
}
