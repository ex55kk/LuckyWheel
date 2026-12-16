package com.luckywheel;

/** One gate per wheel, used only on the world thread. */
final class SpinGate {
    enum Phase { IDLE, SPINNING, SETTLING, HIGHLIGHT }
    private Phase phase=Phase.IDLE;
    private long cooldownUntil,highlightUntil;
    Phase phase(){return phase;}
    boolean busy(){return phase==Phase.SPINNING || phase==Phase.SETTLING;}
    void check(long tick,boolean bypass) {
        Checks.require(!busy(),"busy");
        Checks.require(bypass || tick>=cooldownUntil,"cooldown");
    }
    void begin(long tick,boolean bypass) { check(tick,bypass); phase=Phase.SPINNING; }
    boolean settle() {
        if(phase!=Phase.SPINNING)return false;
        phase=Phase.SETTLING;
        return true;
    }
    void finish(long tick,int highlight,double cooldown) {
        Checks.require(phase==Phase.SETTLING,"idle");
        phase=Phase.HIGHLIGHT;
        highlightUntil=tick+highlight;
        cooldownUntil=tick+(long)Math.ceil(20*cooldown);
    }
    boolean expire(long tick) {
        if(phase!=Phase.HIGHLIGHT || tick<highlightUntil)return false;
        phase=Phase.IDLE;
        return true;
    }
    boolean cancel() {
        if(phase!=Phase.SPINNING)return false;
        phase=Phase.IDLE;
        return true;
    }
    void clearHighlight(){if(phase==Phase.HIGHLIGHT)phase=Phase.IDLE;}
}
