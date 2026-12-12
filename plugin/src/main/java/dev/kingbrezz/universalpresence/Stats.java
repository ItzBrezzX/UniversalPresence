package dev.kingbrezz.universalpresence;
import org.bukkit.Bukkit;import org.bukkit.Location;import org.bukkit.entity.Player;
import java.util.*;import java.util.concurrent.ConcurrentHashMap;
public final class Stats{
  public record Snap(UUID uuid,String name,String world,String gm,double balance,long lastSeen){}
  public static final class P{public final UUID uuid;public volatile String name,world="world",gm="SURVIVAL";public volatile long firstJoin,lastSeen,sessionStart,lastAction,lastMove;public volatile boolean online,hidden;
    public volatile double playMs,todayMs,broken,placed,mobs,pvp,deaths,dist,balance,earned,spent,dPlay,dDist;public volatile Location lastLoc;
    P(UUID u,String n){uuid=u;name=n;firstJoin=lastSeen=lastAction=System.currentTimeMillis();}
    public String status(int afk){if(!online)return"offline";long idle=System.currentTimeMillis()-lastAction;return idle>afk*1000L?"afk":idle<20000?"ingame":"online";}
    public Map<String,Object> live(int afk){Map<String,Object> m=new LinkedHashMap<>();m.put("uuid",uuid.toString());m.put("name",name);m.put("status",status(afk));m.put("online",online);m.put("world",world);m.put("gamemode",gm);m.put("hidden",hidden);m.put("session_seconds",online?(System.currentTimeMillis()-sessionStart)/1000:0);m.put("playtime_hours",playMs/3600000.0);m.put("blocks_broken",(long)broken);m.put("blocks_placed",(long)placed);m.put("mob_kills",(long)mobs);m.put("player_kills",(long)pvp);m.put("deaths",(long)deaths);m.put("kd",deaths>0?pvp/deaths:pvp);m.put("distance_km",dist/1000.0);m.put("balance",balance);m.put("last_seen",lastSeen);return m;}}
  final UniversalPresence p;final Map<UUID,P> map=new ConcurrentHashMap<>();
  public Stats(UniversalPresence p){this.p=p;}
  static long L(Object o){return o instanceof Number n?n.longValue():0;}static double D(Object o){return o instanceof Number n?n.doubleValue():0;}
  public void load(){
    for(var r:p.storage.query("SELECT * FROM players")){UUID u=UUID.fromString(String.valueOf(r.get("uuid")));P pr=new P(u,String.valueOf(r.get("name")));pr.firstJoin=L(r.get("first_join"));pr.lastSeen=L(r.get("last_seen"));pr.hidden=L(r.get("hidden"))==1;pr.world=String.valueOf(r.getOrDefault("world","world"));pr.gm=String.valueOf(r.getOrDefault("gamemode","SURVIVAL"));map.put(u,pr);}
    for(var r:p.storage.query("SELECT uuid,SUM(minutes)*60000 ms FROM playtime GROUP BY uuid")){P pr=map.get(UUID.fromString(String.valueOf(r.get("uuid"))));if(pr!=null)pr.playMs=D(r.get("ms"));}
    for(var r:p.storage.query("SELECT uuid,SUM(broken) b,SUM(placed) pl FROM blocks GROUP BY uuid")){P pr=map.get(UUID.fromString(String.valueOf(r.get("uuid"))));if(pr!=null){pr.broken=D(r.get("b"));pr.placed=D(r.get("pl"));}}
    for(var r:p.storage.query("SELECT uuid,SUM(kills) k FROM combat GROUP BY uuid")){P pr=map.get(UUID.fromString(String.valueOf(r.get("uuid"))));if(pr!=null)pr.mobs=D(r.get("k"));}
    for(var r:p.storage.query("SELECT uuid,SUM(count) d FROM deaths GROUP BY uuid")){P pr=map.get(UUID.fromString(String.valueOf(r.get("uuid"))));if(pr!=null)pr.deaths=D(r.get("d"));}
    for(var r:p.storage.query("SELECT uuid,SUM(meters) m FROM movement GROUP BY uuid")){P pr=map.get(UUID.fromString(String.valueOf(r.get("uuid"))));if(pr!=null)pr.dist=D(r.get("m"));}
    for(var r:p.storage.query("SELECT * FROM economy")){P pr=map.get(UUID.fromString(String.valueOf(r.get("uuid"))));if(pr!=null){pr.balance=D(r.get("balance"));pr.earned=D(r.get("earned"));pr.spent=D(r.get("spent"));}}
    for(Player pl:Bukkit.getOnlinePlayers()){P pr=of(pl.getUniqueId(),pl.getName());pr.online=true;pr.sessionStart=System.currentTimeMillis();p.storage.sessionStart(pr.uuid.toString(),pr.sessionStart,pr.world,pr.gm);}
    p.getLogger().info("Loaded "+map.size()+" player profiles.");}
  public P of(UUID u,String name){return map.computeIfAbsent(u,k->{P pr=new P(k,name);p.storage.player(k.toString(),name,pr.firstJoin,pr.lastSeen,false,"world","SURVIVAL",false);return pr;});}
  public P get(UUID u){return map.get(u);}public Collection<P> all(){return map.values();}
  public List<P> online(){List<P> l=new ArrayList<>();for(P pr:map.values())if(pr.online)l.add(pr);return l;}
  public void join(Snap s){P pr=of(s.uuid(),s.name());pr.name=s.name();pr.online=true;pr.sessionStart=pr.lastAction=pr.lastSeen=s.lastSeen();pr.world=s.world();pr.gm=s.gm();pr.balance=s.balance();p.storage.sessionStart(pr.uuid.toString(),pr.sessionStart,pr.world,pr.gm);p.storage.player(pr.uuid.toString(),pr.name,pr.firstJoin,pr.lastSeen,true,pr.world,pr.gm,pr.hidden);p.storage.economy(pr.uuid.toString(),pr.balance,pr.earned,pr.spent);p.storage.event(pr.uuid.toString(),"join","{}");p.sync.notify("join",pr.name);p.sync.pushProfile(pr);}
  public void quit(Snap s){P pr=of(s.uuid(),s.name());pr.online=false;pr.lastSeen=s.lastSeen();pr.balance=s.balance();p.storage.sessionEnd(pr.uuid.toString(),pr.lastSeen);flushOne(pr);p.storage.player(pr.uuid.toString(),pr.name,pr.firstJoin,pr.lastSeen,false,pr.world,pr.gm,pr.hidden);p.storage.economy(pr.uuid.toString(),pr.balance,pr.earned,pr.spent);p.storage.event(pr.uuid.toString(),"leave","{}");p.sync.notify("leave",pr.name);p.sync.pushProfile(pr);}
  public void touch(UUID u){P pr=map.get(u);if(pr!=null)pr.lastAction=System.currentTimeMillis();}
  public void block(UUID u,String block,boolean placed){if(!p.cfg.trackBlocks)return;P pr=map.get(u);if(pr==null)return;pr.lastAction=System.currentTimeMillis();if(placed)pr.placed++;else pr.broken++;p.storage.block(pr.uuid.toString(),block,placed?0:1,placed?1:0);}
  public void kill(UUID u,String entity,boolean pvp){if(!p.cfg.trackCombat)return;P pr=map.get(u);if(pr==null)return;pr.lastAction=System.currentTimeMillis();if(pvp)pr.pvp++;else pr.mobs++;p.storage.kill(pr.uuid.toString(),entity);}
  public void death(UUID u,String cause){if(!p.cfg.trackCombat)return;P pr=map.get(u);if(pr==null)return;pr.deaths++;p.storage.death(pr.uuid.toString(),cause);}
  public void move(Player pl,Location to){if(!p.cfg.trackMovement)return;P pr=map.get(pl.getUniqueId());if(pr==null)return;long now=System.currentTimeMillis();if(now-pr.lastMove<p.cfg.moveSampleMs){pr.lastLoc=to;return;}double sec=(now-pr.lastMove)/1000.0;pr.lastMove=now;pr.lastAction=now;
    if(pr.lastLoc!=null&&pr.lastLoc.getWorld()!=null&&pr.lastLoc.getWorld()==to.getWorld()){double d=pr.lastLoc.distance(to);if(d>0&&d<64){pr.dist+=d;pr.dDist+=d;p.storage.move(pr.uuid.toString(),to.getWorld().getName(),d,sec);}}pr.lastLoc=to;}
  public void world(Player pl,String w){P pr=map.get(pl.getUniqueId());if(pr==null)return;pr.world=w;pr.lastAction=System.currentTimeMillis();p.storage.player(pr.uuid.toString(),pr.name,pr.firstJoin,pr.lastSeen,true,w,pr.gm,pr.hidden);p.storage.event(pr.uuid.toString(),"world",Json.write(Map.of("world",w)));}
  public void gamemode(Player pl,String gm){P pr=map.get(pl.getUniqueId());if(pr==null)return;pr.gm=gm;p.storage.player(pr.uuid.toString(),pr.name,pr.firstJoin,pr.lastSeen,true,pr.world,gm,pr.hidden);}
  public void hidden(UUID u,boolean h){P pr=map.get(u);if(pr==null)return;pr.hidden=h;p.storage.player(pr.uuid.toString(),pr.name,pr.firstJoin,pr.lastSeen,pr.online,pr.world,pr.gm,h);}
  public void tick(){for(P pr:map.values())if(pr.online){pr.playMs+=1000;pr.todayMs+=1000;pr.dPlay+=1000;}}
  public void flush(){for(P pr:map.values())flushOne(pr);}
  void flushOne(P pr){if(pr.dPlay>0){p.storage.playtime(pr.uuid.toString(),java.time.Instant.now().atZone(java.time.ZoneOffset.UTC).toLocalDate().toString(),pr.dPlay/60000.0);pr.dPlay=0;}pr.dDist=0;p.storage.player(pr.uuid.toString(),pr.name,pr.firstJoin,pr.lastSeen,pr.online,pr.world,pr.gm,pr.hidden);p.sync.pushProfile(pr);}
  public Map<String,Object> detail(UUID u){P pr=map.get(u);if(pr==null)return null;Map<String,Object> m=pr.live(p.cfg.afkSec);m.put("first_join",pr.firstJoin);m.put("last_seen",pr.lastSeen);String id=u.toString();
    m.put("top_broken",p.storage.query("SELECT block,broken FROM blocks WHERE uuid=? AND broken>0 ORDER BY broken DESC LIMIT 8",id));
    m.put("top_placed",p.storage.query("SELECT block,placed FROM blocks WHERE uuid=? AND placed>0 ORDER BY placed DESC LIMIT 8",id));
    m.put("by_mob",p.storage.query("SELECT entity,kills FROM combat WHERE uuid=? ORDER BY kills DESC LIMIT 10",id));
    m.put("deaths_by",p.storage.query("SELECT cause,count FROM deaths WHERE uuid=? ORDER BY count DESC LIMIT 8",id));
    m.put("by_world",p.storage.query("SELECT world,meters FROM movement WHERE uuid=? ORDER BY meters DESC",id));
    m.put("daily",p.storage.query("SELECT day,minutes FROM playtime WHERE uuid=? ORDER BY day DESC LIMIT 14",id));
    m.put("economy",Map.of("balance",pr.balance,"earned",pr.earned,"spent",pr.spent,"provider",p.sync.vaultName()));
    m.put("recent",p.storage.query("SELECT type,payload,ts FROM events WHERE uuid=? ORDER BY ts DESC LIMIT 20",id));return m;}
}
