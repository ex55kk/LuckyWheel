package com.luckywheel;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.logging.Level;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import static com.luckywheel.Checks.*;

final class Commands implements TabExecutor {
    private final LuckyWheelPlugin plugin;
    private final List<String> usage,english;
    private final Set<String> names=new LinkedHashSet<>();
    private static final Set<String> GROUPS=Set.of("entry","exclude","reward");
    Commands(LuckyWheelPlugin plugin) throws IOException {
        this.plugin=plugin;
        usage=syntax("commands.txt");english=syntax("commands-en.txt");
        usage.forEach(line->names.add(line.split(" ")[0]));
    }
    private List<String> syntax(String file) throws IOException {
        try(var in=new BufferedReader(new InputStreamReader(Objects.requireNonNull(plugin.getResource(file)),StandardCharsets.UTF_8))){
            return in.lines().filter(l->!l.isBlank()).toList();
        }
    }
    static void error(LuckyWheelPlugin plugin,CommandSender sender,Exception ex){
        if(ex instanceof IllegalArgumentException && ex.getMessage()!=null && ex.getMessage().matches("[a-z-]+")){
            plugin.manager.cfg.lang().tell(sender,ex.getMessage());
        }else{
            plugin.manager.cfg.lang().tell(sender,"failure");
            plugin.getLogger().log(Level.WARNING,"Command rejected",ex);
        }
    }
    private WheelManager m(){return plugin.manager;}
    private static Player player(CommandSender sender){
        require(sender instanceof Player,"player-only");return (Player)sender;
    }
    static int pageNumber(String[] a,int i){return a.length<=i?1:integer(a[i],1,1000000);}
    static void page(CommandSender sender,Language lang,List<String> rows,int n){
        int total=Math.max(1,(rows.size()+7)/8);
        if(n>total){lang.tell(sender,"bad-number");return;}
        lang.tell(sender,"page",n+"/"+total+" · "+rows.size());
        for(int i=(n-1)*8;i<Math.min(rows.size(),n*8);i++)sender.sendMessage("§7"+rows.get(i));
    }
    @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args){
        try{execute(sender,args.length==0?new String[]{"help"}:args.clone());}
        catch(Exception ex){error(plugin,sender,ex);}
        return true;
    }
    private String key(CommandSender sender,String word){
        if(!word.equals("@"))return id(word);
        String selected=plugin.listener.selection.get(player(sender).getUniqueId());
        require(selected!=null,"missing");return selected;
    }
    private void create(CommandSender sender,String[] a){
        require(a.length>=2 && a.length<=4,"usage");
        Player p=player(sender);
        Wheel w=Storage.copy(m().cfg.defaults());
        w.id=id(a[1]);w.name=w.id;w.uuid=UUID.randomUUID();w.created=System.currentTimeMillis();w.creator=p.getUniqueId().toString();
        require(!m().wheels.containsKey(w.id),"duplicate");
        if(a.length>2){
            if(a.length==3 && Character.isDigit(a[2].charAt(0)))w.diameter=size(a[2],false);
            else w.placement=choice(a[2],Wheel.PLACEMENTS);
        }
        if(a.length==4)w.diameter=size(a[3],false);
        require(w.diameter*.8<20000000,"world-limit");
        plugin.listener.begin(p,w,null,"create");
    }
    private void execute(CommandSender sender,String[] a) throws Exception {
        Language lang=m().cfg.lang();
        String cmd=a[0]=a[0].toLowerCase(Locale.ROOT);
        require(names.contains(cmd),"usage");
        Permission.check(sender,cmd);
        if(Set.of("list","cancel","save","reload","version","cleanup").contains(cmd))require(a.length==1,"usage");
        switch(cmd){
            case "help" -> {
                require(a.length<=2,"usage");
                page(sender,lang,(lang.english?english:usage).stream().filter(u->Permission.has(sender,Permission.node(u.split(" ")[0])))
                        .map(u->"/lw "+u).toList(),pageNumber(a,1));return;
            }
            case "list" -> {lang.tell(sender,"data",String.join(", ",m().wheels.keySet()));return;}
            case "version" -> {lang.tell(sender,"data","LuckyWheel 1.0.0 · "+Bukkit.getName()+" "+Bukkit.getBukkitVersion()+" · Java "+Runtime.version().feature());return;}
            case "save" -> {m().save();lang.tell(sender,"ok",cmd);return;}
            case "reload" -> {plugin.loadData();m().cfg.lang().tell(sender,"ok",cmd);return;}
            case "cleanup" -> {lang.tell(sender,"cleaned",m().pool.sweep());return;}
            case "cancel" -> {plugin.listener.placing.remove(player(sender).getUniqueId());lang.tell(sender,"ok",cmd);return;}
            case "create" -> {create(sender,a);return;}
        }
        int pos=GROUPS.contains(cmd)?2:1;
        require(a.length>pos,"usage");
        if(cmd.equals("select") && a[1].equalsIgnoreCase("nearest")){
            Player p=player(sender);
            var eye=WheelRenderer.vec(p.getLocation());
            a[1]=m().wheels.values().stream().filter(s->s.w.worldId.equals(p.getWorld().getUID()))
                    .min(Comparator.comparingDouble(s->new Frame(s.w).center.distanceSquared(eye)))
                    .orElseThrow(()->new IllegalArgumentException("missing")).w.id;
        }
        String id=key(sender,a[pos]);
        if(cmd.equals("history")||cmd.equals("stats")){
            require(a.length<=3,"usage");
            int page=pageNumber(a,2);
            m().history.query(id,rows->history(sender,lang,rows,page,cmd.equals("stats")));return;
        }
        var s=m().get(id);
        Wheel w=s.w;
        if(Set.of("remove","info","move","select","tp","spin","stop","cancelspin","reset","refresh","debug","repair").contains(cmd))
            require(a.length==2,"usage");
        switch(cmd){
            case "remove" -> m().remove(s);
            case "select" -> plugin.listener.selection.put(player(sender).getUniqueId(),id);
            case "move" -> {plugin.listener.begin(player(sender),Storage.copy(w),w,"move");return;}
            case "clone" -> {
                require(a.length==3,"usage");
                if(!w.onlineRewards.isEmpty() || w.entries.stream().anyMatch(e->!e.rewards.isEmpty()))Permission.check(sender,"reward");
                Wheel c=Storage.copy(w);Player p=player(sender);
                c.id=id(a[2]);require(!m().wheels.containsKey(c.id),"duplicate");
                c.uuid=UUID.randomUUID();c.created=System.currentTimeMillis();c.creator=p.getUniqueId().toString();
                c.name=c.id;plugin.listener.begin(p,c,null,"clone");return;
            }
            case "tp" -> {teleport(player(sender),w,lang);return;}
            case "spin" -> {m().spin(s,sender);return;}
            case "stop" -> m().stop(s);
            case "cancelspin" -> require(m().cancel(s,"cancelled",true),"idle");
            case "reset" -> m().reset(s);
            case "repair","refresh" -> m().repair(s);
            case "debug","info" -> {
                lang.tell(sender,"summary",w.id+" · "+w.name+" · "+w.mode+" · "+w.diameter+"b · "+s.entries.size()+" · "+s.gate.phase());
                lang.tell(sender,"diagnostic",((s.renderer==null)?0:s.renderer.count())+"/"+m().cfg.budget()+
                        " · "+m().pool.count()+"/"+m().cfg.total()+" · "+BroadcastManager.fmt(Checks.norm(s.angle))+"° · "+s.issue);
                if(cmd.equals("info")){
                    Wheel c=Storage.copy(w);c.entries.forEach(e->e.rewards.clear());
                    var json=Storage.JSON.toJsonTree(c).getAsJsonObject();
                    json.remove("entries");json.remove("onlineRewards");
                    json.entrySet().forEach(e->sender.sendMessage("§7"+e.getKey()+" §f"+e.getValue()));
                    lang.tell(sender,"data","/lw entry list "+w.id);
                }
                return;
            }
            default -> {
                Wheel c=Storage.copy(w);
                if(GROUPS.contains(cmd)){if(!WheelEdits.group(sender,m(),c,a))return;}
                else WheelEdits.edit(c,a);
                m().commit(c,s);
                if(c.diameter>m().cfg.distance())lang.tell(sender,"large");
                if(s.gate.busy())lang.tell(sender,"deferred");
                if(cmd.equals("entry")&&a[1].equalsIgnoreCase("add"))lang.tell(sender,"added",c.entries.getLast().id);
            }
        }
        lang.tell(sender,"ok",id);
    }
    private void history(CommandSender sender,Language lang,List<HistoryManager.Log> logs,int n,boolean stats){
        if(stats){
            Map<String,Integer> counts=new LinkedHashMap<>();
            Map<String,String> labels=new HashMap<>();
            int done=0;
            for(var row:logs)if(row.status().equals("completed")){
                done++;counts.merge(row.winnerId(),1,Integer::sum);labels.putIfAbsent(row.winnerId(),row.winner());
            }
            lang.tell(sender,"total",done);
            page(sender,lang,counts.entrySet().stream().map(e->{
                String name=labels.get(e.getKey());
                return name+" ["+e.getKey()+"] × "+e.getValue();}).toList(),n);
        }else page(sender,lang,logs.stream().map(l->BroadcastManager.time(l.time())+" · "+l.starter()+" · "+l.status()+" · "+
                (l.status().equals("completed")?l.winner()+" "+BroadcastManager.fmt(l.probability())+"%":"—")+" · "+l.reward()).toList(),n);
    }
    private void teleport(Player p,Wheel w,Language lang) {
        World world=Bukkit.getWorld(w.worldId);require(world!=null,"bad-world");
        var frame=new Frame(w);
        var front=frame.point(0,0,2.1);
        Location target=WheelRenderer.loc(world,front);
        world.getChunkAtAsync(target).thenAccept(chunk->{
            if(!p.isOnline()||!plugin.isEnabled())return;
            for(int r=0;r<=5;r++)for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++){
                if(Math.max(Math.abs(dx),Math.abs(dz))!=r)continue;
                for(int k=0;k<33;k++){
                    int y=target.getBlockY()+(k%2==0?k/2:-(k+1)/2);
                    Location l=new Location(world,target.getBlockX()+dx+.5,y,target.getBlockZ()+dz+.5);
                    if(y<world.getMinHeight()+1||y>world.getMaxHeight()-2||!world.getWorldBorder().isInside(l)||
                            !world.isChunkLoaded(l.getBlockX()>>4,l.getBlockZ()>>4))continue;
                    var b=l.getBlock();var floor=b.getRelative(0,-1,0).getType();
                    if(!floor.isOccluding()||floor==Material.MAGMA_BLOCK||!b.isEmpty()||!b.getRelative(0,1,0).isEmpty())continue;
                    var direction=WheelRenderer.loc(world,frame.center).toVector().subtract(l.toVector()).setY(w.y-y-1.62);
                    if(direction.lengthSquared()>0)l.setDirection(direction);
                    p.teleportAsync(l);return;
                }
            }
            lang.tell(p,"unsafe");
        });
    }
    @Override public List<String> onTabComplete(CommandSender sender,Command command,String alias,String[] args){
        if(args.length==0)return List.of();
        String cmd=args[0].toLowerCase(Locale.ROOT);
        Collection<String> choices;
        if(args.length==1)choices=names.stream().filter(k->Permission.has(sender,Permission.node(k))).toList();
        else if(!names.contains(cmd)||!Permission.has(sender,Permission.node(cmd)))return List.of();
        else if(args.length==2 && GROUPS.contains(cmd))choices=usage.stream().filter(u->u.startsWith(cmd+" ")).map(u->u.split(" ")[1]).toList();
        else if(args.length==(GROUPS.contains(cmd)?3:2) && !Set.of("help","version","save","reload","cleanup","list","cancel","create").contains(cmd)){
            choices=new ArrayList<>(m().wheels.keySet());
            if(cmd.equals("select"))choices.add("nearest");
            if(sender instanceof Player p && plugin.listener.selection.containsKey(p.getUniqueId()))choices.add("@");
        }else choices=options(sender,cmd,args);
        String prefix=args[args.length-1].toLowerCase(Locale.ROOT);
        return choices.stream().filter(s->s.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
    }
    private Collection<String> options(CommandSender sender,String cmd,String[] a) {
        int n=a.length;
        if(cmd.equals("help") || Set.of("history","stats").contains(cmd))return List.of("1","2","3");
        if(cmd.equals("create") && n==2)return List.of("lottery");
        if(cmd.equals("create") && n==4 || cmd.equals("size")||cmd.equals("thickness"))return List.of("1px","16px","128px","10b");
        if(cmd.equals("theme"))return Colors.THEMES.keySet();
        if(cmd.equals("palette")||cmd.equals("color")&&n==4||cmd.equals("entry")&&n==5&&a[1].endsWith("color"))return Colors.NAMES.keySet();
        if(n==4 && GROUPS.contains(cmd)){
            try{
                Wheel w=m().get(key(sender,a[2])).w;
                if(cmd.equals("exclude"))return a[1].equals("remove")?w.excluded:Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
                if(cmd.equals("entry")&&Set.of("import","export").contains(a[1]))return List.of("entries.yml");
                if(cmd.equals("entry")&&a[1].equals("add"))return List.of("--id=diamond");
                List<String> ids=new ArrayList<>(w.entries.stream().map(e->e.id).toList());
                if(cmd.equals("reward"))ids.add("@online");
                return ids;
            }catch(IllegalArgumentException e){return List.of();}
        }
        if(cmd.equals("reward")&&n==5)return List.of("console","player");
        if(cmd.equals("reward")&&n==6&&a[1].equals("add"))return List.of("give","say");
        if(cmd.equals("filter")&&n==4)return switch(a[2]){
            case "offline" -> List.of("keep","cancel");
            case "radius" -> List.of("0","32");
            case "permission" -> List.of("-","luckywheel.spin");
            default -> List.of("true","false");
        };
        if(cmd.equals("entry")&&a[1].equals("weight")&&n==5)return List.of("1","2","5");
        if(cmd.equals("rounds")&&n==4)return List.of("7","10");
        if(cmd.equals("timing")&&n<=6)return List.of(List.of("1.2","3.5","2","60").get(n-3));
        if((cmd.equals("position")||cmd.equals("offset")||cmd.equals("rotate"))&&n<=5){
            if(cmd.equals("position")&&sender instanceof Player p){
                var l=p.getLocation();return List.of(BroadcastManager.fmt(new double[]{l.getX(),l.getY(),l.getZ()}[n-3]));
            }
            return cmd.equals("rotate")?List.of("0","90","180","270"):List.of("0","1","-1");
        }
        if(n!=3)return List.of();
        String values=switch(cmd){
            case "create","placement" -> Wheel.PLACEMENTS;
            case "mode" -> Wheel.MODES;
            case "direction" -> Wheel.DIRECTIONS;
            case "animation" -> Wheel.CURVES;
            case "range" -> Wheel.RANGES;
            case "color" -> Colors.PARTS;
            case "filter" -> WheelEdits.FILTERS;
            case "facing" -> "north south east west up down";
            case "duration" -> "8 10";
            case "clone" -> a[1]+"_copy";
            case "rename" -> a[1];
            case "permission" -> "- luckywheel.spin";
            case "cooldown" -> "0 3";
            case "pointerangle" -> "0 90 180 270";
            case "pointersize","textsize" -> "0.75 1 1.25";
            case "borderwidth" -> "0.043";
            case "radius" -> "16 32 48";
            case "rounds" -> "4";
            case "speed" -> "2";
            default -> Arrays.asList(WheelEdits.TOGGLES.split(" ")).contains(cmd)?"true false":"";
        };
        return values.isEmpty()?List.of():Arrays.asList(values.split(" "));
    }
}
