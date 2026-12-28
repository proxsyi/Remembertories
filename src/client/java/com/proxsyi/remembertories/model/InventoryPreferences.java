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
    public boolean saveOnDeath = true;
    public boolean deathSortPriority = true;
    // Recovery is never serialized as a normal saved profile.
    public transient boolean deathRecovery;
    public int score(ItemSpec desired,ItemSpec actual,int slot){
        return deathRecovery?(desired.match(actual)>=100_000?100_000:0):TypeSort.score(desired,actual,slot);
    }
    public int targetCount(ItemSpec desired,int capacity){
        return deathRecovery?Math.min(capacity,QuantityDropPolicy.quantity(desired)):StackQuantitySettings.target(desired,capacity);
    }
    public boolean ghosts = true;
    public Mode mode = Mode.AUTO;
    public int delayMinMillis=20;
    public int delayMaxMillis=500;
    public static final int MAX_DELAY_MS=10_000;
    public boolean visibleSort = true;

    public int delayMinMs(){return Math.clamp(delayMinMillis,0,MAX_DELAY_MS);}
    public int delayMaxMs(){return Math.clamp(delayMaxMillis,delayMinMs(),MAX_DELAY_MS);}
    public void setDelayRange(int minimum,int maximum){
        delayMinMillis=Math.clamp(minimum,0,MAX_DELAY_MS);
        delayMaxMillis=Math.clamp(maximum,delayMinMillis,MAX_DELAY_MS);
    }
    /** A bounded deterministic pace; actions still run on Minecraft's client tick. */
    public int delayForStep(long step){
        int min=delayMinMs(),max=delayMaxMs(),width=max-min+1;
        return min+(int)Math.floorMod(step*97L,width);
    }
    public List<Layout> layouts = new ArrayList<>();
    public List<Rule> rules = new ArrayList<>();
    public Set<Integer> lockedSlots = new HashSet<>();

    public void normalize() {
        if (mode == null) mode = Mode.AUTO;
        setDelayRange(delayMinMs(),delayMaxMs());
        if (layouts == null) layouts = new ArrayList<>();
        if (rules == null) rules = new ArrayList<>();
        if (lockedSlots == null) lockedSlots = new HashSet<>();
        layouts = new ArrayList<>(layouts.stream().filter(Objects::nonNull).limit(100).toList());
        for(int i=0;i<layouts.size();i++){var l=layouts.get(i);if(!l.enabled())layouts.set(i,new Layout(l.name(),l.slots(),true));}
        rules = new ArrayList<>(rules.stream().filter(Objects::nonNull).limit(100).toList());
        lockedSlots.removeIf(i -> i == null || i < 0 || i >= SLOT_COUNT);
    }
}
