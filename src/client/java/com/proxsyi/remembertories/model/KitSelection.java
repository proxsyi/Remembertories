package com.proxsyi.remembertories.model;

import java.nio.file.*;
import java.util.*;

public final class KitSelection {
    private static Path file;
    private static String selection="";
    private static String scope="global";
    private static final Properties selections=new Properties();
    private static List<InventoryPreferences.Layout> reported;
    private static int current=-1;
    private static List<ItemSpec> observed;
    private static boolean typeState;
    private KitSelection(){}
    public static void configure(Path path){
        if(file!=null)return;
        file=path;
        try{if(Files.exists(path))try(var reader=Files.newBufferedReader(path)){selections.load(reader);selection=selections.getProperty(scope,"");}}catch(Exception ignored){}
    }
    public static void scope(String key){
        if(scope.equals(key))return;
        scope=key;selection=selections.getProperty(scope,"");reported=null;
    }
    private static void save(){
        if(selection.isEmpty())selections.remove(scope);else selections.setProperty(scope,selection);
        if(file!=null)try{Files.createDirectories(file.getParent());try(var writer=Files.newBufferedWriter(file)){selections.store(writer,null);}}catch(Exception ignored){}
    }
    public static boolean auto(){return selection.isEmpty();}
    public static String selectedName(){return selection;}
    public static void selectAuto(){selection="";reported=null;save();}
    public static void select(String name){selection=name==null?"":name;reported=null;save();}
    private static int explicit(InventoryPreferences p){
        if(auto())return -1;
        for(int i=0;i<p.layouts.size();i++)if(p.layouts.get(i).enabled()&&p.layouts.get(i).name().equals(selection))return i;
        selectAuto();return -1;
    }
    public static int current(PreferenceStore store){
        var p=store.get();
        int explicit=explicit(p);if(explicit>=0)return explicit;
        if(reported!=null&&reported.equals(p.layouts)&&current>=0&&current<p.layouts.size())return current;
        for(int i=0;i<p.layouts.size();i++)if(p.layouts.get(i).enabled())return i;
        return -1;
    }
    public static int selected(PreferenceStore store,List<ItemSpec> inventory){return selected(store.get(),inventory);}
    public static int selected(InventoryPreferences p,List<ItemSpec> inventory){
        int chosen=explicit(p);
        if(chosen<0){
            if(reported!=null&&reported.equals(p.layouts)&&inventory.equals(observed)&&typeState==TypeSort.enabled())return current;
            int best=-1;
            int[] scores=new int[p.layouts.size()];Arrays.fill(scores,-1);
            for(int i=0;i<p.layouts.size();i++){
                var l=p.layouts.get(i);if(!l.enabled())continue;
                scores[i]=quality(l,inventory);best=Math.max(best,scores[i]);
            }
            for(int i=0;i<scores.length;i++)if(scores[i]>=0&&scores[i]>=best-50){chosen=i;break;}
        }
        current=chosen;reported=List.copyOf(p.layouts);observed=List.copyOf(inventory);typeState=TypeSort.enabled();return chosen;
    }
    private record Pair(int desired,int actual,int score){}
    private static int quality(InventoryPreferences.Layout layout,List<ItemSpec> inventory){
        int desiredCount=0,actualCount=0;
        var pairs=new ArrayList<Pair>();
        for(var item:inventory)if(!item.empty())actualCount++;
        for(int i=0;i<layout.slots().size();i++){
            var desired=layout.slots().get(i);if(desired.empty())continue;
            desiredCount++;
            for(int j=0;j<inventory.size();j++){
                int raw=TypeSort.score(desired,inventory.get(j),i);
                int score=raw>=100000?1000:raw>=50000?950:raw>=20000?800:raw>=10000?750:raw>0?600:0;
                if(score>0)pairs.add(new Pair(i,j,score));
            }
        }
        if(desiredCount==0)return 0;
        pairs.sort(Comparator.comparingInt(Pair::score).reversed());
        var usedDesired=new HashSet<Integer>();var usedActual=new HashSet<Integer>();
        int total=0;
        for(var pair:pairs)if(!usedDesired.contains(pair.desired())&&!usedActual.contains(pair.actual())){
            usedDesired.add(pair.desired());usedActual.add(pair.actual());total+=pair.score();
        }
        return 2*total/Math.max(1,desiredCount+actualCount);
    }
}
