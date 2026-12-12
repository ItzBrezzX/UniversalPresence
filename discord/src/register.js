import {REST,Routes,SlashCommandBuilder} from "discord.js";
import "dotenv/config";
const cmds=[
  new SlashCommandBuilder().setName("presence").setDescription("Live server status"),
  new SlashCommandBuilder().setName("server").setDescription("Server information"),
  new SlashCommandBuilder().setName("online").setDescription("Online players"),
  new SlashCommandBuilder().setName("player").setDescription("Player profile").addStringOption(o=>o.setName("name").setDescription("Username").setRequired(true)),
  new SlashCommandBuilder().setName("stats").setDescription("Player statistics").addStringOption(o=>o.setName("name").setDescription("Username").setRequired(true))
].map(c=>c.toJSON());
const rest=new REST({version:"10"}).setToken(process.env.DISCORD_BOT_TOKEN);
await rest.put(Routes.applicationGuildCommands(process.env.DISCORD_APP_ID,process.env.DISCORD_GUILD_ID),{body:cmds});
console.log("registered");
