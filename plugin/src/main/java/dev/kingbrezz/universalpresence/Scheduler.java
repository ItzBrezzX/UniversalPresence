package dev.kingbrezz.universalpresence;
import org.bukkit.Bukkit;import org.bukkit.entity.Player;import org.bukkit.plugin.Plugin;
import java.util.concurrent.*;import java.util.function.Consumer;
public interface Scheduler {
  void sync(Runnable r);void syncTimer(Runnable r,long d,long p);void async(Runnable r);void asyncTimer(Runnable r,long dMs,long pMs);
  void entity(Player pl,Runnable r);void shutdown();
  static Scheduler create(Plugin p){return folia()?new Folia(p):new BukkitSched(p);}
  static boolean folia(){try{Class.forName("io.papermc.paper.threadedregions.RegionizedServer");return true;}catch(Throwable t){return false;}}
  final class BukkitSched implements Scheduler{final Plugin p;final ExecutorService ex=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"UP-Async");t.setDaemon(true);return t;});
    BukkitSched(Plugin p){this.p=p;}
    public void sync(Runnable r){if(Bukkit.isPrimaryThread())r.run();else Bukkit.getScheduler().runTask(p,r);}
    public void syncTimer(Runnable r,long d,long per){Bukkit.getScheduler().runTaskTimer(p,r,d,per);}
    public void async(Runnable r){ex.submit(r);}
    public void asyncTimer(Runnable r,long d,long per){Bukkit.getScheduler().runTaskTimerAsynchronously(p,r,Math.max(1,d/50),Math.max(1,per/50));}
    public void entity(Player pl,Runnable r){sync(r);}
    public void shutdown(){ex.shutdownNow();Bukkit.getScheduler().cancelTasks(p);}}
  final class Folia implements Scheduler{final Plugin p;final Object global,async;final ExecutorService ex=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"UP-Async");t.setDaemon(true);return t;});
    Folia(Plugin p){this.p=p;Object g=null,a=null;try{Object s=Bukkit.getServer();g=s.getClass().getMethod("getGlobalRegionScheduler").invoke(s);a=s.getClass().getMethod("getAsyncScheduler").invoke(s);}catch(Throwable t){p.getLogger().warning("Folia reflection: "+t);}global=g;async=a;}
    void call(Object sched,String m,Runnable r,long d,long per,TimeUnit u){try{Consumer<Object> c=t->r.run();
      if(m.equals("run"))sched.getClass().getMethod("run",Plugin.class,Consumer.class).invoke(sched,p,c);
      else if(u==null)sched.getClass().getMethod("runAtFixedRate",Plugin.class,Consumer.class,long.class,long.class).invoke(sched,p,c,d,per);
      else sched.getClass().getMethod("runAtFixedRate",Plugin.class,Consumer.class,long.class,long.class,TimeUnit.class).invoke(sched,p,c,d,per,u);
    }catch(Throwable t){ex.submit(r);}}
    public void sync(Runnable r){if(global!=null)call(global,"run",r,0,0,null);else ex.submit(r);}
    public void syncTimer(Runnable r,long d,long per){if(global!=null)call(global,"f",r,Math.max(1,d),Math.max(1,per),null);else ex.submit(r);}
    public void async(Runnable r){if(async!=null)call(async,"run",r,0,0,null);else ex.submit(r);}
    public void asyncTimer(Runnable r,long d,long per){if(async!=null)call(async,"f",r,Math.max(1,d),Math.max(1,per),TimeUnit.MILLISECONDS);else ex.submit(r);}
    public void entity(Player pl,Runnable r){try{Object sc=pl.getClass().getMethod("getScheduler").invoke(pl);Consumer<Object> c=t->r.run();sc.getClass().getMethod("run",Plugin.class,Consumer.class,Runnable.class).invoke(sc,p,c,null);}catch(Throwable t){ex.submit(r);}}
    public void shutdown(){ex.shutdownNow();try{if(global!=null)global.getClass().getMethod("cancelTasks",Plugin.class).invoke(global,p);if(async!=null)async.getClass().getMethod("cancelTasks",Plugin.class).invoke(async,p);}catch(Throwable ignored){}}}
}
