package com.luckywheel;

import java.util.*;
import org.bukkit.command.CommandSender;
import static com.luckywheel.Checks.*;

final class WheelEdits {
    static final String FLAGS="hide show randomcolor";
    static final String TOGGLES="sound particle broadcast title actionbar bossbar firework";
    static final String FILTERS="op starter spectator display world radius permission offline";
    static String tail(String[] args,int pos) {
        require(args.length>pos,"usage");
        String value=String.join(" ",Arrays.copyOfRange(args,pos,args.length));
        if(value.length()>1 && value.startsWith("\"") && value.endsWith("\""))value=value.substring(1,value.length()-1);
        return value;
    }
    static String permission(String s){
        if(s.equals("-"))return "";
        require(s.matches("[A-Za-z0-9_.-]{1,120}"),"bad-choice");return s;
    }
    static void edit(Wheel w,String[] a){
        String cmd=a[0];
        int len=switch(cmd){
            case "hide","show","randomcolor" -> 2;
            case "position","offset","rotate" -> 5;
            case "filter","color","rounds" -> 4;
            case "timing" -> 6;
            case "rename","palette" -> Math.max(3,a.length);
            default -> 3;
        };
        require(a.length==len,"usage");
        String v=len>2?a[2].toLowerCase(Locale.ROOT):"";
        if(Set.of("position","offset","rotate").contains(cmd)){
            double x=number(v,-3e7,3e7), y=number(a[3],-3e7,3e7), z=number(a[4],-3e7,3e7);
            if(cmd.equals("rotate")){w.yaw=norm(x);w.pitch=norm(y);w.roll=norm(z);}
            if(cmd.equals("offset")){w.x+=x;w.y+=y;w.z+=z;}
            if(cmd.equals("position")){w.x=x;w.y=y;w.z=z;}
            return;
        }
        var m=w.motion;
        switch(cmd){
            case "rename" -> w.name=label(tail(a,2));
            case "hide","show" -> w.hidden=cmd.equals("hide");
            case "size" -> w.diameter=size(v,false);
            case "thickness" -> w.depth=size(v,true)/w.diameter;
            case "facing" -> w.facing(v);
            case "placement" -> {
                w.placement=choice(v,Wheel.PLACEMENTS);
                if(v.equals("floor"))w.facing("up");
                if(v.equals("ceiling"))w.facing("down");
                if(v.equals("wall")){w.pitch=0;w.roll=0;}
            }
            case "pointerangle" -> w.pointerAngle=norm(number(v,-3e7,3e7));
            case "textsize" -> w.textSize=number(v,.05,6);
            case "pointersize" -> w.pointerSize=number(v,.1,3);
            case "borderwidth" -> w.borderWidth=number(v,.003,.22);
            case "mode" -> w.mode=choice(v,Wheel.MODES);
            case "permission" -> w.spinPermission=permission(v);
            case "filter" -> {
                var f=w.filter;String val=a[3];
                switch(choice(v,FILTERS)){
                    case "op" -> f.includeOp=bool(val);
                    case "starter" -> f.includeStarter=bool(val);
                    case "spectator" -> f.includeSpectator=bool(val);
                    case "display" -> f.displayName=bool(val);
                    case "world" -> f.worldOnly=bool(val);
                    case "permission" -> f.permission=permission(val);
                    case "radius" -> f.radius=number(val,0,6e7);
                    case "offline" -> f.offline=choice(val,"keep cancel");
                }
            }
            case "theme","randomcolor" -> {
                w.theme=cmd.equals("theme")?v:"random";
                w.palette.clear();w.colors.remove("sector");
                w.seed=new Random().nextInt(1000000);
            }
            case "palette" -> {
                w.colors.remove("sector");w.palette.clear();
                for(int i=2;i<a.length;i++)w.palette.add(Colors.hex(Colors.rgb(a[i])));
            }
            case "color" -> {
                if(v.equals("all")||v.equals("sectors"))v="sector";
                w.colors.put(choice(v,Colors.PARTS),Colors.hex(Colors.rgb(a[3])));
                if(v.equals("sector"))w.entries.forEach(e->e.color="");
                if(v.equals("text"))w.entries.forEach(e->e.textColor="");
            }
            case "duration" -> m.duration=number(v,1,600);
            case "speed" -> m.speed=number(v,.01,8);
            case "rounds" -> {m.minRounds=integer(v,1,2000);m.maxRounds=integer(a[3],m.minRounds,2000);}
            case "direction" -> m.direction=choice(v,Wheel.DIRECTIONS);
            case "animation" -> m.animation=choice(v,Wheel.CURVES);
            case "timing" -> {
                m.acceleration=number(v,.05,600);m.deceleration=number(a[3],.05,600);
                m.interval=integer(a[4],1,20);m.highlightTicks=integer(a[5],0,12000);
            }
            case "sound" -> m.sound=bool(v);
            case "particle" -> m.particle=bool(v);
            case "cooldown" -> w.cooldown=number(v,0,86400);
            case "broadcast" -> w.announce.broadcast=bool(v);
            case "title" -> w.announce.title=bool(v);
            case "actionbar" -> w.announce.actionbar=bool(v);
            case "bossbar" -> w.announce.bossbar=bool(v);
            case "firework" -> w.announce.firework=bool(v);
            case "range" -> w.announce.range=choice(v,Wheel.RANGES);
            case "radius" -> w.announce.radius=number(v,0,6e7);
            default -> throw new IllegalArgumentException("usage");
        }
    }
    static boolean group(CommandSender sender,WheelManager manager,Wheel w,String[] a) throws Exception {
        String cmd=a[0],sub=a[1].toLowerCase(Locale.ROOT);
        Language lang=manager.cfg.lang();
        if(cmd.equals("exclude")){
            if(sub.equals("list")){require(a.length==3,"usage");lang.tell(sender,"data",w.excluded);return false;}
            require(a.length==4 && a[3].matches("[A-Za-z0-9_-]{1,36}"),"usage");
            w.excluded.removeIf(s->s.equalsIgnoreCase(a[3]));
            if(choice(sub,"add remove").equals("add"))w.excluded.add(a[3]);
            return true;
        }
        if(cmd.equals("reward")){
            require(a.length>=4,"usage");
            var list=a[3].equalsIgnoreCase("@online")?w.onlineRewards:w.entry(a[3]).rewards;
            switch(choice(sub,"add list clear")){
                case "list" -> {require(a.length==4,"usage");lang.tell(sender,"data",list);return false;}
                case "clear" -> {require(a.length==4,"usage");list.clear();}
                case "add" -> {
                    require(a.length>=5,"usage");
                    boolean explicit=a[4].equalsIgnoreCase("player")||a[4].equalsIgnoreCase("console");
                    String prefix=explicit?a[4].toLowerCase(Locale.ROOT):"console";
                    String line=prefix+":"+tail(a,explicit?5:4).replaceFirst("^/","");
                    RewardManager.validate(line);list.add(line);
                }
            }
            return true;
        }
        switch(sub){
            case "list" -> {
                require(a.length<=4,"usage");
                Commands.page(sender,lang,w.entries.stream().map(e->e.id+" · "+e.name+" × "+e.weight+
                        " "+e.color+" "+e.textColor).toList(),Commands.pageNumber(a,3));return false;
            }
            case "export" -> {require(a.length==4,"usage");manager.storage.exportEntries(w,a[3]);lang.tell(sender,"ok",w.id);return false;}
            case "import","clear" -> {
                require(a.length==(sub.equals("import")?4:3),"usage");
                if(w.entries.stream().anyMatch(e->!e.rewards.isEmpty()))Permission.check(sender,"reward");
                if(sub.equals("clear"))w.entries.clear();else w.entries=manager.storage.importEntries(a[3]);
            }
            case "add" -> {
                require(a.length>=4,"usage");
                boolean explicit=a[3].startsWith("--id=");
                String name=label(tail(a,explicit?4:3));
                String key=explicit?id(a[3].substring(5)):name.matches("[a-zA-Z0-9_-]{1,32}")&&!name.equalsIgnoreCase("nearest")?
                        id(name):"e"+(w.entries.size()+1);
                Set<String> keys=new HashSet<>();
                w.entries.forEach(e->keys.add(e.id));
                if(!explicit){
                    String base=key;
                    for(int i=2;keys.contains(key);i++)key=base+"_"+i;
                }
                require(!keys.contains(key),"duplicate");w.entries.add(new Wheel.Entry(key,name));
            }
            case "remove","edit","weight","color","textcolor" -> {
                require(a.length>=4,"usage");Wheel.Entry e=w.entry(a[3]);
                if(!e.rewards.isEmpty() && Set.of("remove","edit","weight").contains(sub))Permission.check(sender,"reward");
                if(!sub.equals("edit"))require(a.length==(sub.equals("remove")?4:5),"usage");
                switch(sub){
                    case "remove" -> w.entries.remove(e);
                    case "edit" -> e.name=label(tail(a,4));
                    case "weight" -> e.weight=number(a[4],Double.MIN_VALUE,Double.MAX_VALUE);
                    case "color" -> e.color=Colors.hex(Colors.rgb(a[4]));
                    case "textcolor" -> e.textColor=Colors.hex(Colors.rgb(a[4]));
                }
            }
            default -> throw new IllegalArgumentException("usage");
        }
        return true;
    }
}
