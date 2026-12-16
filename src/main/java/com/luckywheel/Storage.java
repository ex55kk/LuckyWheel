package com.luckywheel;

import com.google.gson.*;
import java.io.*;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.util.*;
import org.bukkit.configuration.file.YamlConfiguration;
import static java.nio.file.StandardCopyOption.*;
import static com.luckywheel.Checks.*;

final class Storage {
    static final Gson JSON=new GsonBuilder().setObjectToNumberStrategy(ToNumberPolicy.LONG_OR_DOUBLE)
            .disableHtmlEscaping().create();
    final Path root;
    Storage(Path root) throws IOException {
        this.root=root.toAbsolutePath().normalize();
        for(String key:List.of("backups","history","import","export","lang")) directory(key);
    }
    Path directory(String key) throws IOException {
        Path dir=root.resolve(key).normalize();
        require(dir.startsWith(root),"bad-file");
        Files.createDirectories(dir);
        require(dir.toRealPath().startsWith(root.toRealPath()),"bad-file");
        return dir;
    }
    static Wheel copy(Wheel wheel) { return JSON.fromJson(JSON.toJson(wheel),Wheel.class); }
    static void atomic(Path file,String value) throws IOException {
        Path tmp=Files.createTempFile(file.getParent(),"lw-",".tmp");
        try {
            Files.writeString(tmp,value);
            try(FileChannel ch=FileChannel.open(tmp,StandardOpenOption.WRITE)){ch.force(true);}
            try{ Files.move(tmp,file,ATOMIC_MOVE,REPLACE_EXISTING); }
            catch(AtomicMoveNotSupportedException ex){ Files.move(tmp,file,REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(tmp); }
    }
    static String yaml(String key,Object obj) {
        YamlConfiguration y=new YamlConfiguration();
        y.set("format",1);
        y.set(key,JSON.fromJson(JSON.toJsonTree(obj),Object.class));
        return y.saveToString();
    }
    static <T> List<T> read(Path file,String key,Class<T> type) throws Exception {
        require(Files.size(file)<16_777_216,"bad-file");
        YamlConfiguration y=new YamlConfiguration();
        y.load(file.toFile());
        require(y.isList(key) && y.getInt("format",1)==1,"bad-file");
        List<T> result=new ArrayList<>();
        for(Object row:Objects.requireNonNull(y.getList(key))){
            require(row instanceof Map,"bad-file");
            result.add(JSON.fromJson(JSON.toJsonTree(row),type));
        }
        return result;
    }
    List<Wheel> load() throws Exception {
        Path file=root.resolve("wheels.yml");
        if(!Files.exists(file)) atomic(file,yaml("wheels",List.of()));
        List<Wheel> wheels=read(file,"wheels",Wheel.class);
        Set<String> ids=new HashSet<>();
        Set<UUID> uuids=new HashSet<>();
        for(Wheel w:wheels){
            w.validate();
            require(ids.add(w.id)&&uuids.add(w.uuid),"duplicate");
        }
        return wheels;
    }
    void save(Collection<Wheel> wheels) throws IOException {
        String data=yaml("wheels",wheels);
        require(data.length()<2_900_000,"bad-file");
        Path f=root.resolve("wheels.yml");
        if(Files.exists(f)){
            String old=Files.readString(f);
            if(data.equals(old))return;
            Path backup=directory("backups").resolve("wheels-"+System.currentTimeMillis()+".yml");
            atomic(backup,old);
            try(var files=Files.list(backup.getParent())){
                for(Path p:files.filter(p->p.getFileName().toString().matches("wheels-\\d+\\.yml"))
                        .sorted(Comparator.reverseOrder()).skip(10).toList()) Files.deleteIfExists(p);
            }
        }
        atomic(f,data);
    }
    Path exchange(String dir,String name) throws IOException {
        require(name.matches("[a-zA-Z0-9_-]{1,64}(\\.yml)?"),"bad-file");
        String base=name.replaceFirst("\\.yml$","");
        require(!base.matches("(?i)CON|AUX|PRN|NUL|COM[0-9]|LPT[0-9]"),"bad-file");
        Path path=directory(dir).resolve(base+".yml");
        require(!Files.isSymbolicLink(path),"bad-file");
        if(Files.exists(path))require(path.toRealPath().getParent().equals(directory(dir).toRealPath()),"bad-file");
        return path;
    }
    void exportEntries(Wheel w,String name) throws IOException {
        Wheel copy=copy(w);
        copy.entries.forEach(e->e.rewards.clear());
        atomic(exchange("export",name),yaml("entries",copy.entries));
    }
    List<Wheel.Entry> importEntries(String name) throws Exception {
        List<Wheel.Entry> list=read(exchange("import",name),"entries",Wheel.Entry.class);
        for(var e:list){require(e.rewards.isEmpty(),"reward-file");e.validate();}
        return list;
    }
}
