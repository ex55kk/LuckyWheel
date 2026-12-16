package com.luckywheel;

import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3f;

final class WheelTransformation {
    // Default-font one-space background: x=[-2,3], y=[0,10] in 0.025 block units.
    // Correct the half-pixel horizontal offset before rotating around the common pivot.
    static Transformation of(Frame frame,Wheel w,Geometry.Part p,Vector3d anchor,double rotation) {
        return of(frame,w,p,anchor,rotation,rotation);
    }
    static Transformation of(Frame frame,Wheel w,Geometry.Part p,Vector3d anchor,double rotation,double restingAngle) {
        float r=(float)w.radius();
        // Compose in double precision to avoid loss of the small cosine near a half-turn.
        Quaterniond orientation=new Quaterniond(frame.rotation).rotateZ(-Math.toRadians(
                Checks.norm(p.angle()+(p.moving()?rotation:0))));
        Vector3f scale;
        double x=p.x(),y=p.y();
        if(p.type().equals("back")){
            x-=p.width()/2;y-=p.height()/2;
            scale=new Vector3f((float)p.width(),(float)p.height(),(float)(2*w.depth));
        }else if(p.text()!=null){
            // Keep labels on the lower half readable at rest. During a spin keep the
            // same local orientation until the final keyframe to avoid half-turn jumps.
            if(p.type().equals("label") && Math.cos(Math.toRadians(restingAngle+p.angle()))<0){
                y+=p.height()*.9;
                orientation.rotateZ(Math.PI);
                y=-y;
            }
            x-=p.height()*.1;
            scale=new Vector3f((float)(4*p.height()));
        }else{
            x-=p.width()*.1;
            scale=new Vector3f((float)(8*p.width()),(float)(4*p.height()),1);
        }
        Vector3d local=orientation.transform(new Vector3d(x,y,p.z()).mul(w.radius()));
        Vector3f translation=new Vector3f(local.add(frame.center).sub(anchor));
        Quaternionf q=new Quaternionf(orientation.rotateX(p.tilt()));
        return new Transformation(translation,q,scale.mul(r),new Quaternionf());
    }
}
