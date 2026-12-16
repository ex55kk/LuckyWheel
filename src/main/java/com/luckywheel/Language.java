package com.luckywheel;

import java.nio.file.Path;
import java.util.*;
import java.util.regex.*;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;

final class Language {
    private final YamlConfiguration messages=new YamlConfiguration();
    final boolean english;
    private static final Pattern VAR=Pattern.compile("\\{([a-z_]+)}");
    Language(Path path,String name) throws Exception {
        Checks.require(name.matches("zh_CN|en_US"),"bad-choice");
        english=name.equals("en_US");
        messages.load(path.resolve("lang/"+name+".yml").toFile());
    }
    static String fill(String raw,Map<String,String> values){
        return VAR.matcher(raw).replaceAll(m->Matcher.quoteReplacement(values.getOrDefault(m.group(1),m.group())));
    }
    String get(String key,Map<String,String> values){
        return fill(Colors.paint(messages.getString(key,"&c"+key+" {value}")),values);
    }
    String get(String key){return get(key,Map.of());}
    void tell(CommandSender sender,String key,Object value){
        sender.sendMessage(get("prefix")+get(key,Map.of("value",String.valueOf(value))));
    }
    void tell(CommandSender sender,String key){tell(sender,key,"");}
}
