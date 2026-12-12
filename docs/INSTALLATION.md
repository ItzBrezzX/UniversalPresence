# Installation
1. `cd plugin && mvn package` -> `target/UniversalPresence-1.0.0.jar`
2. Drop ke `plugins/`, start server. Console cetak local web URL + admin token.
3. Buka http://127.0.0.1:8090. Public: set `web.public.enabled: true` + reverse proxy HTTPS.
4. Optional backend+Discord:
   - `cd backend && cp .env.example .env && npm i && npm run migrate && npm start`
   - `cd discord && cp .env.example .env && npm i && npm run register && npm start`
