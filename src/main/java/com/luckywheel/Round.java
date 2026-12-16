package com.luckywheel;

import java.util.*;

/** Immutable inputs for a draw. Only the timeline, elapsed ticks and next frame change. */
final class Round {
    final UUID id=UUID.randomUUID(),starterId;
    final Wheel wheel;
    final List<Candidate> candidates;
    final Lottery lottery;
    final Lottery.Pick pick;
    final String starter;
    WheelAnimation animation;
    int elapsed, nextFrame, waitTicks;
    Round(Wheel w,List<Candidate> entries,Lottery lottery,Lottery.Pick pick,String starter,UUID starterId,double from){
        wheel=w;candidates=List.copyOf(entries);this.lottery=lottery;this.pick=pick;
        this.starter=starter;this.starterId=starterId;
        animation=new WheelAnimation(w.motion,from,pick.travel());
    }
    Candidate winner(){return candidates.get(pick.index());}
    HistoryManager.Log log(String state,String reward,double angle) {
        return new HistoryManager.Log(id,System.currentTimeMillis(),wheel.id,wheel.uuid,starter,starterId,
                winner().name(),winner().id(),candidates.stream().map(HistoryManager.Item::new).toList(),
                lottery.width(pick.index())/3.6,elapsed/20.0,Checks.norm(angle),wheel.pointerAngle,state,reward);
    }
}
