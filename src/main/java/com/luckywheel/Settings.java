package com.luckywheel;

import java.nio.file.Path;
import org.bukkit.configuration.file.YamlConfiguration;

record Settings(int budget,int total,int perTick,double distance,String quality,boolean preview,
                int maxLabel,int retention,int debounce,double reach,Language lang,Wheel defaults) {
    static Settings load(Path root) throws Exception {
        YamlConfiguration y=new YamlConfiguration();
        y.load(root.resolve("config.yml").toFile());
        Language lang=new Language(root,y.getString("language","zh_CN"));
        int budget=(int)Checks.range(y.getInt("render.per-wheel"),64,3000);
        Wheel d=new Wheel();
        d.filter.includeOp=y.getBoolean("online.include-op",true);
        d.filter.includeStarter=y.getBoolean("online.include-starter",true);
        d.filter.includeSpectator=y.getBoolean("online.include-spectator",true);
        d.filter.displayName=y.getBoolean("online.display-name");
        d.filter.worldOnly=y.getBoolean("online.world-only");
        d.filter.permission=y.getString("online.permission","");
        d.filter.radius=y.getDouble("online.radius",0);
        d.filter.offline=y.getString("online.offline","keep");
        d.excluded=y.getStringList("online.exclude");
        d.heading=y.getBoolean("appearance.heading",true);
        d.hint=y.getBoolean("appearance.hint",true);
        d.glow=y.getBoolean("appearance.glow",false);
        d.announce.firework=y.getBoolean("appearance.firework",false);
        d.motion.acceleration=y.getDouble("animation.acceleration",1.2);
        d.motion.deceleration=y.getDouble("animation.deceleration",3.5);
        d.motion.interval=y.getInt("animation.interval",2);
        d.motion.highlightTicks=y.getInt("animation.highlight-ticks",60);
        d.motion.validate();
        return new Settings(budget,(int)Checks.range(y.getInt("render.total"),budget,100000),
                (int)Checks.range(y.getInt("render.spawn-per-tick"),1,256),
                Checks.range(y.getDouble("render.distance"),4,512),
                Checks.choice(y.getString("render.quality"),"low medium high ultra auto"),y.getBoolean("placement-preview",true),
                (int)Checks.range(y.getInt("render.label-limit",16),2,64),
                (int)Checks.range(y.getInt("history-days",90),0,36500),
                (int)Checks.range(y.getInt("online.debounce",10),1,200),
                Checks.range(y.getDouble("interaction-reach",4.5),1,6),lang,d);
    }
}
