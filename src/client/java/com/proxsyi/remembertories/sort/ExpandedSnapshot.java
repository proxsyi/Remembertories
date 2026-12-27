package com.proxsyi.remembertories.sort;
import java.util.*;
import com.proxsyi.remembertories.model.ItemSpec;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
final class ExpandedSnapshot {
    private static final Map<InventoryView.SnapshotCache,State> states=new WeakHashMap<>();
    private static class State {
        final ItemStack[] snapshots=new ItemStack[41];
        final ItemSpec[] specs=new ItemSpec[41];
        LocalPlayer owner;
    }
    static List<ItemSpec> read(InventoryView.SnapshotCache key,LocalPlayer player){
        var s=states.computeIfAbsent(key,k->new State());
        if(s.owner!=player){s.owner=player;Arrays.fill(s.snapshots,null);}
        for(int i=0;i<s.specs.length;i++){
            var stack=InventoryView.stack(player,i);
            if(s.snapshots[i]==null||!ItemStack.isSameItemSameComponents(s.snapshots[i],stack)){
                s.snapshots[i]=stack.copyWithCount(stack.isEmpty()?0:1);
                s.specs[i]=InventoryView.spec(player,stack);
            }
        }
        return List.copyOf(Arrays.asList(s.specs));
    }
}
