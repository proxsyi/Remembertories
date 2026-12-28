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
        List<ItemSpec> result;
    }
    static List<ItemSpec> read(InventoryView.SnapshotCache key,LocalPlayer player){
        var s=states.computeIfAbsent(key,k->new State());
        if(s.owner!=player){s.owner=player;Arrays.fill(s.snapshots,null);s.result=null;}
        boolean changed=s.result==null;
        for(int i=0;i<s.specs.length;i++){
            var stack=InventoryView.stack(player,i);
            if(s.snapshots[i]==null||!ItemStack.matches(s.snapshots[i],stack)||!stack.isEmpty()&&!com.proxsyi.remembertories.model.QuantityDropPolicy.hasCount(s.specs[i])){
                s.snapshots[i]=stack.copy();
                s.specs[i]=InventoryView.spec(player,stack);changed=true;
            }
        }
        if(changed)s.result=List.copyOf(Arrays.asList(s.specs));
        return s.result;
    }
}
