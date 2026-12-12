import {Client,GatewayIntentBits,EmbedBuilder} from "discord.js";
import "dotenv/config";
const API=process.env.BACKEND_URL||"http://127.0.0.1:8443";const KEY=process.env.PLUGIN_API_KEY||"";
const get=async p=>{const r=await fetch(API+p,{headers:{"X-API-Key":KEY}});return r.json();};
const c=new Client({intents:[GatewayIntentBits.Guilds]});
const embed=(title,desc)=>new EmbedBuilder().setTitle(title).setDescription(desc).setColor(0x22d3ee).setFooter({text:"UniversalPresence - KingBrezz"});
const fmt=n=>Number(n||0).toLocaleString();
c.on("interactionCreate",async i=>{if(!i.isChatInputCommand())return;await i.deferReply();
 try{
  if(i.commandName==="presence"||i.commandName==="server"){const s=await get("/api/v1/server/status");await i.editReply({embeds:[embed(s.name||"Server","Status: **"+s.status+"**\nPlatform: "+(s.platform||"-")+"\nLast sync: "+(s.last_sync?new Date(s.last_sync).toLocaleString():"-"))]});}
  else if(i.commandName==="online"){const p=await get("/api/v1/server/players");await i.editReply({embeds:[embed("Online ("+p.players.length+")",p.players.slice(0,20).map(x=>x.name).join(", ")||"No players")]});}
  else{const name=i.options.getString("name");const pr=await get("/api/v1/player/byname/"+encodeURIComponent(name));
    if(pr.error)return i.editReply("Player tidak ditemukan.");
    if(i.commandName==="player")await i.editReply({embeds:[embed(pr.name,"Status: **"+pr.status+"**\nWorld: "+(pr.world||"-")+"\nMode: "+(pr.gamemode||"-")+"\nSession: "+Math.floor((pr.session_seconds||0)/60)+"m\nLifetime: "+Number(pr.playtime_hours||0).toFixed(1)+"h")]});
    else await i.editReply({embeds:[embed(pr.name+" - Stats","Blocks broken: "+fmt(pr.blocks_broken)+"\nMob kills: "+fmt(pr.mob_kills)+"\nK/D: "+Number(pr.kd||0).toFixed(2)+"\nDistance: "+Number(pr.distance_km||0).toFixed(1)+" km\nBalance: $"+Math.round(pr.balance||0))]});}
 }catch(e){await i.editReply("Backend unreachable.");}});
c.login(process.env.DISCORD_BOT_TOKEN);
