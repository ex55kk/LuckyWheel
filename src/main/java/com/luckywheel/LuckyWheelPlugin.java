package com.luckywheel;

import java.util.Objects;
import java.util.logging.Level;
import org.bukkit.plugin.java.JavaPlugin;

public final class LuckyWheelPlugin extends JavaPlugin {
    WheelManager manager;
    WheelListener listener;
    Storage storage;
    @Override public void onEnable(){
        try{
            saveDefaultConfig();
            storage=new Storage(getDataFolder().toPath());
            for(String resource:new String[]{"lang/zh_CN.yml","lang/en_US.yml"})
                if(!getDataFolder().toPath().resolve(resource).toFile().exists())saveResource(resource,false);
            loadData();
            listener=new WheelListener(this);
            getServer().getPluginManager().registerEvents(listener,this);
            var commands=new Commands(this);
            var command=Objects.requireNonNull(getCommand("luckywheel"));
            command.setExecutor(commands);command.setTabCompleter(commands);
            getServer().getScheduler().runTaskTimer(this,()->{
                manager.tick();
                if(manager.tick%6==0)listener.preview();
            },1,1);
            getLogger().info("LuckyWheel 1.0.0 | "+getServer().getBukkitVersion()+" | Java "+Runtime.version().feature());
        }catch(Exception ex){
            getLogger().log(Level.SEVERE,"Cannot load LuckyWheel. Original files preserved.",ex);
            getServer().getPluginManager().disablePlugin(this);
        }
    }
    void loadData() throws Exception {
        Settings settings=Settings.load(storage.root);
        var wheels=storage.load();
        if(manager!=null){
            Checks.require(manager.wheels.values().stream().noneMatch(s->s.gate.phase()==SpinGate.Phase.SETTLING),"busy");
            manager.close("reload");
            listener.clear();
        }
        manager=new WheelManager(this,settings,storage,wheels);
    }
    @Override public void onDisable(){
        getServer().getScheduler().cancelTasks(this);
        // Edits are committed before becoming visible. Preserve hand-edited files on disable.
        if(manager!=null)manager.close("shutdown");
        if(listener!=null)listener.clear();
    }
}
