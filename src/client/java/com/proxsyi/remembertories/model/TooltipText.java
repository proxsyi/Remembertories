package com.proxsyi.remembertories.model;
import java.util.*;
public final class TooltipText {
    private TooltipText(){}
    /** Every tooltip uses short plain lines, even when the caller supplies prose. */
    public static List<String> bullets(String help){
        var result=new ArrayList<String>();
        for(String line:help.strip().split("\\R+"))for(String part:line.strip().startsWith("? ")?new String[]{line}:line.split("(?<=[.!?])\\s+(?=[A-Z])")){
            String text=part.strip().replaceFirst("^[•-]\\s*","");
            if(text.isEmpty())continue;
            if(!text.matches(".*[.!?]$"))text+=".";
            result.add(text);
        }
        return List.copyOf(result);
    }
}
