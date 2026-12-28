package com.proxsyi.remembertories.ui;
import com.proxsyi.remembertories.RemembertoriesClient;
import com.proxsyi.remembertories.model.*;
import com.proxsyi.remembertories.sort.BackgroundSorter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
final class MoveProfileAction implements Runnable {
    private final Minecraft client;private final Screen screen;private final PreferenceStore store;
    private final BackgroundSorter sorter;private final RemembertoriesClient controller;
    private final InventoryPreferences.Layout layout;
    private Button button;
    MoveProfileAction(Minecraft c,Screen s,PreferenceStore p,BackgroundSorter b,RemembertoriesClient r,InventoryPreferences.Layout l){client=c;screen=s;store=p;sorter=b;controller=r;layout=l;}
    void bind(Button b){button=b;}
    private void fail(String text){button.setMessage(Component.literal(text));}
    @Override public void run(){
        var source=store.get();boolean wasLocal=store.usingScope();
        int index=source.layouts.indexOf(layout);
        if(index<0||!store.hasContext()||store.unavailable()){fail("Move unavailable");return;}
        boolean sourceDrop=DropPreferences.layout(client,store,layout.name());
        if(sourceDrop&&!DropPreferences.setLayout(client,store,layout.name(),false)){fail("Move failed");return;}
        if(!store.setScope(!wasLocal)){
            if(sourceDrop)DropPreferences.setLayout(client,store,layout.name(),true);
            fail("Move failed");return;
        }
        var target=store.get();
        if(target.layouts.size()>=100||target.layouts.stream().anyMatch(l->l.name().equalsIgnoreCase(layout.name()))){
            if(store.setScope(wasLocal)&&sourceDrop)DropPreferences.setLayout(client,store,layout.name(),true);fail("Name exists or full");return;
        }
        // Never silently transfer an auto-drop opt-in to a different world or global scope.
        if(DropPreferences.layout(client,store,layout.name())&&!DropPreferences.setLayout(client,store,layout.name(),false)){
            if(store.setScope(wasLocal)&&sourceDrop)DropPreferences.setLayout(client,store,layout.name(),true);fail("Move failed");return;
        }
        int targetIndex=target.layouts.size();source.layouts.remove(index);target.layouts.add(layout);
        if(!store.save()){
            target.layouts.remove(layout);source.layouts.add(index,layout);if(store.setScope(wasLocal)&&sourceDrop)DropPreferences.setLayout(client,store,layout.name(),true);
            fail("Move failed");return;
        }
        KitSelection.scope(store.scopeKey());
        if(layout.enabled())KitSelection.select(layout.name());
        controller.preview(-1);sorter.reset();InventoryExtras.profileSaved(screen,targetIndex);
    }
}
