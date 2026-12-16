package com.luckywheel;

import java.util.*;
import static com.luckywheel.Checks.*;

final class Wheel {
    String id, name, creator="CONSOLE", worldName="", placement="auto", mode="online", theme="rainbow";
    UUID uuid=UUID.randomUUID(), worldId;
    long created=System.currentTimeMillis();
    double x,y,z, yaw,pitch,roll, diameter=8, depth=.025, pointerAngle, textSize=1,pointerSize=1,borderWidth=.043;
    boolean hidden, glow, heading=true, hint=true;
    int seed=new Random().nextInt(1000000);
    List<String> palette=new ArrayList<>(), excluded=new ArrayList<>();
    Map<String,String> colors=new LinkedHashMap<>(Map.of("pointer","#FFD467","border","#262C48","hub","#FFF9E3","separator","#FFFFFF","highlight","#FFE442"));
    List<Entry> entries=new ArrayList<>();
    List<String> onlineRewards=new ArrayList<>();
    Filter filter=new Filter();
    Motion motion=new Motion();
    Announce announce=new Announce();
    String spinPermission="";
    double cooldown=3;
    static final String PLACEMENTS="auto floor wall ceiling floating";
    static final String MODES="online custom mixed weighted";
    static final String RANGES="all world nearby starter winner";
    static final String DIRECTIONS="clockwise counterclockwise random";
    static final String CURVES="smooth linear cubic sine";
    static class Entry {
        String id,name,color="",textColor="";
        double weight=1;
        List<String> rewards=new ArrayList<>();
        Entry(String id,String name) { this.id=id;this.name=name; }
        Entry() { this("entry","entry"); }
        void validate() {
            id=Checks.id(id); name=label(name);
            range(weight,Double.MIN_VALUE,Double.MAX_VALUE);
            if (!color.isEmpty()) Colors.rgb(color);
            if (!textColor.isEmpty()) Colors.rgb(textColor);
            require(rewards.size()<=32,"budget");
            rewards.forEach(RewardManager::validate);
        }
    }
    static class Filter {
        boolean includeOp=true,includeStarter=true,includeSpectator=true,displayName,worldOnly;
        double radius;
        String permission="",offline="keep";
    }
    static class Motion {
        double duration=8, acceleration=1.2,deceleration=3.5,speed=2;
        int minRounds=4,maxRounds=7,interval=2,highlightTicks=60;
        String direction="random",animation="smooth";
        boolean sound=true,particle=true;
        void validate(){
            range(duration,1,600); range(speed,.01,8);
            range(acceleration,.05,600); range(deceleration,.05,600);
            range(minRounds,1,2000); range(maxRounds,minRounds,2000);
            range(interval,1,20); range(highlightTicks,0,12000);
            direction=choice(direction,DIRECTIONS); animation=choice(animation,CURVES);
            require(speed*WheelAnimation.area(this)+1e-10>=minRounds+1,"motion-conflict");
        }
    }
    static class Announce {
        boolean broadcast=true,title=true,actionbar,bossbar,firework;
        String range="all";
        double radius=48;
    }
    void facing(String face) {
        yaw=switch(choice(face,"north east south west up down")) {
            case "north" -> 180; case "west" -> 90; case "east" -> -90; default -> 0;
        };
        pitch=face.equalsIgnoreCase("up")?-90:face.equalsIgnoreCase("down")?90:0;
        roll=0;
    }
    Entry entry(String key) {
        return entries.stream().filter(e->e.id.equalsIgnoreCase(key)).findFirst().orElseThrow(()->new IllegalArgumentException("entry-missing"));
    }
    int color(String key) { return Colors.rgb(colors.get(key)); }
    double radius(){return diameter/2;}
    void validate() {
        id=Checks.id(id);name=label(name);
        require(uuid!=null && worldId!=null && !worldName.isBlank() && creator!=null,"bad-world");
        for (double n:new double[]{x,y,z,yaw,pitch,roll,pointerAngle}) range(n,-3e7,3e7);
        require(Double.isFinite(diameter) && diameter>=.0625,"bad-size");
        // Bound by the representable world envelope, never by an entity count per block.
        require(Math.max(Math.abs(x),Math.abs(z))+diameter*.8 < 29999984 && Math.abs(y)+diameter*.8<20000000, "world-limit");
        placement=choice(placement,PLACEMENTS);mode=choice(mode,MODES);
        range(depth,0,.5);range(textSize,.05,6);range(pointerSize,.1,3);range(borderWidth,.003,.22);
        range(cooldown,0,86400);range(filter.radius,0,60000000);range(announce.radius,0,60000000);
        announce.range=choice(announce.range,RANGES); filter.offline=choice(filter.offline,"keep cancel");
        require(spinPermission!=null && filter.permission!=null && !excluded.contains(null),"bad-choice");
        require(onlineRewards.size()<=32,"budget");
        onlineRewards.forEach(RewardManager::validate);
        motion.validate();
        require(Colors.THEMES.containsKey(theme),"bad-choice");
        for(String key:"pointer border hub separator highlight".split(" ")) color(key);
        colors.forEach((k,v)->{choice(k,Colors.PARTS); Colors.rgb(v);});
        palette.forEach(Colors::rgb);
        Set<String> ids=new HashSet<>();
        for (Entry e:entries) { e.validate();require(ids.add(e.id),"duplicate"); }
        if(mode.equals("weighted") && !entries.isEmpty()) new Lottery(entries.stream().mapToDouble(e->e.weight).toArray());
    }
}
