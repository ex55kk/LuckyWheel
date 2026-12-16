package com.luckywheel;

import java.util.*;
import java.util.regex.Pattern;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** Templates are administrator input. Only server names of live UUIDs can be substituted. */
final class RewardManager {
    private static final Pattern NAME=Pattern.compile("[A-Za-z0-9_]{1,16}");
    static void validate(String line) {
        Checks.require(line!=null && line.length()<=512 && line.matches("(console|player):[a-zA-Z0-9_:-]+( .*)?")
                && line.chars().noneMatch(Character::isISOControl),"bad-reward");
        String rest=line.replace("{winner}","").replace("{starter}","").replace("{target}","");
        Checks.require(!rest.contains("{")&&!rest.contains("}"),"bad-reward");
    }
    static String expand(String template,String winner,String starter,boolean custom) {
        validate(template);
        String target=custom?starter:winner;
        String result=template.substring(template.indexOf(':')+1);
        String[] names={winner,starter,target};
        String[] keys={"{winner}","{starter}","{target}"};
        for(int i=0;i<keys.length;i++){
            if(!result.contains(keys[i]))continue;
            if(names[i]==null || !NAME.matcher(names[i]).matches())return null;
            result=result.replace(keys[i],names[i]);
        }
        return result;
    }
    private static Player online(UUID uuid){return uuid==null?null:Bukkit.getPlayer(uuid);}
    static String run(Candidate entry,UUID starterId) {
        if(entry.rewards().isEmpty())return "none";
        List<String> result=new ArrayList<>();
        for(String template:entry.rewards()){
            try{
                Player starter=online(starterId),winner=online(entry.player());
                Player target=entry.player()==null?starter:winner;
                String cmd=expand(template,winner==null?null:winner.getName(),starter==null?null:starter.getName(),entry.player()==null);
                CommandSender as=template.startsWith("player:")?target:Bukkit.getConsoleSender();
                if(as==null||cmd==null){ result.add("skipped:no-valid-online-target"); continue; }
                result.add(Bukkit.dispatchCommand(as,cmd)?"dispatched":"unhandled");
            }catch(RuntimeException e){result.add("error:"+e.getClass().getSimpleName());}
        }
        return String.join(",",result);
    }
}
