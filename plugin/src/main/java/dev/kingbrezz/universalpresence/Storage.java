package dev.kingbrezz.universalpresence;
import java.io.File;import java.sql.*;import java.util.*;import java.util.concurrent.*;
public final class Storage implements AutoCloseable{
  final UniversalPresence p;final File file;final ExecutorService writes;volatile Connection wc;volatile boolean ready;
  public Storage(UniversalPresence p){this.p=p;this.file=new File(p.getDataFolder(),p.cfg.dbFile);this.writes=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"UP-DB");t.setDaemon(true);return t;});}
  public void init()throws Exception{file.getParentFile().mkdirs();wc=DriverManager.getConnection("jdbc:sqlite:"+file.getAbsolutePath());
    try(Statement s=wc.createStatement()){s.execute("PRAGMA journal_mode=WAL");s.execute("PRAGMA synchronous=NORMAL");s.execute("PRAGMA busy_timeout=5000");}
    try(Statement s=wc.createStatement()){
      s.executeUpdate("CREATE TABLE IF NOT EXISTS players(uuid TEXT PRIMARY KEY,name TEXT,first_join INTEGER,last_seen INTEGER,online INTEGER DEFAULT 0,world TEXT,gamemode TEXT,hidden INTEGER DEFAULT 0)");
      s.executeUpdate("CREATE TABLE IF NOT EXISTS playtime(uuid TEXT,day TEXT,minutes REAL DEFAULT 0,PRIMARY KEY(uuid,day))");
      s.executeUpdate("CREATE TABLE IF NOT EXISTS blocks(uuid TEXT,block TEXT,broken INTEGER DEFAULT 0,placed INTEGER DEFAULT 0,PRIMARY KEY(uuid,block))");
      s.executeUpdate("CREATE TABLE IF NOT EXISTS combat(uuid TEXT,entity TEXT,kills INTEGER DEFAULT 0,PRIMARY KEY(uuid,entity))");
      s.executeUpdate("CREATE TABLE IF NOT EXISTS deaths(uuid TEXT,cause TEXT,count INTEGER DEFAULT 0,PRIMARY KEY(uuid,cause))");
      s.executeUpdate("CREATE TABLE IF NOT EXISTS movement(uuid TEXT,world TEXT,meters REAL DEFAULT 0,seconds REAL DEFAULT 0,PRIMARY KEY(uuid,world))");
      s.executeUpdate("CREATE TABLE IF NOT EXISTS economy(uuid TEXT PRIMARY KEY,balance REAL DEFAULT 0,earned REAL DEFAULT 0,spent REAL DEFAULT 0,updated INTEGER)");
      s.executeUpdate("CREATE TABLE IF NOT EXISTS sessions(id INTEGER PRIMARY KEY AUTOINCREMENT,uuid TEXT,start INTEGER,end INTEGER,world TEXT,gamemode TEXT)");
      s.executeUpdate("CREATE TABLE IF NOT EXISTS events(id INTEGER PRIMARY KEY AUTOINCREMENT,uuid TEXT,type TEXT,payload TEXT,ts INTEGER)");
      s.executeUpdate("CREATE TABLE IF NOT EXISTS outbox(id INTEGER PRIMARY KEY AUTOINCREMENT,payload TEXT,ts INTEGER,tries INTEGER DEFAULT 0)");
      s.executeUpdate("CREATE INDEX IF NOT EXISTS idx_events_ts ON events(ts)");}
    ready=true;}
  interface W{void run(Connection c)throws Exception;}
  void write(W r){if(!ready)return;writes.submit(()->{try{r.run(wc);}catch(Exception e){p.getLogger().warning("DB write: "+e.getMessage());}});}
  Connection read()throws SQLException{return DriverManager.getConnection("jdbc:sqlite:"+file.getAbsolutePath());}
  public void exec(String sql,Object... args){write(c->{try(PreparedStatement ps=c.prepareStatement(sql)){for(int i=0;i<args.length;i++)ps.setObject(i+1,args[i]);ps.executeUpdate();}});}
  public void player(String uuid,String name,long first,long last,boolean online,String world,String gm,boolean hidden){write(c->{try(PreparedStatement ps=c.prepareStatement("INSERT INTO players(uuid,name,first_join,last_seen,online,world,gamemode,hidden) VALUES(?,?,?,?,?,?,?,?) ON CONFLICT(uuid) DO UPDATE SET name=excluded.name,last_seen=excluded.last_seen,online=excluded.online,world=excluded.world,gamemode=excluded.gamemode,hidden=excluded.hidden")){ps.setString(1,uuid);ps.setString(2,name);ps.setLong(3,first);ps.setLong(4,last);ps.setInt(5,online?1:0);ps.setString(6,world);ps.setString(7,gm);ps.setInt(8,hidden?1:0);ps.executeUpdate();}});}
  public void playtime(String uuid,String day,double min){write(c->{try(PreparedStatement ps=c.prepareStatement("INSERT INTO playtime(uuid,day,minutes) VALUES(?,?,?) ON CONFLICT(uuid,day) DO UPDATE SET minutes=minutes+excluded.minutes")){ps.setString(1,uuid);ps.setString(2,day);ps.setDouble(3,min);ps.executeUpdate();}});}
  public void block(String uuid,String block,long br,long pl){write(c->{try(PreparedStatement ps=c.prepareStatement("INSERT INTO blocks(uuid,block,broken,placed) VALUES(?,?,?,?) ON CONFLICT(uuid,block) DO UPDATE SET broken=broken+excluded.broken,placed=placed+excluded.placed")){ps.setString(1,uuid);ps.setString(2,block);ps.setLong(3,br);ps.setLong(4,pl);ps.executeUpdate();}});}
  public void kill(String uuid,String entity){write(c->{try(PreparedStatement ps=c.prepareStatement("INSERT INTO combat(uuid,entity,kills) VALUES(?,?,1) ON CONFLICT(uuid,entity) DO UPDATE SET kills=kills+1")){ps.setString(1,uuid);ps.setString(2,entity);ps.executeUpdate();}});}
  public void death(String uuid,String cause){write(c->{try(PreparedStatement ps=c.prepareStatement("INSERT INTO deaths(uuid,cause,count) VALUES(?,?,1) ON CONFLICT(uuid,cause) DO UPDATE SET count=count+1")){ps.setString(1,uuid);ps.setString(2,cause);ps.executeUpdate();}});}
  public void move(String uuid,String world,double m,double sec){write(c->{try(PreparedStatement ps=c.prepareStatement("INSERT INTO movement(uuid,world,meters,seconds) VALUES(?,?,?,?) ON CONFLICT(uuid,world) DO UPDATE SET meters=meters+excluded.meters,seconds=seconds+excluded.seconds")){ps.setString(1,uuid);ps.setString(2,world);ps.setDouble(3,m);ps.setDouble(4,sec);ps.executeUpdate();}});}
  public void economy(String uuid,double bal,double earned,double spent){write(c->{try(PreparedStatement ps=c.prepareStatement("INSERT INTO economy(uuid,balance,earned,spent,updated) VALUES(?,?,?,?,?) ON CONFLICT(uuid) DO UPDATE SET balance=excluded.balance,earned=excluded.earned,spent=excluded.spent,updated=excluded.updated")){ps.setString(1,uuid);ps.setDouble(2,bal);ps.setDouble(3,earned);ps.setDouble(4,spent);ps.setLong(5,System.currentTimeMillis());ps.executeUpdate();}});}
  public void sessionStart(String uuid,long start,String world,String gm){write(c->{try(PreparedStatement ps=c.prepareStatement("INSERT INTO sessions(uuid,start,world,gamemode) VALUES(?,?,?,?)")){ps.setString(1,uuid);ps.setLong(2,start);ps.setString(3,world);ps.setString(4,gm);ps.executeUpdate();}});}
  public void sessionEnd(String uuid,long end){write(c->{try(PreparedStatement ps=c.prepareStatement("UPDATE sessions SET end=? WHERE uuid=? AND end IS NULL")){ps.setLong(1,end);ps.setString(2,uuid);ps.executeUpdate();}});}
  public void event(String uuid,String type,String payload){write(c->{try(PreparedStatement ps=c.prepareStatement("INSERT INTO events(uuid,type,payload,ts) VALUES(?,?,?,?)")){ps.setString(1,uuid);ps.setString(2,type);ps.setString(3,payload);ps.setLong(4,System.currentTimeMillis());ps.executeUpdate();}});}
  public void outbox(String payload){write(c->{try(PreparedStatement ps=c.prepareStatement("INSERT INTO outbox(payload,ts) VALUES(?,?)")){ps.setString(1,payload);ps.setLong(2,System.currentTimeMillis());ps.executeUpdate();}});}
  public void deletePlayer(String uuid){for(String tb:new String[]{"players","playtime","blocks","combat","deaths","movement","economy","sessions","events"})exec("DELETE FROM "+tb+" WHERE uuid=?",uuid);}
  public List<Map<String,Object>> query(String sql,Object... args){List<Map<String,Object>> out=new ArrayList<>();try(Connection c=read();PreparedStatement ps=c.prepareStatement(sql)){for(int i=0;i<args.length;i++)ps.setObject(i+1,args[i]);try(ResultSet rs=ps.executeQuery()){ResultSetMetaData md=rs.getMetaData();while(rs.next()){Map<String,Object> m=new LinkedHashMap<>();for(int i=1;i<=md.getColumnCount();i++)m.put(md.getColumnLabel(i),rs.getObject(i));out.add(m);}}}catch(Exception e){p.getLogger().warning("DB read: "+e.getMessage());}return out;}
  public void purge(long cutoff){exec("DELETE FROM events WHERE ts<"+cutoff);exec("DELETE FROM outbox WHERE ts<"+cutoff);}
  public void flush(){try{writes.submit(()->{}).get(10,TimeUnit.SECONDS);}catch(Exception ignored){}}
  public void close(){flush();writes.shutdownNow();try{if(wc!=null)wc.close();}catch(Exception ignored){}}
}
