package com.luckywheel;

import java.util.*;
import java.nio.file.*;
import org.joml.Vector3d;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class CoreTest {
    private Wheel wheel(){
        Wheel w=new Wheel();w.id="test";w.worldName="world";w.worldId=UUID.randomUUID();w.name="测试 🎲";
        return w;
    }
    @Test void boundaries(){
        Lottery l=new Lottery(1,2,1);
        assertEquals(3,l.count());assertEquals(90,l.width(0));assertEquals(180,l.width(1));
        assertEquals(0,l.at(360));assertEquals(1,l.at(90));assertEquals(2,l.at(-1));
        assertEquals(2,l.at(-90));assertEquals(0,l.at(-360));
        assertEquals(1,l.crossings(350,361));assertEquals(3,l.crossings(390,30));
        assertEquals(0,new Lottery(1).at(123));assertEquals(1,new Lottery(1,1).at(180));
    }
    @Test void millionDraws(){
        var l=new Lottery(1,2,3,4);
        int[] counts=new int[4];Random rng=new Random(20261214L);
        for(int i=0;i<1_000_000;i++)counts[l.sample(rng)]++;
        System.out.println("Draw counts "+Arrays.toString(counts));
        for(int i=0;i<4;i++)assertEquals((i+1)*.1,counts[i]/1e6,.002);
    }
    @Test void fairOnline(){
        Random rng=new Random(42);
        var l=new Lottery(1,1,1,1,1);
        int[] counts=new int[5];
        for(int i=0;i<250000;i++)counts[l.sample(rng)]++;
        System.out.println("Equal counts "+Arrays.toString(counts));
        for(int n:counts)assertEquals(.2,n/250000.0,.004);
    }
    @Test void badWeightsAndOverflow(){
        for(double a:new double[]{0,-1,Double.NaN,Double.POSITIVE_INFINITY,Double.MIN_VALUE})
            assertThrows(IllegalArgumentException.class,()->new Lottery(1,a));
        assertThrows(IllegalArgumentException.class,Lottery::new);
        var l=new Lottery(Double.MAX_VALUE,Double.MAX_VALUE);
        assertEquals(180,l.width(1));
    }
    @Test void pointerAndEarlyStop(){
        Random rng=new Random(34);Wheel.Motion motion=new Wheel.Motion();
        for(int j=0;j<25000;j++){
            var l=new Lottery(rng.nextDouble(.1,10),rng.nextDouble(.1,10),rng.nextDouble(.1,10));
            double from=rng.nextDouble(360),pointer=rng.nextDouble(-360,720);
            var p=l.plan(rng,motion,from,pointer);
            assertEquals(p.index(),l.at(pointer-p.stop()));
            assertTrue(Math.abs(p.travel())>=4*360);
            assertTrue(Math.abs(p.travel())<8*360);
            var a=new WheelAnimation(motion,from,p.travel());
            int age=rng.nextInt(160);
            for(int k=0;k<age;k++)a.advance();
            var b=a.stop();
            assertEquals(a.angle(age),b.angle(b.age()),1e-7);
            l.verify(p,pointer,b.angle(b.age()+b.remaining()));
            assertTrue(b.remaining()<=a.remaining());
        }
    }
    @Test void rampsAndAngularSpeed(){
        for(String curve:Wheel.CURVES.split(" ")){
            var m=new Wheel.Motion();m.animation=curve;
            var a=new WheelAnimation(m,10,-2160);
            assertEquals(10,a.angle(0));assertEquals(-2150,a.angle(160));
            assertTrue(10-a.angle(1)<a.angle(50)-a.angle(51));
            assertTrue(a.angle(159)-a.angle(160)<a.angle(50)-a.angle(51));
            for(int i=1;i<=160;i++){
                assertTrue(a.angle(i)<=a.angle(i-1));
                assertTrue(a.angle(i-1)-a.angle(i)<=m.speed*18);
            }
            int span=a.interval(20);
            for(int i=0;i<160;i+=span)assertTrue(Math.abs(a.angle(i+span)-a.angle(i))<180);
        }
    }
    @Test void gate(){
        var g=new SpinGate();g.begin(0,false);
        assertThrows(IllegalArgumentException.class,()->g.begin(1,true));
        assertTrue(g.settle());assertFalse(g.settle());assertFalse(g.cancel());
        g.finish(160,60,3);
        assertThrows(IllegalArgumentException.class,()->g.begin(219,false));
        assertTrue(g.expire(220));g.begin(220,false);assertTrue(g.cancel());assertFalse(g.cancel());
        assertEquals(SpinGate.Phase.IDLE,g.phase());
    }
    @Test void frames(){
        Wheel w=wheel();
        w.facing("up");Frame floor=new Frame(w);
        assertTrue(floor.normal.equals(new Vector3d(0,1,0),1e-8));
        assertTrue(floor.point(2,3,1).equals(new Vector3d(2,1,-3),1e-8));
        w.facing("north");assertTrue(new Frame(w).normal.equals(new Vector3d(0,0,-1),1e-8));
        w.facing("east");assertTrue(new Frame(w).normal.equals(new Vector3d(1,0,0),1e-8));
        w.pitch=-71;w.yaw=122;w.roll=330;var f=new Frame(w);
        assertEquals(0,f.right.dot(f.up),1e-12);
        assertTrue(new Vector3d(f.right).cross(f.up).equals(f.normal,1e-9));
        assertEquals(2,f.hit(f.point(.9,0,2),new Vector3d(f.normal).negate(),1,3),1e-10);
        assertEquals(-1,f.hit(f.point(.9,.9,2),new Vector3d(f.normal).negate(),1,3));
        assertEquals(-1,f.hit(f.point(0,0,4),new Vector3d(f.normal).negate(),1,3));
        assertEquals(-1,f.hit(f.point(0,0,1),f.right,1,3));
    }
    @Test void size(){
        assertEquals(.0625,Checks.size("1px",false));assertEquals(1,Checks.size("16",false));
        assertEquals(8,Checks.size("128px",false));assertEquals(.1,Checks.size("0.1b",false));
        assertEquals(1000,Checks.size("1000b",false));assertEquals(0,Checks.size("0",true));
        for(String bad:List.of("-2","0",".5px","NaN","Infinity","5bb","3pxpx","2e999"))
            assertThrows(IllegalArgumentException.class,()->Checks.size(bad,false));
    }
    @Test void colors(){
        assertEquals(0xff3300,Colors.rgb("#FF3300"));assertEquals(0xff0000,Colors.rgb("Red"));
        assertEquals(0xffffff,Colors.contrast(0));assertNotEquals(0xffffff,Colors.contrast(0xffffff));
        assertThrows(IllegalArgumentException.class,()->Colors.rgb("#12345G"));
        assertTrue(Colors.paint("&l<gradient:#ff0000:#00ff00>幸运</gradient>").contains("§x"));
        assertEquals("钻石…",Checks.cut("钻石🎡hi",3));
        for(String theme:Colors.THEMES.keySet()){
            var w=wheel();w.theme=theme;
            for(int i=0;i<32;i++)assertTrue(Colors.sector(w,i)>=0);
        }
    }
    @Test void noInjection(){
        assertNull(RewardManager.expand("console:give {winner} dirt","@a","Amy",false));
        assertNull(RewardManager.expand("console:give {winner} dirt",null,"Amy",true));
        assertEquals("give Amy dirt",RewardManager.expand("console:give {target} dirt",null,"Amy",true));
        assertNull(RewardManager.expand("console:give {starter} dirt",null,null,true));
        assertThrows(IllegalArgumentException.class,()->RewardManager.validate("console:say safe\nop x"));
        assertThrows(IllegalArgumentException.class,()->RewardManager.validate("console:give {wheel_name} dirt"));
        assertEquals("{time}",Language.fill("{winner}",Map.of("time","now","winner","{time}")));
    }
    @Test void serialization(@TempDir Path path) throws Exception {
        var storage=new Storage(path);var w=wheel();
        w.mode="weighted";var a=new Wheel.Entry("item","相同名称");a.rewards.add("console:say test");
        a.weight=2.5;w.entries.add(a);w.entries.add(new Wheel.Entry("b",a.name));
        w.validate();storage.save(List.of(w));
        var copy=storage.load().getFirst();
        assertEquals(Storage.JSON.toJsonTree(w),Storage.JSON.toJsonTree(copy));
        copy.name="改名";storage.save(List.of(copy));
        try(var files=Files.list(path.resolve("backups"))){assertEquals(1,files.count());}
        storage.exportEntries(w,"prizes.yml");
        Files.copy(path.resolve("export/prizes.yml"),path.resolve("import/prizes.yml"));
        assertTrue(storage.importEntries("prizes").getFirst().rewards.isEmpty());
        for(String file:List.of("..","../escape","D:\\x","test/1.yml","CON","LPT1.yml","a:b"))
            assertThrows(IllegalArgumentException.class,()->storage.exchange("export",file));
        Files.writeString(path.resolve("wheels.yml"),"wheels: [bad");
        assertThrows(Exception.class,storage::load);
    }
    @Test void invalidConfiguration(){
        var w=wheel();w.motion.speed=.5;assertThrows(IllegalArgumentException.class,w::validate);
        w.motion.speed=2;w.cooldown=Double.NaN;assertThrows(IllegalArgumentException.class,w::validate);
        w.cooldown=1;w.diameter=Double.MAX_VALUE;assertThrows(IllegalArgumentException.class,w::validate);
        assertThrows(IllegalArgumentException.class,()->Checks.id("../bad"));
        for(String bad:List.of("NaN","-Infinity","Infinity","1e309"))assertThrows(IllegalArgumentException.class,()->Checks.number(bad,-1,1));
    }
    @Test void boundedGeometry() throws Exception {
        Settings cfg=Settings.load(Path.of("src/main/resources"));Wheel w=wheel();
        for(int n:new int[]{1,2,3,20,80,150,240}){
            List<Candidate> rows=new ArrayList<>();
            for(int i=0;i<n;i++)rows.add(new Candidate("e"+i,"中文名称",1,0,1,null,List.of()));
            var l=new Lottery(rows.stream().mapToDouble(Candidate::weight).toArray());
            for(double d:new double[]{.0625,8,1000,100000}){
                w.diameter=d;
                Geometry g=new Geometry(cfg,w,rows,l);
                assertTrue(g.parts.size()+g.hitBudget<=cfg.budget());
                assertEquals(n,g.parts.stream().filter(p->p.type().equals("face")).map(Geometry.Part::index).distinct().count());
                Frame f=new Frame(w);
                assertTrue(HitGrid.boxes(f,d/2,g.hitBudget,List.of(new Vector3d())).size()<=g.hitBudget);
                for(var part:g.parts){
                    var tx=WheelTransformation.of(f,w,part,f.center,123.45);
                    assertTrue(tx.getTranslation().isFinite());assertTrue(tx.getScale().isFinite());
                }
            }
        }
    }
    @Test void depthAndSectorAgree() throws Exception {
        var w=wheel();var cfg=Settings.load(Path.of("src/main/resources"));
        var lottery=new Lottery(1,3,17,2);
        var entry=new Candidate("x","x",1,0,1,null,List.of());
        var g=new Geometry(cfg,w,Collections.nCopies(4,entry),lottery);
        var faces=g.parts.stream().filter(p->p.type().equals("face")).toList();
        for(double a=.003;a<360;a+=.1){
            double z=-1;int index=-1;
            for(var p:faces){
                double t=Math.toRadians(a-p.angle()),x=.85*Math.sin(t),y=.85*Math.cos(t);
                double depth=y*Math.tan(p.tilt());
                if(Math.abs(x)<=p.width()/2 && y>0 && depth>z){z=depth;index=p.index();}
            }
            assertEquals(lottery.at(a),index);
        }
    }
    @Test void commandEditsAndValidation(){
        var w=wheel();
        WheelEdits.edit(w,new String[]{"rename","test","Lucky","Wheel","One"});
        assertEquals("Lucky Wheel One",w.name);
        WheelEdits.edit(w,new String[]{"palette","test","red","#123456","blue"});
        assertEquals(List.of("#FF0000","#123456","#0000FF"),w.palette);
        WheelEdits.edit(w,new String[]{"rotate","test","-10","360","-45"});
        assertEquals(350,w.yaw);assertEquals(0,w.pitch);assertEquals(315,w.roll);
        WheelEdits.edit(w,new String[]{"size","test","1000b"});w.validate();
        assertThrows(IllegalArgumentException.class,()->WheelEdits.edit(w,new String[]{"size","test","NaN"}));
        assertThrows(IllegalArgumentException.class,()->WheelEdits.edit(w,new String[]{"sound","test","xyz"}));
    }
    @Test void snapshotIsIndependent(){
        var w=wheel();
        var e=new Wheel.Entry("a","old");e.rewards.add("console:say test");w.entries.add(e);
        var copy=Storage.copy(w);
        var c=new Candidate(e.id,e.name,e.weight,0,1,null,e.rewards);
        copy.entries.getFirst().name="new";e.rewards.clear();
        assertEquals("old",w.entries.getFirst().name);
        assertEquals(List.of("console:say test"),c.rewards());
        assertThrows(UnsupportedOperationException.class,()->c.rewards().clear());
    }
    @Test void translationsAndCommandPermissions() throws Exception {
        var dir=Path.of("src/main/resources");
        var zh=org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(dir.resolve("lang/zh_CN.yml").toFile());
        var en=org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(dir.resolve("lang/en_US.yml").toFile());
        assertEquals(zh.getKeys(true),en.getKeys(true));
        var yml=org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(dir.resolve("plugin.yml").toFile());
        var commands=Files.readAllLines(dir.resolve("commands.txt"));
        assertEquals(commands.size(),Files.readAllLines(dir.resolve("commands-en.txt")).size());
        String text=Files.readString(dir.resolve("plugin.yml"));
        assertEquals("1.21.11",yml.getString("api-version"));
        for(String line:commands)assertTrue(text.contains("  luckywheel."+Permission.node(line.split(" ")[0])+":"));
    }
    @Test void realQuaternionAxisAndPointer() throws Exception {
        var w=wheel();w.yaw=34;w.pitch=-83;w.roll=245;w.pointerAngle=324;
        Frame f=new Frame(w);
        var cfg=Settings.load(Path.of("src/main/resources"));
        var l=new Lottery(2,5,1);
        var c=new Candidate("a","a",1,1,1,null,List.of());
        var g=new Geometry(cfg,w,Collections.nCopies(3,c),l);
        for(double angle:new double[]{0,52.75,359.999,-16,1720}){
            for(var part:g.parts){
                if(!List.of("face","pointer","separator").contains(part.type()))continue;
                var tx=WheelTransformation.of(f,w,part,f.center,angle);
                var dir=new Vector3d(tx.getLeftRotation().transform(new org.joml.Vector3f(0,1,0)));
                var theta=Math.toDegrees(Math.atan2(dir.dot(f.right),dir.dot(f.up)));
                double expected=part.angle()+(part.moving()?angle:0);
                assertEquals(0,Math.IEEEremainder(expected-theta,360),.0001);
            }
        }
    }
}
