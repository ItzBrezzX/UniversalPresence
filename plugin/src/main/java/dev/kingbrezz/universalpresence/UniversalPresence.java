package dev.kingbrezz.universalpresence;
import org.bukkit.Bukkit;import org.bukkit.command.*;import org.bukkit.entity.*;import org.bukkit.event.*;import org.bukkit.event.block.*;import org.bukkit.event.entity.*;import org.bukkit.event.player.*;import org.bukkit.plugin.java.JavaPlugin;
import java.io.*;import java.nio.charset.StandardCharsets;import java.util.*;
public final class UniversalPresence extends JavaPlugin implements Listener{
  public UPConfig cfg;public Scheduler scheduler;public Storage storage;public Stats stats;public Sync sync;public Web web;
  public long started;public String platform="Bukkit";public int maxPlayers=20;
  public void onEnable(){started=System.currentTimeMillis();saveDefaultConfig();cfg=new UPConfig(this);platform=detectPlatform();maxPlayers=Bukkit.getMaxPlayers();
    scheduler=Scheduler.create(this);storage=new Storage(this);stats=new Stats(this);sync=new Sync(this);web=new Web(this);
    scheduler.async(()->{try{storage.init();stats.load();sync.start();web.start();sync.notify("startup",null);getLogger().info("UniversalPresence ready on "+platform+" - local web http://"+cfg.localBind+":"+cfg.localPort);}catch(Exception e){getLogger().severe("Startup failed: "+e);}});
    Bukkit.getPluginManager().registerEvents(this,this);
    scheduler.syncTimer(()->stats.tick(),20,20);
    scheduler.asyncTimer(()->{stats.flush();storage.purge(System.currentTimeMillis()-cfg.retentionDays*86400000L);},cfg.flushSec*1000L,cfg.flushSec*1000L);
    getLogger().info("UniversalPresence 1.0.0 by KingBrezz enabled ("+platform+").");}
  public void onDisable(){scheduler.async(()->sync.notify("shutdown",null));try{Thread.sleep(600);}catch(Exception ignored){}if(stats!=null)stats.flush();if(storage!=null)storage.close();if(web!=null)web.stop();if(sync!=null)sync.shutdown();if(scheduler!=null)scheduler.shutdown();}
  String detectPlatform(){String n=Bukkit.getServer().getClass().getName();if(Scheduler.folia())return"Folia";if(n.contains("Purpur"))return"Purpur";if(n.contains("Paper"))return"Paper";if(n.contains("Spigot"))return"Spigot";return"Bukkit";}
  public double tps(){try{Object r=Bukkit.getServer().getClass().getMethod("getTPS").invoke(Bukkit.getServer());if(r instanceof double[] a&&a.length>0)return a[0];}catch(Throwable ignored){}return 20.0;}
  public String resource(String path){try(InputStream in=getResource(path)){if(in==null)return null;return new String(in.readAllBytes(),StandardCharsets.UTF_8);}catch(IOException e){return null;}}
  Stats.Snap snap(Player pl){return new Stats.Snap(pl.getUniqueId(),pl.getName(),pl.getWorld().getName(),pl.getGameMode().name(),sync.balance(pl),System.currentTimeMillis());}
  @EventHandler public void onJoin(PlayerJoinEvent e){var s=snap(e.getPlayer());scheduler.async(()->stats.join(s));}
  @EventHandler public void onQuit(PlayerQuitEvent e){var s=snap(e.getPlayer());scheduler.async(()->stats.quit(s));}
  @EventHandler public void onBlockBreak(BlockBreakEvent e){if(e.isCancelled())return;UUID u=e.getPlayer().getUniqueId();String b=e.getBlock().getType().name();stats.touch(u);scheduler.async(()->stats.block(u,b,false));}
  @EventHandler public void onBlockPlace(BlockPlaceEvent e){if(e.isCancelled())return;UUID u=e.getPlayer().getUniqueId();String b=e.getBlock().getType().name();stats.touch(u);scheduler.async(()->stats.block(u,b,true));}
  @EventHandler public void onKill(EntityDeathEvent e){if(e.getEntity().getKiller()==null)return;UUID k=e.getEntity().getKiller().getUniqueId();boolean pvp=e.getEntity() instanceof Player;String type=e.getEntityType().name();scheduler.async(()->stats.kill(k,type,pvp));}
  @EventHandler public void onDeath(PlayerDeathEvent e){UUID u=e.getEntity().getUniqueId();String cause=e.getEntity().getLastDamageCause()!=null?e.getEntity().getLastDamageCause().getCause().name():"UNKNOWN";scheduler.async(()->stats.death(u,cause));}
  @EventHandler public void onMove(PlayerMoveEvent e){if(e.getTo()==null)return;if(e.getFrom().getBlockX()==e.getTo().getBlockX()&&e.getFrom().getBlockZ()==e.getTo().getBlockZ())return;stats.move(e.getPlayer(),e.getTo());}
  @EventHandler public void onWorld(PlayerChangedWorldEvent e){stats.world(e.getPlayer(),e.getPlayer().getWorld().getName());}
  @EventHandler public void onGamemode(PlayerGameModeChangeEvent e){stats.gamemode(e.getPlayer(),e.getNewGameMode().name());}
  @EventHandler public void onInteract(PlayerInteractEvent e){stats.touch(e.getPlayer().getUniqueId());}
  public boolean onCommand(CommandSender s,Command c,String label,String[] a){
    if(c.getName().equalsIgnoreCase("presence")){if(!(s instanceof Player pl)){s.sendMessage("Players only.");return true;}UUID u=pl.getUniqueId();if(a.length==0||a[0].equalsIgnoreCase("status")){Stats.P pr=stats.get(u);s.sendMessage("\u00a7bPresence: \u00a7f"+(pr!=null&&pr.hidden?"hidden":"visible"));return true;}if(a[0].equalsIgnoreCase("hide")){stats.hidden(u,true);s.sendMessage("\u00a7bYour presence is now hidden.");}else if(a[0].equalsIgnoreCase("show")){stats.hidden(u,false);s.sendMessage("\u00a7bYour presence is visible again.");}return true;}
    if(!c.getName().equalsIgnoreCase("up"))return false;
    if(a.length==0){s.sendMessage("\u00a7bUniversalPresence \u00a77by KingBrezz - /up status|reload|sync|web|token|delete");return true;}
    switch(a[0].toLowerCase()){
      case"status"->s.sendMessage("\u00a7bUP \u00a7f"+platform+" \u00a77| online \u00a7f"+stats.online().size()+"\u00a77 | profiles \u00a7f"+stats.all().size()+"\u00a77 | web \u00a7f"+(cfg.publicWeb?"public":"local")+"\u00a77 | vault \u00a7f"+sync.vaultName());
      case"reload"->{reloadConfig();cfg.reload();s.sendMessage("\u00a7bConfiguration reloaded.");}
      case"sync"->{scheduler.async(()->stats.flush());s.sendMessage("\u00a7bFlush queued.");}
      case"web"->s.sendMessage("\u00a7bWeb: \u00a7fhttp"+(cfg.tls?"s":"")+"://"+(cfg.publicWeb?cfg.publicBind:cfg.localBind)+":"+cfg.localPort+(cfg.publicWeb?" (public)":" (local)"));
      case"token"->{if(!s.hasPermission("up.admin"))return true;s.sendMessage("\u00a7bAdmin token: \u00a7f"+cfg.adminToken);}
      case"delete"->{if(a.length<2){s.sendMessage("\u00a7c/up delete <uuid>");return true;}try{UUID u=UUID.fromString(a[1]);storage.deletePlayer(u.toString());stats.all().removeIf(pr->pr.uuid.equals(u));s.sendMessage("\u00a7bPlayer data deleted (all tables).");}catch(Exception e){s.sendMessage("\u00a7cInvalid UUID.");}}
      default->s.sendMessage("\u00a7cUnknown subcommand.");}
    return true;}
  public static final class UPConfig{
    public final UniversalPresence p;public String serverId,displayName,slug,address,description,localBind,publicBind,baseUrl,adminToken,tlsStore,tlsPass,dbFile,syncEndpoint,syncKey,webhook,embedColor;
    public boolean localWeb,publicWeb,injectToken,publicRead,tls,syncEnabled,trackWorld,trackGamemode,trackBlocks,trackCombat,trackMovement,trackEconomy,bot,nJoin,nLeave,nStart,nStop,pubPage,showPlayers,showWorlds,showGamemode,showUptime,showTps,showMotd,showEconomy,showStats,allowLookup,debug;
    public int localPort,rateLimit,flushSec,retentionDays,syncInterval,syncTimeout,queueSize,backoffMax,afkSec,moveSampleMs;public List<String> cors;
    public UPConfig(UniversalPresence p){this.p=p;reload();}
    public void reload(){p.saveDefaultConfig();var c=p.getConfig();
      serverId=c.getString("server.id","");displayName=c.getString("server.display-name","My Server");slug=c.getString("server.public-slug","my-server");address=c.getString("server.public-address","");description=c.getString("server.description","");
      localWeb=c.getBoolean("web.local.enabled",true);localBind=c.getString("web.local.bind","127.0.0.1");localPort=c.getInt("web.local.port",8090);injectToken=c.getBoolean("web.local.inject-token",true);
      publicWeb=c.getBoolean("web.public.enabled",false);publicBind=c.getString("web.public.bind","0.0.0.0");baseUrl=c.getString("web.public.base-url","");publicRead=c.getBoolean("web.public.allow-public-read",true);
      adminToken=c.getString("web.admin-token","");cors=c.getStringList("web.cors-origins");rateLimit=c.getInt("web.rate-limit-per-min",120);
      tls=c.getBoolean("web.tls.enabled",false);tlsStore=c.getString("web.tls.keystore","");tlsPass=c.getString("web.tls.password","");
      dbFile=c.getString("storage.file","data/universalpresence.db");flushSec=c.getInt("storage.flush-interval-seconds",30);retentionDays=c.getInt("storage.retention-days",30);
      syncEnabled=c.getBoolean("sync.enabled",false);syncEndpoint=c.getString("sync.endpoint","");syncKey=c.getString("sync.api-key","");syncInterval=c.getInt("sync.interval-seconds",15);syncTimeout=c.getInt("sync.timeout-ms",5000);queueSize=c.getInt("sync.queue-size",512);backoffMax=c.getInt("sync.backoff-max-seconds",60);
      afkSec=c.getInt("tracking.afk-threshold-seconds",120);moveSampleMs=c.getInt("tracking.movement-sample-ms",2000);
      trackWorld=c.getBoolean("tracking.world",true);trackGamemode=c.getBoolean("tracking.gamemode",true);trackBlocks=c.getBoolean("tracking.blocks",true);trackCombat=c.getBoolean("tracking.combat",true);trackMovement=c.getBoolean("tracking.movement",true);trackEconomy=c.getBoolean("tracking.economy",true);
      webhook=c.getString("discord.webhook-url","");embedColor=c.getString("discord.embed-color","#22D3EE");bot=c.getBoolean("discord.backend-bot",false);nJoin=c.getBoolean("discord.notify-join",true);nLeave=c.getBoolean("discord.notify-leave",true);nStart=c.getBoolean("discord.notify-startup",true);nStop=c.getBoolean("discord.notify-shutdown",true);
      pubPage=c.getBoolean("privacy.public-page",true);showPlayers=c.getBoolean("privacy.show-players",true);showWorlds=c.getBoolean("privacy.show-worlds",false);showGamemode=c.getBoolean("privacy.show-gamemode",false);showUptime=c.getBoolean("privacy.show-uptime",true);showTps=c.getBoolean("privacy.show-tps",false);showMotd=c.getBoolean("privacy.show-motd",true);showEconomy=c.getBoolean("privacy.show-economy",false);showStats=c.getBoolean("privacy.show-stats",false);allowLookup=c.getBoolean("privacy.allow-lookup",true);debug=c.getBoolean("debug",false);
      if(serverId==null||serverId.isBlank()){serverId="srv_"+Long.toHexString(System.currentTimeMillis());c.set("server.id",serverId);}
      if(adminToken==null||adminToken.isBlank()){adminToken=token(32);c.set("web.admin-token",adminToken);p.getLogger().info("[Web] Admin token: "+adminToken);}
      p.saveConfig();}
    static String token(int n){String ch="ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";StringBuilder b=new StringBuilder();java.security.SecureRandom r=new java.security.SecureRandom();for(int i=0;i<n;i++)b.append(ch.charAt(r.nextInt(ch.length())));return b.toString();}
    public Map<String,Object> privacy(){Map<String,Object> m=new LinkedHashMap<>();m.put("public-page",pubPage);m.put("show-players",showPlayers);m.put("show-worlds",showWorlds);m.put("show-gamemode",showGamemode);m.put("show-uptime",showUptime);m.put("show-tps",showTps);m.put("show-motd",showMotd);m.put("show-economy",showEconomy);m.put("show-stats",showStats);m.put("allow-lookup",allowLookup);return m;}
  }
}
