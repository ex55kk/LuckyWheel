package com.luckywheel;

import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;
import java.util.logging.Logger;

final class HistoryManager implements AutoCloseable {
    record Item(String id,String name,double weight,UUID player,int color,int ink) {
        Item(Candidate e){this(e.id(),e.name(),e.weight(),e.player(),e.color(),e.ink());}
    }
    record Log(UUID round,long time,String wheel,UUID uuid,String starter,UUID starterId,
               String winner,String winnerId,List<Item> entries,double probability,double duration,
               double angle,double pointer,String status,String reward) {}
    private final Storage store;
    private final Logger logger;
    private final ExecutorService io=Executors.newSingleThreadExecutor(Thread.ofPlatform().name("LuckyWheel-history").factory());
    private final Queue<Runnable> replies=new ConcurrentLinkedQueue<>();
    HistoryManager(Storage store,Logger logger,int days) {
        this.store=store;this.logger=logger;
        schedulePrune(days);
    }
    void schedulePrune(int days){io.execute(()->prune(days));}
    private void prune(int days) {
        if(days<=0)return;
        long cutoff=System.currentTimeMillis()-days*86400000L;
        try(var files=Files.walk(store.directory("history"),2)){
            for(var p:files.filter(HistoryManager::recordFile).toList())
                if(Files.getLastModifiedTime(p).toMillis()<cutoff) Files.deleteIfExists(p);
        } catch(Exception e){logger.warning("Retention: "+e);}
    }
    private static boolean recordFile(Path p){
        return Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS) && p.getFileName().toString().matches("[0-9a-f-]{36}\\.json");
    }
    // A pending record is interpreted as interrupted after a crash. No reward is replayed.
    void write(Log row){
        io.execute(()->{
            try{
                Path dir=store.directory("history/lw-"+Checks.id(row.wheel));
                Storage.atomic(dir.resolve(row.round+".json"),Storage.JSON.toJson(row));
            }catch(Exception e){logger.severe("History "+row.round+" "+e);}
        });
    }
    void query(String id,Consumer<List<Log>> reply) {
        io.execute(()->{
            List<Log> rows=new ArrayList<>();
            try(var files=Files.list(store.directory("history/lw-"+Checks.id(id)))){
                files.filter(HistoryManager::recordFile).forEach(path->{
                    try{
                        Log l=Storage.JSON.fromJson(Files.readString(path),Log.class);
                        if(l!=null && l.wheel.equals(id) && l.status!=null)rows.add(new Log(l.round,l.time,l.wheel,
                                l.uuid,l.starter,l.starterId,l.winner,l.winnerId,List.of(),l.probability,l.duration,
                                l.angle,l.pointer,l.status,l.reward));
                    }catch(Exception e){logger.warning("Skipped "+path+": "+e);}
                });
            }catch(Exception e){logger.warning("History: "+e);}
            rows.sort(Comparator.comparingLong(Log::time).reversed());
            replies.add(()->reply.accept(rows));
        });
    }
    void tick(){for(Runnable r;(r=replies.poll())!=null;)r.run();}
    public void close(){io.close();replies.clear();}
}
