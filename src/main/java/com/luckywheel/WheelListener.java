package com.luckywheel;

import java.util.*;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.*;
import org.bukkit.event.world.*;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.util.RayTraceResult;
import org.joml.Vector3d;

final class WheelListener implements Listener {
    record Pending(Wheel draft,Wheel source,String action) {}
    final Map<UUID,Pending> placing=new HashMap<>();
    final Map<UUID,String> selection=new HashMap<>();
    private final Map<UUID,Long> last=new HashMap<>();
    private final LuckyWheelPlugin plugin;
    WheelListener(LuckyWheelPlugin plugin){this.plugin=plugin;}
    private WheelManager m(){return plugin.manager;}
    void clear(){placing.clear();selection.clear();last.clear();}
    @EventHandler public void join(PlayerJoinEvent event){m().onlineChanged();}
    @EventHandler public void quit(PlayerQuitEvent event){
        UUID id=event.getPlayer().getUniqueId();
        placing.remove(id);selection.remove(id);last.remove(id);m().onlineChanged();
    }
    @EventHandler public void change(PlayerChangedWorldEvent event){m().onlineChanged();}
    @EventHandler public void mode(PlayerGameModeChangeEvent event){m().onlineChanged();}
    @EventHandler public void loaded(WorldLoadEvent event){m().resync();}
    @EventHandler public void loaded(ChunkLoadEvent event){m().resync();}
    @EventHandler public void entities(EntitiesLoadEvent event){m().pool.sweep(event.getEntities());}
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void unload(ChunkUnloadEvent event){
        for(var s:m().wheels.values())if(s.renderer!=null && s.renderer.w.worldId.equals(event.getWorld().getUID()))
            s.renderer.unload(event.getChunk().getX(),event.getChunk().getZ());
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void unload(WorldUnloadEvent event){
        for(var s:m().wheels.values())if(s.renderer!=null && s.renderer.w.worldId.equals(event.getWorld().getUID()))
            s.renderer.clear();
    }
    void begin(Player p,Wheel draft,Wheel source,String action){
        placing.put(p.getUniqueId(),new Pending(draft,source,action));
        m().cfg.lang().tell(p,"placing",draft.id);
    }
    private Wheel project(Pending pending,Player p,Block block,BlockFace clicked) {
        Wheel w=Storage.copy(pending.draft);
        BlockFace face=switch(w.placement){
            case "floor" -> BlockFace.UP;
            case "ceiling" -> BlockFace.DOWN;
            case "wall" -> clicked.getModY()==0?clicked:p.getFacing().getOppositeFace();
            default -> clicked;
        };
        if(w.placement.equals("auto"))w.placement=face==BlockFace.UP?"floor":face==BlockFace.DOWN?"ceiling":"wall";
        w.facing(face.name().toLowerCase(Locale.ROOT));
        if(face.getModY()!=0)w.yaw=Math.round(p.getLocation().getYaw()/90.0)*90;
        w.worldId=block.getWorld().getUID();w.worldName=block.getWorld().getName();
        double offset=.518+w.depth*w.diameter+(w.placement.equals("floating")?1.5:0);
        w.x=block.getX()+.5+face.getModX()*offset;
        w.y=block.getY()+.5+face.getModY()*offset;
        w.z=block.getZ()+.5+face.getModZ()*offset;
        return w;
    }
    void preview(){
        if(!m().cfg.preview())return;
        placing.forEach((id,pending)->{
            Player p=Bukkit.getPlayer(id);
            if(p==null)return;
            RayTraceResult hit=p.rayTraceBlocks(6);
            if(hit==null || hit.getHitBlock()==null || hit.getHitBlockFace()==null)return;
            var w=project(pending,p,hit.getHitBlock(),hit.getHitBlockFace());
            Frame frame=new Frame(w);
            for(int a=0;a<360;a+=15){
                Vector3d point=frame.polar(a,w.radius(),.03);
                if(point.distance(WheelRenderer.vec(p.getLocation()))<=64)
                    p.spawnParticle(Particle.END_ROD,WheelRenderer.loc(p.getWorld(),point),1,0,0,0,0);
            }
        });
    }
    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void click(PlayerInteractEvent e){
        if(e.getAction()!=Action.RIGHT_CLICK_BLOCK || e.getHand()!=EquipmentSlot.HAND || e.getClickedBlock()==null)return;
        Player p=e.getPlayer();
        Pending pending=placing.get(p.getUniqueId());
        if(pending==null){
            for(var s:m().wheels.values())if(valid(p,s)){e.setCancelled(true);trigger(p,s);break;}
            return;
        }
        e.setCancelled(true);
        try{
            Permission.check(p,pending.action);
            Wheel w=project(pending,p,e.getClickedBlock(),e.getBlockFace());
            WheelManager.State old=null;
            if(pending.source!=null){
                old=m().get(pending.source.id);
                Checks.require(old.w==pending.source,"stale");
            }
            w.validate();m().commit(w,old);
            placing.remove(p.getUniqueId());selection.put(p.getUniqueId(),w.id);
            m().cfg.lang().tell(p,"placed",w.id);
            if(w.diameter>m().cfg.distance())m().cfg.lang().tell(p,"large");
        }catch(Exception ex){Commands.error(plugin,p,ex);}
    }
    private boolean valid(Player p,WheelManager.State s){
        if(s==null || s.renderer==null || !s.renderer.visible() || p.getGameMode()==GameMode.SPECTATOR)return false;
        Wheel w=s.renderer.w;
        if(!w.worldId.equals(p.getWorld().getUID()) || w.hidden)return false;
        Location eye=p.getEyeLocation();
        var attr=p.getAttribute(Attribute.ENTITY_INTERACTION_RANGE);
        double reach=Math.min(m().cfg.reach(),attr==null?3:attr.getValue());
        var ray=eye.getDirection().normalize();
        double t=s.renderer.frame.hit(WheelRenderer.vec(eye),new Vector3d(ray.getX(),ray.getY(),ray.getZ()),w.radius(),reach);
        return t>=0 && p.getWorld().rayTraceBlocks(eye,ray,Math.max(.001,t-.002),FluidCollisionMode.NEVER,true)==null;
    }
    private void trigger(Player p,WheelManager.State s){
        long now=m().tick;
        Long prev=last.put(p.getUniqueId(),now);
        if(prev!=null && prev==now)return;
        try{m().spin(s,p);}catch(Exception ex){Commands.error(plugin,p,ex);}
    }
    private void entityClick(PlayerInteractEntityEvent e){
        UUID wheel=m().pool.lookup(e.getRightClicked());
        if(wheel==null)return;
        e.setCancelled(true);
        if(e.getHand()!=EquipmentSlot.HAND || !(e.getRightClicked() instanceof Interaction))return;
        var s=m().byUuid.get(wheel);
        if(valid(e.getPlayer(),s))trigger(e.getPlayer(),s);
    }
    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void at(PlayerInteractAtEntityEvent e){entityClick(e);}
    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void clickEntity(PlayerInteractEntityEvent e){entityClick(e);}
}
