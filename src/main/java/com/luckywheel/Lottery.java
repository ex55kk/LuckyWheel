package com.luckywheel;

import java.util.Arrays;
import java.util.random.RandomGenerator;

/** Degrees, clockwise from the fixed local +Y. The same partition drives geometry and sampling. */
final class Lottery {
    private final double[] edge;
    record Pick(int index,double stop,double travel) {}
    Lottery(double... weights) {
        Checks.require(weights.length>0,"empty");
        double max=Arrays.stream(weights).max().orElseThrow();
        Checks.range(max,Double.MIN_VALUE,Double.MAX_VALUE);
        double sum=Arrays.stream(weights).map(v->v/max).sum();
        edge=new double[weights.length+1];
        double acc=0, compensation=0;
        for (int i=0;i<weights.length;i++) {
            Checks.range(weights[i],Double.MIN_VALUE,Double.MAX_VALUE);
            double v=weights[i]/max-compensation, next=acc+v;
            compensation=(next-acc)-v;
            acc=next;
            edge[i+1]=i+1==weights.length ? 360 : acc/sum*360;
            // Below this angle the client float quaternion can collapse the boundary.
            Checks.require(width(i)>=.001,"precision");
        }
    }
    int count(){return edge.length-1;}
    double start(int i){return edge[i];}
    double width(int i){return edge[i+1]-edge[i];}
    int at(double angle) {
        int pos=Arrays.binarySearch(edge,Checks.norm(angle)+0.0);
        return pos<0 ? -pos-2 : pos%count();
    }
    int sample(RandomGenerator rng) { return at(rng.nextDouble(360)); }
    Pick plan(RandomGenerator rng, Wheel.Motion m, double initial,double pointer) {
        int index=sample(rng);
        double safe=start(index)+width(index)*rng.nextDouble(.28,.72);
        int sign=switch(m.direction) {
            case "clockwise" -> 1;
            case "counterclockwise" -> -1;
            default -> rng.nextBoolean()?1:-1;
        };
        double rest=Checks.norm(sign*(pointer-safe-initial));
        int cap=(int)Math.floor(m.speed*WheelAnimation.area(m)-rest/360+1e-10);
        int turns=rng.nextInt(m.minRounds,Math.min(cap,m.maxRounds)+1);
        double delta=sign*(360.0*turns+rest);
        Pick pick=new Pick(index,Checks.norm(initial+delta),delta);
        verify(pick,pointer,pick.stop);
        return pick;
    }
    void verify(Pick pick,double pointer,double rotation) {
        Checks.require(at(pointer-rotation)==pick.index,"mismatch");
    }
    // Cyclic boundary count, including jumps over more than one sector.
    long crossings(double from,double to) {
        return Math.abs(((long)Math.floor(to/360)-(long)Math.floor(from/360))*count()+at(to)-at(from));
    }
}
