package com.luckywheel;

import java.io.IOException;
import java.security.SecureRandom;
import java.util.*;
import java.util.logging.Level;
import org.bukkit.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import static com.luckywheel.Checks.*;

final class WheelManager {
    static final class State {
        Wheel w;
        WheelRenderer renderer;
        List<Candidate> entries=List.of();
        Round round;
        final SpinGate gate=new SpinGate();
        double angle;
        String issue="";
        State(Wheel w){this.w=w;}
    }
    private final LuckyWheelPlugin plugin;
    private final SecureRandom random=new SecureRandom();
    final Settings cfg;
    final Storage storage;
    final Map<String,State> wheels=new LinkedHashMap<>();
    final Map<UUID,State> byUuid=new HashMap<>();
    final EntityPool pool;
    final HistoryManager history;
    final BroadcastManager broadcast;
    private final Set<State> active=new LinkedHashSet<>(), pending=new LinkedHashSet<>();
    long tick;
    private long refreshAt=-1,syncAt=-1;
    WheelManager(LuckyWheelPlugin plugin,Settings cfg,Storage storage,List<Wheel> initial){
        this.plugin=plugin;this.cfg=cfg;this.storage=storage;
        pool=new EntityPool(plugin);history=new HistoryManager(storage,plugin.getLogger(),cfg.retention());
        broadcast=new BroadcastManager(cfg.lang());
        for(Wheel w:initial)addState(w);
        pool.sweep();
        for(State state:wheels.values())refresh(state,true);
    }
    State get(String id) {
        State s=wheels.get(Checks.id(id));require(s!=null,"missing");return s;
    }
    private State addState(Wheel w){
        State s=new State(w);
        wheels.put(w.id,s);byUuid.put(w.uuid,s);return s;
    }
    private void persist(Wheel changed,State previous) throws IOException {
        List<Wheel> values=new ArrayList<>();
        for(State s:wheels.values())if(s!=previous)values.add(s.w);
        if(changed!=null)values.add(changed);
        storage.save(values);
    }
    void save() throws IOException {persist(null,null);}
    void commit(Wheel w,State old) throws IOException {
        w.validate();
        require(wheels.get(w.id)==old && (old==null || old.w.uuid.equals(w.uuid)),"duplicate");
        require(old==null || old.gate.phase()!=SpinGate.Phase.SETTLING,"busy");
        require(w.entries.size()<=cfg.budget(),"budget");
        List<Candidate> check=entries(w,null);
        new Geometry(cfg,w,check,partition(check));
        persist(w,old);
        State s=old==null?addState(w):old;
        s.w=w;
        if(!s.gate.busy()){
            s.gate.clearHighlight();active.remove(s);
            if(s.renderer!=null)s.renderer.highlight(-1);
            refresh(s,false);
        }
    }
    void remove(State s) throws IOException {
        require(s.gate.phase()!=SpinGate.Phase.SETTLING,"busy");
        persist(null,s);
        cancel(s,"removed",false);
        discard(s);wheels.remove(s.w.id);byUuid.remove(s.w.uuid);active.remove(s);
    }
    private void discard(State s){
        pending.remove(s);
        if(s.renderer!=null)s.renderer.clear();
        s.renderer=null;
    }
    private List<Candidate> entries(Wheel w,UUID starter){
        List<Candidate> list=new ArrayList<>();
        if(w.mode.equals("online")||w.mode.equals("mixed")){
            var f=w.filter;
            List<Player> users=new ArrayList<>(Bukkit.getOnlinePlayers());
            users.sort(Comparator.comparing(Player::getName,String.CASE_INSENSITIVE_ORDER));
            for(Player p:users){
                if(!p.isOnline() || !f.includeOp && p.isOp() || !f.includeStarter && p.getUniqueId().equals(starter)
                        || !f.includeSpectator && p.getGameMode()==GameMode.SPECTATOR
                        || !f.permission.isBlank() && !p.hasPermission(f.permission))continue;
                if((f.worldOnly||f.radius>0) && !p.getWorld().getUID().equals(w.worldId))continue;
                if(f.radius>0 && p.getLocation().distanceSquared(new Location(p.getWorld(),w.x,w.y,w.z))>f.radius*f.radius)continue;
                if(w.excluded.stream().anyMatch(v->v.equalsIgnoreCase(p.getName())||v.equalsIgnoreCase(p.getUniqueId().toString())))continue;
                String label=f.displayName?net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
                        .plainText().serialize(p.displayName()).replaceAll("[\\p{Cntrl}]",""):p.getName();
                if(label.isBlank())label=p.getName();
                int rgb=Colors.sector(w,list.size());
                list.add(new Candidate("p:"+p.getUniqueId(),Checks.cut(label,128),1,rgb,ink(w,rgb,""),p.getUniqueId(),w.onlineRewards));
            }
        }
        if(!w.mode.equals("online"))for(var e:w.entries){
            int color=e.color.isEmpty()?Colors.sector(w,list.size()):Colors.rgb(e.color);
            list.add(new Candidate(e.id,e.name,w.mode.equals("weighted")?e.weight:1,color,ink(w,color,e.textColor),null,e.rewards));
        }
        return List.copyOf(list);
    }
    private int ink(Wheel w,int rgb,String local){
        if(!local.isEmpty())return Colors.rgb(local);
        return w.colors.containsKey("text")?w.color("text"):Colors.contrast(rgb);
    }
    private Lottery partition(List<Candidate> list){
        return list.isEmpty()?null:new Lottery(list.stream().mapToDouble(Candidate::weight).toArray());
    }
    void refresh(State s,boolean force) {
        if(s.gate.phase()!=SpinGate.Phase.IDLE)return;
        try{
            List<Candidate> data=entries(s.w,null);
            if(force || s.renderer==null || !s.entries.equals(data) || !s.renderer.reuse(s.w))
                render(s,data,partition(data));
        }catch(IllegalArgumentException ex){
            discard(s);
            if(!ex.getMessage().equals(s.issue))plugin.getLogger().warning(s.w.id+": "+ex.getMessage());
            s.issue=ex.getMessage();
        }
    }
    private void render(State s,List<Candidate> data,Lottery lottery){
        WheelRenderer fresh=new WheelRenderer(cfg,pool,s.w,data,lottery,s.angle);
        discard(s);s.renderer=fresh;s.entries=data;s.issue="";sync(s);
    }
    private void sync(State s){
        if(s.renderer==null)return;
        s.renderer.sync();
        if(s.renderer.pending())pending.add(s);else pending.remove(s);
    }
    void onlineChanged(){if(refreshAt<0)refreshAt=tick+cfg.debounce();resync();}
    void resync(){syncAt=tick+1;}
    void spin(State s,CommandSender sender){
        Wheel w=s.w;
        boolean bypass=Permission.has(sender,"bypass.cooldown");
        require(Permission.has(sender,"use") && Permission.has(sender,"spin")
                && (w.spinPermission.isBlank()||sender.hasPermission(w.spinPermission)),"denied");
        s.gate.check(tick,bypass);
        require(!w.hidden,"hidden");require(Bukkit.getWorld(w.worldId)!=null,"bad-world");
        UUID starter=sender instanceof Player p?p.getUniqueId():null;
        var data=entries(w,starter);
        require(!data.isEmpty(),"empty");
        var lottery=partition(data);
        if(s.renderer==null || s.renderer.w!=w || !data.equals(s.entries))render(s,data,lottery);
        else sync(s);
        if(s.renderer.visible()) require(pool.count()-s.renderer.count()+s.renderer.cost()<=cfg.total(),"budget");
        var pick=lottery.plan(random,w.motion,s.angle,w.pointerAngle);
        s.gate.begin(tick,bypass);active.add(s);
        s.renderer.highlight(-1);
        s.round=new Round(w,data,lottery,pick,sender.getName(),starter,s.angle);
        history.write(s.round.log("pending","none",s.angle));
        BroadcastManager.sound(w,Sound.BLOCK_NOTE_BLOCK_PLING,1.2f);
        cfg.lang().tell(sender,"started",w.name);
    }
    void stop(State s){
        require(s.gate.phase()==SpinGate.Phase.SPINNING,"idle");
        Round r=s.round;
        r.animation=r.animation.stop();r.nextFrame=r.animation.age();
    }
    boolean cancel(State s,String reason,boolean rebuild){
        if(!s.gate.cancel())return false;
        Round r=s.round;
        history.write(r.log(reason,"none",s.angle));
        active.remove(s);s.round=null;
        if(rebuild)refresh(s,true);
        return true;
    }
    void reset(State s){
        require(!s.gate.busy(),"busy");s.gate.clearHighlight();active.remove(s);s.angle=0;refresh(s,true);
    }
    void repair(State s){
        require(!s.gate.busy(),"busy");s.gate.clearHighlight();active.remove(s);refresh(s,true);
        if(!s.issue.isEmpty())throw new IllegalArgumentException(s.issue);
    }
    private void animate(State s) {
        if(s.gate.expire(tick)){
            active.remove(s);s.renderer.highlight(-1);refresh(s,false);return;
        }
        Round r=s.round;
        if(r==null || s.gate.phase()!=SpinGate.Phase.SPINNING)return;
        WheelAnimation a=r.animation;
        Wheel w=r.wheel;
        if(r.elapsed==0 && s.renderer.pending() && r.waitTicks++<40)return;
        if(a.age()>=r.nextFrame && a.remaining()>0){
            int span=Math.min(a.remaining(),a.interval(w.motion.interval));
            r.nextFrame=a.age()+span;
            s.renderer.rotate(a.angle(r.nextFrame),span);
        }
        double prev=s.angle;
        a.advance();r.elapsed++;s.angle=a.angle(a.age());
        long crossed=r.lottery.crossings(w.pointerAngle-prev,w.pointerAngle-s.angle);
        if(crossed>0 && s.renderer.visible())BroadcastManager.sound(w,Sound.BLOCK_NOTE_BLOCK_HAT,1.47f);
        if(a.remaining()==0)finish(s,r);
    }
    private void finish(State s,Round r){
        Wheel w=r.wheel;
        r.lottery.verify(r.pick,w.pointerAngle,s.angle);
        s.angle=Checks.norm(s.angle);
        s.renderer.rotate(s.angle,0);
        s.renderer.verifyPointer(r.lottery,r.pick);
        if(w.filter.offline.equals("cancel") && r.winner().player()!=null && Bukkit.getPlayer(r.winner().player())==null){
            cancel(s,"cancelled-offline",true);return;
        }
        if(!s.gate.settle())return;
        String reward="error";
        try {
            s.renderer.highlight(r.pick.index());
            reward=RewardManager.run(r.winner(),r.starterId);
        }finally{
            var log=r.log("completed",reward,s.angle);
            history.write(log);
            s.gate.finish(tick,w.motion.highlightTicks,w.cooldown);
            s.round=null;
            broadcast.announce(w,log,r.winner(),tick);
        }
    }
    void tick(){
        tick++;history.tick();broadcast.tick(tick);
        boolean update=tick==refreshAt;
        if(update)refreshAt=-1;
        boolean scan=tick%20==0 || tick==syncAt;
        if(update||scan)for(State s:wheels.values()){
            if((update || tick%100==0) && (s.w.mode.equals("online")||s.w.mode.equals("mixed")))refresh(s,false);
            if(scan)sync(s);
        }
        if(tick%1_728_000==0)history.schedulePrune(cfg.retention());
        pool.allowance=cfg.perTick();
        for(State s:List.copyOf(pending)){
            if(!pool.allowed(cfg))break;
            if(s.renderer.cost()-s.renderer.count()>cfg.total()-pool.count()){
                if(!s.issue.equals("budget"))plugin.getLogger().warning(s.w.id+": render budget exhausted");
                s.issue="budget";
                continue;
            }
            s.issue="";
            try{s.renderer.pump();if(!s.renderer.pending())pending.remove(s);}
            catch(RuntimeException e){pending.remove(s);plugin.getLogger().log(Level.WARNING,"Render "+s.w.id,e);}
        }
        for(State s:List.copyOf(active)){
            try{animate(s);}
            catch(RuntimeException e){cancel(s,"cancelled-error",true);plugin.getLogger().log(Level.SEVERE,"Draw "+s.w.id,e);}
        }
    }
    void close(String reason){
        for(State s:wheels.values()){cancel(s,reason,false);discard(s);}
        broadcast.clear();history.close();active.clear();pending.clear();
    }
}
