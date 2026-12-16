package com.luckywheel;

import java.util.*;
import org.joml.Vector3d;
import static java.lang.Math.*;

/** Project each local square onto X/Y/Z. Interaction accepts one width for both X and Z. */
final class HitGrid {
    record Box(int i,int j,Vector3d base,float width,float height){}
    static List<Box> boxes(Frame frame,double radius,int limit,List<Vector3d> viewers){
        int count=max(1,(int)ceil(2*radius/1.6));
        boolean local=(long)count*count>limit;
        double size=2*radius/count;
        Set<Long> keys=new LinkedHashSet<>();
        List<Box> boxes=new ArrayList<>();
        if(!local){
            for(int i=0;i<count;i++)for(int j=0;j<count;j++)add(frame,radius,size,count,i,j,keys,boxes);
        }else{
            // No area scan on large wheels. Populate only cells in reach of a loaded viewer.
            for(int ring=0;ring<=4;ring++)for(Vector3d viewer:viewers){
                Vector3d rel=new Vector3d(viewer).sub(frame.center);
                if(abs(frame.normal.dot(rel))>8)continue;
                int cx=(int)floor((frame.right.dot(rel)+radius)/size);
                int cy=(int)floor((frame.up.dot(rel)+radius)/size);
                for(int a=-ring;a<=ring;a++)for(int b=-ring;b<=ring;b++){
                    if(max(abs(a),abs(b))!=ring)continue;
                    add(frame,radius,size,count,cx+a,cy+b,keys,boxes);
                    if(boxes.size()>=limit)return boxes;
                }
            }
        }
        return boxes;
    }
    private static void add(Frame f,double r,double size,int count,int i,int j,Set<Long> keys,List<Box> boxes){
        if(i<0||i>=count||j<0||j>=count||!keys.add(((long)i<<32)|(j&0xffffffffL)))return;
        double x=(i+.5)*size-r,y=(j+.5)*size-r;
        if(hypot(max(0,abs(x)-size/2),max(0,abs(y)-size/2))>r)return;
        double padding=min(.13,r*.11);
        double dx=(abs(f.right.x)+abs(f.up.x))*size+abs(f.normal.x)*padding;
        double dz=(abs(f.right.z)+abs(f.up.z))*size+abs(f.normal.z)*padding;
        double h=(abs(f.right.y)+abs(f.up.y))*size+abs(f.normal.y)*padding;
        boxes.add(new Box(i,j,f.point(x,y,0).add(0,-h/2,0),(float)max(.03,max(dx,dz)),(float)max(.025,h)));
    }
}
