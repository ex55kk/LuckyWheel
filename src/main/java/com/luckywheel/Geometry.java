package com.luckywheel;

import java.util.*;
import static java.lang.Math.*;

/** All lengths in radius units. +Y is twelve o'clock. Panels are anchored at bottom centre. */
final class Geometry {
    record Part(String type,int index,int rgb,String text,boolean moving,double angle,
                double x,double y,double z,double width,double height,double tilt) {}
    final List<Part> parts=new ArrayList<>();
    final int hitBudget;
    private final double lift;
    private final Wheel w;
    private void panel(String type,int i,int color,boolean moving,double angle,double x,double y,double z,double width,double h,double tilt) {
        parts.add(new Part(type,i,color,null,moving,angle,x,y,z,width,h,tilt));
    }
    private void label(String type,int i,int color,String text,boolean moving,double angle,double y,double size) {
        parts.add(new Part(type,i,color,text,moving,angle,0,y-size*.45,lift*1.65,size,size,0));
    }
    Geometry(Settings cfg, Wheel w,List<Candidate> entries,Lottery sectors) {
        this.w=w;
        lift=min(.047,.45/w.radius());
        int n=entries.size(),budget=cfg.budget();
        int quality=switch(cfg.quality()){
            case "low"->24; case "medium"->42; case "high"->72; case "ultra"->112;
            default-> w.diameter>64?36:w.diameter>=6?64:w.diameter>=2?44:28;
        };
        int reserve=min(64,max(4,budget/6));
        int available=budget-reserve;
        // Never cut the candidate list. First simplify trim, then dividers and captions.
        int trim=available-n>100 ? min(quality,48):available-n>48 ? 20:12;
        int sides=w.depth>0 && available-n>65 ? trim/2:0;
        int header=(w.heading?1:0)+(w.hint?1:0);
        int fixed=trim+sides+header+10;
        int room=available-fixed;
        int segments=min(quality,room-max(1,n));
        Checks.require(segments>=12,"budget");
        if(n==0) {
            face(-1,0,360,segments,0x495575);
            label("empty",-1,0xffffff,cfg.lang().get("empty-label"),false,0,.34,.105);
        } else {
            for(int i=0;i<n;i++) {
                int steps=max(1,(int)ceil(segments*sectors.width(i)/360));
                face(i,sectors.start(i),sectors.width(i),steps,entries.get(i).color());
            }
            int spare=room-parts.size();
            boolean dividers=n<=spare && n>1;
            if(dividers)spare-=n;
            int stride=spare>0?(int)ceil((double)n/spare):Integer.MAX_VALUE;
            for(int i=0;i<n;i++) {
                double start=sectors.start(i),span=sectors.width(i);
                if(dividers) {
                    double adjacent=min(span,sectors.width((i+n-1)%n));
                    panel("separator",i,w.color("separator"),true,start,0,0,lift*1.21,
                            min(.009,toRadians(adjacent)*.055),.993,0);
                }
                if(spare<=0 || i%stride!=0)continue;
                Candidate e=entries.get(i);
                String text=Checks.cut(e.name(),min(cfg.maxLabel(),max(3,(int)(540.0/n))));
                double length=text.codePoints().mapToDouble(c->c<128?.65:1).sum();
                double fit=min(.76,.96*sin(toRadians(min(90,span*.45))));
                double h=min(.132*w.textSize,fit/max(1,length));
                label("label",i,e.ink(),text,true,start+span/2,.605,h);
            }
        }
        // The rim and its charcoal, block-material backing remain fixed.
        double arc=360.0/trim, outer=cos(PI/trim);
        for(int i=0;i<trim;i++)
            panel("border",-1,w.color("border"),false,i*arc,0,outer-w.borderWidth,lift*(1.30+.001*i),
                    2.01*sin(PI/trim),w.borderWidth+.004,0);
        for(int i=0;i<sides;i++) {
            double half=PI/sides;
            panel("back",-1,0,false,i*180.0/sides,0,0,-2*w.depth,1.99*sin(half),1.99*cos(half),0);
        }
        for(int i=0;i<6;i++) {
            double r=i==5?.089:.135;
            double a=i==5?PI/4:PI/5;
            panel("hub",-1,w.color(i==5?"hub":"border"),false,i*36,0,-r*cos(a),lift*(1.9+i*.02),
                    2*r*sin(a),2*r*cos(a),0);
        }
        double k=w.pointerSize;
        for(int i=0;i<4;i++)
            panel("pointer",-1,w.color("pointer"),false,w.pointerAngle,0,1+(-.135+i*.05)*k,lift*(2.3+i*.02),
                    (.047+.046*i)*k,.052*k,0);
        if(w.heading)label("heading",-1,0xffebad,Checks.cut(w.name,26),false,0,1.26,min(.16,2.0/w.name.length())*w.textSize);
        if(w.hint)label("hint",-1,0xffffff,cfg.lang().get("hint"),false,0,-1.16,.084*w.textSize);
        hitBudget=min(100,budget-parts.size());
        Checks.require(hitBudget>0,"budget");
    }
    private void face(int sector,double start,double span,int steps,int color) {
        // A strip's depth is lift * dot(point, radial) / cos(halfStep).
        // Neighbours intersect on their exact shared ray even when step sizes differ.
        double step=span/steps;
        double height=cos(toRadians(step/2)),width=2.004*sin(toRadians(step/2));
        for(int j=0;j<steps;j++)
            panel("face",sector,color,true,start+(j+.5)*step,0,0,0,width,hypot(height,lift),atan2(lift,height));
    }
}
