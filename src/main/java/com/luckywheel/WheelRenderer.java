package com.luckywheel;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.joml.Vector3d;

final class WheelRenderer {
    private final Settings cfg;
    private final EntityPool pool;
    Wheel w;
    final Frame frame;
    private final Geometry geometry;
    private final Map<Integer,Display> panels=new HashMap<>();
    private final Map<HitGrid.Box,Interaction> hits=new LinkedHashMap<>();
    private final List<HitGrid.Box> wanted=new ArrayList<>();
    private Vector3d anchor;
    private World world;
    private double angle,restingAngle;
    private int highlight=-1;
    private int cursor;
    private boolean pending;
    WheelRenderer(Settings cfg,EntityPool pool,Wheel w,List<Candidate> entries,Lottery partition,double angle){
        this.cfg=cfg;this.pool=pool;this.w=w;frame=new Frame(w);
        geometry=new Geometry(cfg,w,entries,partition);
        this.angle=angle;this.restingAngle=angle;
    }
    boolean reuse(Wheel next){
        if(w==next)return true;
        if(w.x!=next.x || w.y!=next.y || w.z!=next.z || w.yaw!=next.yaw || w.pitch!=next.pitch || w.roll!=next.roll
            || w.diameter!=next.diameter || w.depth!=next.depth || w.pointerAngle!=next.pointerAngle
            || w.textSize!=next.textSize || w.pointerSize!=next.pointerSize || w.borderWidth!=next.borderWidth
            || w.heading!=next.heading || w.hint!=next.hint || w.hidden!=next.hidden || !w.colors.equals(next.colors)
            || !w.name.equals(next.name) || !w.worldId.equals(next.worldId))return false;
        w=next;return true;
    }
    static Location loc(World world,Vector3d v){return new Location(world,v.x,v.y,v.z);}
    static Vector3d vec(Location l){return new Vector3d(l.getX(),l.getY(),l.getZ());}
    static boolean loaded(World world,Vector3d p){
        return world.isChunkLoaded(((int)Math.floor(p.x))>>4,((int)Math.floor(p.z))>>4);
    }
    int count(){return panels.size()+hits.size();}
    int cost(){return geometry.parts.size()+wanted.size();}
    boolean visible(){return anchor!=null;}
    boolean pending(){return pending;}
    void sync() {
        World current=Bukkit.getWorld(w.worldId);
        if(current==null || w.hidden){clear();return;}
        List<Vector3d> near=new ArrayList<>();
        for(Player p:current.getPlayers()){
            Vector3d eye=vec(p.getEyeLocation());
            Vector3d rel=new Vector3d(eye).sub(frame.center);
            double plane=rel.dot(frame.normal);
            double radial=Math.hypot(rel.dot(frame.up),rel.dot(frame.right));
            if(Math.hypot(plane,Math.max(0,radial-w.radius()))<=cfg.distance())near.add(eye);
        }
        if(near.isEmpty()){clear();return;}
        // All animated panels share a pivot. A remote, unloaded pivot is offset from
        // a loaded viewer chunk for oversized wheels. Never teleport into cold chunks.
        Vector3d next=frame.center;
        boolean centerLoaded=loaded(current,next);
        if(!centerLoaded || w.radius()>cfg.distance()){
            if(w.radius()<=8 && !centerLoaded){clear();return;}
            next=anchor!=null && loaded(current,anchor) && near.stream().anyMatch(v->v.distance(anchor)<32)
                    ? anchor : near.getFirst();
        }
        if(world!=current || !next.equals(anchor)){
            clear();world=current;anchor=next;
        }
        panels.entrySet().removeIf(e->{
            if(e.getValue().isValid())return false;
            pool.remove(e.getValue());return true;
        });
        wanted.clear();
        for(var b:HitGrid.boxes(frame,w.radius(),geometry.hitBudget,near)){
            if(loaded(current,b.base()) && b.base().y>=current.getMinHeight()-8 && b.base().y<=current.getMaxHeight()+8)wanted.add(b);
        }
        Set<HitGrid.Box> keep=new HashSet<>(wanted);
        hits.entrySet().removeIf(e->{
            if(keep.contains(e.getKey()) && e.getValue().isValid())return false;
            pool.remove(e.getValue());return true;
        });
        pending=count()<cost();cursor=0;
    }
    void pump(){
        if(!pending || anchor==null || !pool.allowed(cfg))return;
        if(!loaded(world,anchor)){clear();return;}
        while(cursor<geometry.parts.size() && pool.allowed(cfg)){
            int index=cursor++;
            if(panels.containsKey(index))continue;
            var part=geometry.parts.get(index);
            Location l=loc(world,anchor);
            Display d;
            if(part.type().equals("back")){
                d=world.spawn(l,BlockDisplay.class,e->{
                    setup(e,part,index);e.setBlock(Material.BLACK_CONCRETE.createBlockData());
                });
            }else{
                d=world.spawn(l,TextDisplay.class,e->{
                    setup(e,part,index);
                    e.setLineWidth(4096);e.setDefaultBackground(false);
                    e.setAlignment(TextDisplay.TextAlignment.CENTER);
                    e.setSeeThrough(false);e.setShadowed(false);
                    e.setTextOpacity((byte)255);
                    if(part.text()==null)e.text(net.kyori.adventure.text.Component.space());
                    else text(e,part,part.rgb());
                    tint(e,part);
                });
            }
            pool.add(d,w);panels.put(index,d);
        }
        int i=0;
        for(var box:wanted){
            if(!pool.allowed(cfg))break;
            int index=geometry.parts.size()+i++;
            if(hits.containsKey(box)||!loaded(world,box.base()))continue;
            Interaction e=world.spawn(loc(world,box.base()),Interaction.class,in->{
                pool.tag(in,w,"hit",index);
                in.setInteractionWidth(box.width());in.setInteractionHeight(box.height());in.setResponsive(true);
            });
            hits.put(box,e);pool.add(e,w);
        }
        pending=count()<cost();
    }
    private void setup(Display d,Geometry.Part p,int index) {
        pool.tag(d,w,p.type(),index);
        d.setBillboard(Display.Billboard.FIXED);
        d.setBrightness(new Display.Brightness(15,15));
        d.setViewRange((float)(cfg.distance()/64));
        d.setShadowRadius(0);d.setDisplayWidth(0);d.setDisplayHeight(0);
        d.setTransformation(WheelTransformation.of(frame,w,p,anchor,angle,restingAngle));
    }
    private static void text(TextDisplay display,Geometry.Part p,int rgb){
        display.text(net.kyori.adventure.text.Component.text(p.text(),net.kyori.adventure.text.format.TextColor.color(rgb)));
    }
    private void tint(TextDisplay e,Geometry.Part part){
        boolean selected=highlight>=0 && part.index()==highlight && part.type().equals("face");
        int rgb=selected?w.color("highlight"):part.rgb();
        e.setBackgroundColor(Color.fromARGB(part.text()==null?0xff000000|rgb:0));
        e.setGlowing(selected && w.glow);
        if(highlight>=0 && part.type().equals("label") && part.index()==highlight)
            text(e,part,Colors.contrast(w.color("highlight")));
        else if(part.type().equals("label"))text(e,part,part.rgb());
    }
    void highlight(int index) {
        if(highlight==index)return;
        int old=highlight;highlight=index;
        panels.forEach((i,d)->{
            var part=geometry.parts.get(i);
            if(part.index()>=0 && (part.index()==index || part.index()==old) && d instanceof TextDisplay t)tint(t,part);
        });
    }
    void rotate(double rotation,int ticks){
        angle=Checks.norm(rotation);
        if(ticks==0)restingAngle=angle;
        panels.forEach((i,d)->{
            var part=geometry.parts.get(i);
            if(!part.moving() || !d.isValid())return;
            d.setInterpolationDuration(ticks);
            d.setTransformation(WheelTransformation.of(frame,w,part,anchor,angle,restingAngle));
            d.setInterpolationDelay(0);
        });
    }
    // Read back the server transformations, including the actual fixed pointer. No
    // viewer means no entities, in which case the independent logical check still runs.
    void verifyPointer(Lottery lottery,Lottery.Pick pick){
        Double pointer=null,rotation=null;
        for(var entry:panels.entrySet()){
            Geometry.Part part=geometry.parts.get(entry.getKey());
            if(!entry.getValue().isValid())continue;
            boolean arrow=part.type().equals("pointer");
            if(!arrow && !(part.type().equals("face") && part.index()==pick.index()))continue;
            var q=entry.getValue().getTransformation().getLeftRotation();
            var axis=new Vector3d(q.transform(new org.joml.Vector3f(0,1,0)));
            double theta=Math.toDegrees(Math.atan2(axis.dot(frame.right),axis.dot(frame.up)));
            if(arrow)pointer=theta;else rotation=theta-part.angle();
            if(pointer!=null && rotation!=null){lottery.verify(pick,pointer,rotation);return;}
        }
    }
    void unload(int x,int z) {
        if(anchor==null)return;
        if(((int)Math.floor(anchor.x)>>4)==x && ((int)Math.floor(anchor.z)>>4)==z){clear();return;}
        hits.entrySet().removeIf(e->{
            var p=e.getKey().base();
            if(((int)Math.floor(p.x)>>4)!=x || ((int)Math.floor(p.z)>>4)!=z)return false;
            pool.remove(e.getValue());return true;
        });
    }
    void clear(){
        panels.values().forEach(pool::remove);hits.values().forEach(pool::remove);
        panels.clear();hits.clear();wanted.clear();cursor=0;anchor=null;world=null;pending=false;
    }
}
