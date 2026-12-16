package com.luckywheel;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.bukkit.*;
import org.bukkit.boss.*;
import org.bukkit.entity.Player;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;

final class BroadcastManager {
    private final Language lang;
    private final Map<BossBar,Long> bars=new HashMap<>();
    BroadcastManager(Language lang){this.lang=lang;}
    static String time(long millis){
        return DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()));
    }
    static String fmt(double n){return java.math.BigDecimal.valueOf(n).setScale(6,java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();}
    static void sound(Wheel w,Sound sound,float pitch){
        World world=Bukkit.getWorld(w.worldId);
        if(world!=null && w.motion.sound)world.playSound(new Location(world,w.x,w.y,w.z),sound,.85f,pitch);
    }
    private boolean receives(Player p,Wheel w,HistoryManager.Log result,Candidate winner){
        boolean same=p.getWorld().getUID().equals(w.worldId);
        return switch(w.announce.range){
            case "starter" -> p.getUniqueId().equals(result.starterId());
            case "winner" -> p.getUniqueId().equals(winner.player());
            case "world" -> same;
            case "nearby" -> same && WheelRenderer.vec(p.getLocation()).distance(new Frame(w).center)<=w.announce.radius;
            default -> true;
        };
    }
    void announce(Wheel w,HistoryManager.Log result,Candidate winner,long tick) {
        var serializer=LegacyComponentSerializer.legacySection();
        Map<String,String> vars=Map.of("winner",winner.name(),"wheel_id",w.id,"wheel_name",w.name,
                "starter",result.starter(),"entries",String.valueOf(result.entries().size()),"world",w.worldName,
                "time",time(result.time()),"duration",fmt(result.duration()),"probability",fmt(result.probability()));
        BossBar bar=null;
        if(w.announce.bossbar){
            bar=Bukkit.createBossBar(lang.get("bossbar",vars),BarColor.YELLOW,BarStyle.SOLID);
            bars.put(bar,tick+80);
        }
        for(Player p:Bukkit.getOnlinePlayers()){
            if(!receives(p,w,result,winner))continue;
            if(w.announce.broadcast)p.sendMessage(serializer.deserialize(lang.get("chat",vars)));
            if(w.announce.title)p.showTitle(Title.title(serializer.deserialize(lang.get("title",vars)),
                    serializer.deserialize(lang.get("subtitle",vars)),
                    Title.Times.times(Duration.ofMillis(500),Duration.ofMillis(2750),Duration.ofMillis(750))));
            if(w.announce.actionbar)p.sendActionBar(serializer.deserialize(lang.get("actionbar",vars)));
            if(bar!=null)bar.addPlayer(p);
        }
        World world=Bukkit.getWorld(w.worldId);
        if(world==null)return;
        sound(w,Sound.ENTITY_PLAYER_LEVELUP,1.16f);
        Frame f=new Frame(w);
        if(w.motion.particle || w.announce.firework){
            for(int i=0;i<32;i++){
                var point=f.polar(i*11.25,w.radius()*.94,Math.min(.45,w.radius()*.12));
                if(WheelRenderer.loaded(world,point))
                    world.spawnParticle(w.announce.firework?Particle.FIREWORK:Particle.END_ROD,
                            WheelRenderer.loc(world,point),w.announce.firework?4:1,0,0,0,Math.min(.19,w.radius()*.02));
            }
        }
    }
    void tick(long now){
        bars.entrySet().removeIf(e->{if(e.getValue()>now)return false;e.getKey().removeAll();return true;});
    }
    void clear(){bars.keySet().forEach(BossBar::removeAll);bars.clear();}
}
