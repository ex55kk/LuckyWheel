package com.luckywheel;

import java.awt.Color;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Colors {
    static final Map<String,String> THEMES = new LinkedHashMap<>();
    static final Map<String,String> NAMES = new LinkedHashMap<>();
    static final String PARTS = "sector text pointer border hub separator highlight";
    static {
        THEMES.put("rainbow","FF7987 FFB067 F6DE71 63D9A2 5CD5EB 70A5FE AC92FA F295CF");
        THEMES.put("pastel","FFADC5 B7DBFF FFE4A3 B2ECD2 D8C0F7 FFC7AD");
        THEMES.put("neon","21FFAE FF267F D7FF40 12D7FF AE45FF");
        THEMES.put("classic","DD4146 FFCA31 2877DA 39B960");
        THEMES.put("gold","171821 E6BB56 35303C FDE598");
        THEMES.put("ocean","083662 16ACC5 165EA8 59E0D4 2B86CE");
        THEMES.put("sunset","FD6956 FFBE5C CA4686 783E99 F98765");
        THEMES.put("cyberpunk","211342 F313AF 1353CE 00F7FB 742AC2 F9ED21");
        THEMES.put("monochrome","202227 F4F4F4 494D55 CDD2DA");
        THEMES.put("christmas","B72840 FDF6E0 117657 E1B13E");
        THEMES.put("random","FFDD77");
        for (String pair : ("black:000000 white:FFFFFF red:FF0000 green:00FF00 blue:0000FF yellow:FFFF00 "+
                "orange:FFA500 purple:800080 pink:FFC0CB cyan:00FFFF aqua:00FFFF magenta:FF00FF gray:808080 grey:808080 "+
                "gold:FFD700 lime:00FF00 navy:000080 teal:008080 brown:A52A2A silver:C0C0C0 dark_red:AA0000 "+
                "dark_blue:0000AA dark_green:00AA00 dark_gray:555555 light_purple:FF55FF").split(" ")) {
            NAMES.put(pair.split(":")[0],pair.split(":")[1]);
        }
    }
    static int rgb(String value) {
        Checks.require(value != null,"bad-color");
        String s=NAMES.getOrDefault(value.toLowerCase(Locale.ROOT),value);
        Checks.require(s.matches("#?[a-fA-F0-9]{6}"), "bad-color");
        return Integer.parseInt(s.replace("#",""),16);
    }
    static String hex(int rgb) { return String.format(Locale.ROOT,"#%06X",rgb & 0xffffff); }
    static int contrast(int rgb) {
        double lum=0;
        double[] w={.2126,.7152,.0722};
        for (int i=0;i<3;i++) {
            double v=(rgb >> (16-8*i) & 255)/255.0;
            lum+=w[i]*(v<=.04045 ? v/12.92 : Math.pow((v+.055)/1.055,2.4));
        }
        return lum>.179 ? 0x101320 : 0xffffff;
    }
    static int sector(Wheel w,int index) {
        if (w.colors.containsKey("sector")) return rgb(w.colors.get("sector"));
        List<String> palette=w.palette.isEmpty() ? Arrays.asList(THEMES.get(w.theme).split(" ")) : w.palette;
        if (index<palette.size() && !w.theme.equals("random")) return rgb(palette.get(index));
        if (!w.palette.isEmpty()) return rgb(palette.get(index%palette.size()));
        float h=(float)((w.seed*.000001+index*.61803398875)%1);
        if (w.theme.equals("monochrome")) return (index%2==0 ? 0x343434 : 0xececec);
        return Color.HSBtoRGB(h,w.theme.equals("pastel")?.27f:.56f,.96f)&0xffffff;
    }
    static String code(int color) {
        StringBuilder b=new StringBuilder("§x");
        for (char c:hex(color).substring(1).toCharArray()) b.append('§').append(c);
        return b.toString();
    }
    private static final Pattern GRAD=Pattern.compile("(?i)<gradient:(#[0-9a-f]{6}):(#[0-9a-f]{6})>(.*?)</gradient>");
    private static final Pattern HEX=Pattern.compile("(?i)&?#[a-f0-9]{6}");
    static String paint(String raw) {
        String s=GRAD.matcher(raw).replaceAll(m -> {
            int a=rgb(m.group(1)), b=rgb(m.group(2));
            int[] cps=m.group(3).codePoints().toArray();
            StringBuilder out=new StringBuilder();
            for(int i=0;i<cps.length;i++){
                double t=(double)i/Math.max(1,cps.length-1);
                int col=0;
                for(int k=0;k<24;k+=8) col|=(int)Math.round(((a>>k)&255)*(1-t)+((b>>k)&255)*t)<<k;
                out.append(code(col)).appendCodePoint(cps[i]);
            }
            return Matcher.quoteReplacement(out.toString());
        });
        return HEX.matcher(s).replaceAll(m -> code(rgb(m.group().replace("&",""))))
                .replaceAll("(?i)&([0-9a-fk-or])","§$1");
    }
}
