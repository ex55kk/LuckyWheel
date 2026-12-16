package com.luckywheel;

/** Integrate a symmetric velocity ramp. Derivative is continuous at cruise and brake. */
final class WheelAnimation {
    private final int ticks;
    private final double accel,brake,origin,delta,area;
    private final String curve;
    private int age;
    private boolean stopping;
    private final double speed;
    WheelAnimation(Wheel.Motion m,double origin,double delta){
        this((int)Math.round(m.duration*20),m.acceleration*20,m.deceleration*20,m.animation,origin,delta,m.speed);
    }
    private WheelAnimation(int ticks,double a,double b,String curve,double origin,double delta,double speed) {
        this.ticks=ticks; this.origin=origin; this.delta=delta; this.curve=curve;this.speed=speed;
        double scale=Math.min(1,ticks/(a+b));
        accel=a*scale;brake=b*scale;area=ticks-(accel+brake)/2;
    }
    static double area(Wheel.Motion m) {
        double duration=Math.round(m.duration*20)/20.0;
        return duration-.5*Math.min(duration,m.acceleration+m.deceleration);
    }
    private double integral(double t) {
        return switch(curve) {
            case "linear" -> .5*t*t;
            case "sine" -> .5*(t-Math.sin(Math.PI*t)/Math.PI);
            case "cubic" -> t<.5 ? Math.pow(t,4) : t-.5+Math.pow(1-t,4);
            default -> t*t*t*(1-.5*t);
        };
    }
    double angle(int when) {
        if(when>=ticks)return origin+delta;
        if(when<=0)return origin;
        double d=when<accel ? accel*integral(when/accel)
                : when>ticks-brake ? area-brake*integral((ticks-when)/brake) : when-accel/2;
        return origin+delta*d/area;
    }
    int interval(int requested) {
        return Math.min(requested,Math.max(1,(int)Math.floor(55*area/Math.abs(delta))));
    }
    int age(){return age;}
    int remaining(){return ticks-age;}
    void advance(){if(age<ticks)age++;}
    boolean stopping(){return stopping;}
    WheelAnimation stop() {
        if(stopping || remaining()<=16)return this;
        double here=angle(age);
        double velocity=Math.abs(angle(age+1)-here);
        double rest=Checks.norm(Math.signum(delta)*(origin+delta-here));
        if(rest<velocity*4 && Math.abs(origin+delta-here)>360)rest+=360;
        if(rest<1e-7)return this;
        int n=Math.max(12,(int)Math.ceil(2*rest/Math.max(1,Math.max(velocity,Math.min(speed*18,rest/12)))));
        if(n>=remaining())return this;
        WheelAnimation next=new WheelAnimation(n,0,n,"smooth",here,Math.copySign(rest,delta),speed);
        next.stopping=true;
        return next;
    }
}
