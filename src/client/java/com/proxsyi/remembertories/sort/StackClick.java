package com.proxsyi.remembertories.sort;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
/** Predict the exact vanilla slot/cursor result before an ordinary pickup click. */
final class StackClick {
    record Result(ItemStack slot,ItemStack cursor){}
    static int slot(int action){return action<0?~action:action;}
    static Result predict(Slot slot,ItemStack previous,ItemStack carried,boolean right){
        if(carried.isEmpty())return right?null:new Result(ItemStack.EMPTY,previous);
        if(!slot.mayPlace(carried))return null;
        int capacity=slot.getMaxStackSize(carried);
        if(previous.isEmpty()||ItemStack.isSameItemSameComponents(carried,previous)){
            int n=Math.min(right?1:carried.getCount(),capacity-previous.getCount());
            if(n<=0)return null;
            int rest=carried.getCount()-n;
            return new Result(carried.copyWithCount(previous.getCount()+n),rest==0?ItemStack.EMPTY:carried.copyWithCount(rest));
        }
        if(right||carried.getCount()>capacity)return null;
        return new Result(carried,previous);
    }
}
