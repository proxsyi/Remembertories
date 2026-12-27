package com.proxsyi.remembertories.model;

import java.util.*;

/** Registry identity plus a serialized, count-independent snapshot of item components. */
public record ItemSpec(String id, String encoded, Map<String,String> components, List<String> tags) {
    public static final ItemSpec EMPTY = new ItemSpec("", "", Map.of(), List.of());
    public ItemSpec {
        id = Objects.requireNonNull(id);
        encoded = encoded == null ? "" : encoded;
        components = components == null ? Map.of() : Map.copyOf(components);
        tags = tags == null ? List.of() : List.copyOf(tags);
    }
    public boolean empty() { return id.isBlank(); }
    public boolean incomplete(){return tags.contains("remembertories:incomplete-data");}
    public boolean customIdentity(){return MatchQuality.hasIdentity(components);}
    public boolean compatibleIdentity(ItemSpec other){
        return (!customIdentity()&&!other.customIdentity())||
            id.equals(other.id)&&MatchQuality.sameIdentity(components,other.components);
    }

    public int match(ItemSpec candidate) {
        if (empty() || candidate.empty() || incomplete() || candidate.incomplete()) return 0;
        boolean sameId = id.equals(candidate.id);
        var desired = MatchQuality.meaningful(components);
        var actual = MatchQuality.meaningful(candidate.components);
        if (sameId && desired.equals(actual)) return 100_000;
        if(!compatibleIdentity(candidate))return 0;
        int similarity = 0;
        for(var entry:desired.entrySet()) {
            if (entry.getValue().equals(actual.get(entry.getKey()))) similarity += 12;
        }
        similarity -= Math.abs(desired.size()-actual.size());
        if (sameId) return 50_000 + Math.max(0,similarity);
        // Registry tags and the final identifier word express a category across
        // material tiers and mod namespaces. Neither alone authorizes arbitrary substitutions.
        String a = tail(id), b = tail(candidate.id);
        if (a.length()<3 || !a.equals(b)) return 0;
        long shared = 0;
        for (String tag : tags) if (!tag.startsWith("remembertories:") && candidate.tags.contains(tag)) shared++;
        if (shared==0) return 0;
        return 1_000 + (int)Math.min(500,shared*20) + Math.max(0,similarity);
    }

    private static String tail(String id) {
        String path = id.substring(id.indexOf(':')+1);
        String[] words=path.split("[_/.:-]");
        return words.length==0?"":words[words.length-1];
    }
}
