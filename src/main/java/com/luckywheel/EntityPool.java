package com.luckywheel;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.persistence.*;
import org.bukkit.plugin.Plugin;

/** Limits and ownership are shared by all wheels, including Interaction entities. */
final class EntityPool {
    private final NamespacedKey owner, wheel, kind, revision, number;
    private final Map<UUID,UUID> live=new HashMap<>();
    int allowance;
    EntityPool(Plugin plugin){
        owner=new NamespacedKey(plugin,"owner"); wheel=new NamespacedKey(plugin,"wheel");
        kind=new NamespacedKey(plugin,"component");revision=new NamespacedKey(plugin,"revision");
        number=new NamespacedKey(plugin,"number");
    }
    void tag(Entity entity,Wheel w,String type,int i) {
        entity.setPersistent(false);
        entity.setGravity(false);
        entity.setInvulnerable(true);
        entity.setSilent(true);
        var p=entity.getPersistentDataContainer();
        p.set(owner,PersistentDataType.STRING,"LuckyWheel");
        p.set(wheel,PersistentDataType.STRING,w.uuid.toString());
        p.set(kind,PersistentDataType.STRING,type);
        p.set(revision,PersistentDataType.INTEGER,1);
        p.set(number,PersistentDataType.INTEGER,i);
    }
    UUID lookup(Entity entity){return live.get(entity.getUniqueId());}
    int count(){return live.size();}
    boolean allowed(Settings cfg){return allowance>0 && live.size()<cfg.total();}
    void add(Entity entity,Wheel w){allowance--;live.put(entity.getUniqueId(),w.uuid);}
    void remove(Entity entity) {
        if(live.remove(entity.getUniqueId())!=null && entity.isValid())entity.remove();
    }
    int sweep(Iterable<? extends Entity> entities) {
        int count=0;
        for(Entity e:entities){
            if(!(e instanceof Display || e instanceof Interaction) || lookup(e)!=null)continue;
            var p=e.getPersistentDataContainer();
            if("LuckyWheel".equals(p.get(owner,PersistentDataType.STRING)) &&
                    p.has(wheel,PersistentDataType.STRING) && p.has(kind,PersistentDataType.STRING)
                    && p.has(number,PersistentDataType.INTEGER) && p.has(revision,PersistentDataType.INTEGER)){
                e.remove();count++;
            }
        }
        return count;
    }
    int sweep(){
        int n=0;
        for(World world:Bukkit.getWorlds()) n+=sweep(world.getEntitiesByClasses(Display.class,Interaction.class));
        return n;
    }
}
