package dev.kingbrezz.universalpresence;
import java.util.*;
public final class Json {
  public static String write(Object o){StringBuilder b=new StringBuilder();w(o,b);return b.toString();}
  private static void w(Object o,StringBuilder b){
    if(o==null){b.append("null");return;}
    if(o instanceof String s){q(s,b);return;}
    if(o instanceof Number||o instanceof Boolean){b.append(o);return;}
    if(o instanceof Map<?,?> m){b.append('{');boolean f=true;for(Map.Entry<?,?> e:m.entrySet()){if(!f)b.append(',');f=false;q(String.valueOf(e.getKey()),b);b.append(':');w(e.getValue(),b);}b.append('}');return;}
    if(o instanceof Iterable<?> it){b.append('[');boolean f=true;for(Object v:it){if(!f)b.append(',');f=false;w(v,b);}b.append(']');return;}
    if(o instanceof Object[] a){b.append('[');for(int i=0;i<a.length;i++){if(i>0)b.append(',');w(a[i],b);}b.append(']');return;}
    q(String.valueOf(o),b);}
  private static void q(String s,StringBuilder b){b.append('"');for(int i=0;i<s.length();i++){char c=s.charAt(i);switch(c){case '"'->b.append("\\\"");case '\\'->b.append("\\\\");case '\n'->b.append("\\n");case '\r'->b.append("\\r");case '\t'->b.append("\\t");default->{if(c<0x20)b.append(String.format("\\u%04x",(int)c));else b.append(c);}}}b.append('"');}
  public static Object parse(String s){return new P(s).v();}
  @SuppressWarnings("unchecked") public static Map<String,Object> obj(String s){Object o=parse(s);return o instanceof Map?(Map<String,Object>)o:new LinkedHashMap<>();}
  private static final class P{final String s;int i;P(String s){this.s=s;}
    void ws(){while(i<s.length()&&Character.isWhitespace(s.charAt(i)))i++;}
    Object v(){ws();if(i>=s.length())return null;char c=s.charAt(i);switch(c){case '{'->o();case '['->a();case '"'->s();case 't'->{i+=4;return true;}case 'f'->{i+=5;return false;}case 'n'->{i+=4;return null;}default->n();}return null;}
    Map<String,Object> o(){Map<String,Object> m=new LinkedHashMap<>();i++;ws();if(i<s.length()&&s.charAt(i)=='}'){i++;return m;}while(i<s.length()){ws();String k=s();ws();if(i<s.length())i++;m.put(k,v());ws();if(i<s.length()&&s.charAt(i)==','){i++;continue;}break;}ws();if(i<s.length()&&s.charAt(i)=='}')i++;return m;}
    List<Object> a(){List<Object> l=new ArrayList<>();i++;ws();if(i<s.length()&&s.charAt(i)==']'){i++;return l;}while(i<s.length()){l.add(v());ws();if(i<s.length()&&s.charAt(i)==','){i++;continue;}break;}ws();if(i<s.length()&&s.charAt(i)==']')i++;return l;}
    String s(){StringBuilder b=new StringBuilder();i++;while(i<s.length()){char c=s.charAt(i++);if(c=='"')break;if(c=='\\'&&i<s.length()){char e=s.charAt(i++);switch(e){case 'n'->b.append('\n');case 't'->b.append('\t');case 'r'->b.append('\r');case 'u'->{if(i+4<=s.length()){b.append((char)Integer.parseInt(s.substring(i,i+4),16));i+=4;}}default->b.append(e);}}else b.append(c);}return b.toString();}
    Object n(){int st=i;while(i<s.length()&&"0123456789+-.eE".indexOf(s.charAt(i))>=0)i++;String t=s.substring(st,i);try{return t.contains(".")||t.contains("e")?Double.parseDouble(t):Long.parseLong(t);}catch(Exception e){return t;}}}
}
