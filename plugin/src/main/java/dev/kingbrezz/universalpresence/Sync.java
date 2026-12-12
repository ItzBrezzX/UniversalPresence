package dev.kingbrezz.universalpresence;
import org.bukkit.entity.Player;
import java.net.URI;import java.net.http.*;import java.time.Duration;import java.util.*;import java.util.concurrent.*;
public final class Sync{
  final UniversalPresence p;final HttpClient http;final ScheduledExecutorService ex=Executors.newSingleThreadScheduledExecutor(r->{Thread t=new Thread(r,"UP-Sync");t.setDaemon(true);return t;});
  volatile int backoff=1;volatile boolean vaultOk;volatile String vaultName="unavailable";Object economy;
  public Sync(UniversalPresence p){this.p=p;this.http=HttpClient.newBuilder().connectTimeout(Duration.ofMillis(p.cfg.syncTimeout)).build();}
  public void start(){hookVault();if(p.cfg.syncEnabled)ex.scheduleWithFixedDelay(this::flushOutbox,p.cfg.syncInterval,p.cfg.syncInterval,TimeUnit.SECONDS);}
  void hookVault(){try{if(p.getServer().getPluginManager().getPlugin("Vault")==null)return;var rsp=p.getServer().getServicesManager().getRegistration(Class.forName("net.milkbowl.vault.economy.Economy"));if(rsp!=null){economy=rsp.getProvider();vaultOk=true;vaultName=economy.getClass().getSimpleName();p.getLogger().info("Vault economy hooked: "+vaultName);}}catch(Throwable t){p.getLogger().info("Vault not available.");}}
  public String vaultName(){return vaultName;}
  public double balance(Player pl){if(!vaultOk)return 0;try{return (double)economy.getClass().getMethod("getBalance",org.bukkit.OfflinePlayer.class).invoke(economy,pl);}catch(Throwable t){return 0;}}
  public void notify(String type,String player){Map<String,Object> ev=new LinkedHashMap<>();ev.put("type",type);ev.put("player",player==null?"":player);ev.put("server",p.cfg.displayName);ev.put("ts",System.currentTimeMillis());p.storage.event(null,type,Json.write(ev));if(p.cfg.syncEnabled)p.storage.outbox(Json.write(Map.of("type",type,"server_id",p.cfg.serverId,"player",player==null?"":player,"ts",System.currentTimeMillis())));webhook(type,player);}
  public void pushProfile(Stats.P pr){if(!p.cfg.syncEnabled)return;Map<String,Object> m=new LinkedHashMap<>(pr.live(p.cfg.afkSec));p.storage.outbox(Json.write(Map.of("type","profile","server_id",p.cfg.serverId,"profile",m)));}
  void webhook(String type,String player){if(p.cfg.webhook==null||p.cfg.webhook.isBlank())return;if(type.equals("join")&&!p.cfg.nJoin)return;if(type.equals("leave")&&!p.cfg.nLeave)return;if(type.equals("startup")&&!p.cfg.nStart)return;if(type.equals("shutdown")&&!p.cfg.nStop)return;
    String title=switch(type){case"join"->"Player joined";case"leave"->"Player left";case"startup"->"Server online";case"shutdown"->"Server offline";default->type;};
    String desc=player==null||player.isBlank()?p.cfg.displayName:"**"+player+"** - "+p.cfg.displayName;int color=Integer.parseInt(p.cfg.embedColor.replace("#",""),16);
    String body=Json.write(Map.of("embeds",List.of(Map.of("title",title,"description",desc,"color",color,"footer",Map.of("text","UniversalPresence - KingBrezz")))));
    p.scheduler.async(()->post(p.cfg.webhook,body,null));}
  void flushOutbox(){var rows=p.storage.query("SELECT id,payload FROM outbox ORDER BY id LIMIT 32");if(rows.isEmpty()){backoff=1;return;}
    List<Object> evs=rows.stream().map(r->Json.parse(String.valueOf(r.get("payload")))).toList();
    String payload=Json.write(Map.of("server_id",p.cfg.serverId,"name",p.cfg.displayName,"platform",p.platform,"events",evs));
    boolean ok=post(p.cfg.syncEndpoint+"/api/v1/plugin/events",payload,p.cfg.syncKey);
    if(ok){for(var r:rows)p.storage.exec("DELETE FROM outbox WHERE id=?",r.get("id"));backoff=1;}
    else{backoff=Math.min(p.cfg.backoffMax,backoff*2);p.getLogger().warning("Backend unreachable - retry in "+backoff+"s");}}
  boolean post(String url,String body,String key){try{HttpRequest.Builder b=HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofMillis(p.cfg.syncTimeout)).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(body));if(key!=null&&!key.isBlank())b.header("X-API-Key",key);HttpResponse<String> r=http.send(b.build(),HttpResponse.BodyHandlers.ofString());return r.statusCode()>=200&&r.statusCode()<300;}catch(Exception e){return false;}}
  public void shutdown(){ex.shutdownNow();}
}
