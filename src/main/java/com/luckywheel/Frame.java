package com.luckywheel;

import org.joml.Quaterniond;
import org.joml.Vector3d;

/** Right-handed frame. Minecraft yaw 0 faces south, positive pitch looks down. */
final class Frame {
    final Vector3d center,right,up,normal;
    final Quaterniond rotation;
    Frame(Wheel w) {
        center=new Vector3d(w.x,w.y,w.z);
        var q=new org.joml.Quaterniond().rotateY(-Math.toRadians(Checks.norm(w.yaw)))
                .rotateX(Math.toRadians(Checks.norm(w.pitch))).rotateZ(-Math.toRadians(Checks.norm(w.roll)));
        right=q.transform(new Vector3d(1,0,0));
        up=q.transform(new Vector3d(0,1,0));
        normal=q.transform(new Vector3d(0,0,1));
        rotation=q;
    }
    Vector3d point(double x,double y,double z) {
        return new Vector3d(center).fma(x,right).fma(y,up).fma(z,normal);
    }
    Vector3d polar(double deg,double radius,double z){
        double t=Math.toRadians(deg);
        return point(radius*Math.sin(t),radius*Math.cos(t),z);
    }
    double hit(Vector3d eye,Vector3d ray,double radius,double reach) {
        double cos=normal.dot(ray);
        if(Math.abs(cos)<1e-8)return -1;
        double t=new Vector3d(center).sub(eye).dot(normal)/cos;
        if(t<0 || t>reach)return -1;
        return new Vector3d(eye).fma(t,ray).distanceSquared(center)<=radius*radius+1e-12 ? t:-1;
    }
}
