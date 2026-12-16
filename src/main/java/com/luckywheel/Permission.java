package com.luckywheel;

import org.bukkit.command.CommandSender;

final class Permission {
    static String node(String cmd){
        return switch(cmd){
            case "create","clone" -> "create";
            case "remove","spin","reload","cleanup","reward" -> cmd;
            case "move","position","offset","rotate","facing","placement","tp" -> "move";
            case "size","thickness","textsize","pointersize","borderwidth","pointerangle" -> "size";
            case "mode","entry","exclude","filter" -> "entry";
            case "theme","palette","color","randomcolor" -> "color";
            case "duration","speed","rounds","direction","animation","sound","particle","cooldown","timing" -> "animation";
            case "broadcast","title","actionbar","bossbar","range","radius","firework" -> "broadcast";
            case "history","stats" -> "history";
            case "debug","repair" -> "debug";
            case "save","permission" -> "admin";
            case "version","help","list","cancel" -> "use";
            default -> "edit";
        };
    }
    static boolean has(CommandSender sender,String node){return sender.hasPermission("luckywheel."+node);}
    static void check(CommandSender sender,String cmd){Checks.require(has(sender,node(cmd)),"denied");}
}
