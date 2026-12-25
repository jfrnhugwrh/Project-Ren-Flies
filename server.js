const http = require("http");

const PORT = Number(process.env.PORT) || 3000;
const HOST = "0.0.0.0";

const HTML = `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Ren Flies — Kotlin Android Preview</title>
  <style>
    * { box-sizing: border-box; margin: 0; padding: 0; }
    :root {
      --ink: #0E1019;
      --night: #0B132B;
      --indigo: #1C2541;
      --violet: #3A2D5F;
      --amber: #D96B43;
      --panel: #1A2542;
      --slate: #243359;
      --paper: #FFF8E1;
      --yellow: #FFD43B;
      --orange: #FF7A21;
      --cyan: #38BDF8;
      --green: #4ADE80;
      --red: #FF4D5A;
      --purple: #C084FC;
    }
    body {
      font-family: "Trebuchet MS", "Arial Black", system-ui, sans-serif;
      background: linear-gradient(180deg, var(--night) 0%, var(--indigo) 55%, var(--violet) 100%);
      color: var(--paper);
      min-height: 100vh;
      padding: 18px;
      display: flex;
      justify-content: center;
    }
    .wrap {
      width: 100%;
      max-width: 1080px;
      display: grid;
      grid-template-columns: minmax(300px, 400px) 1fr;
      gap: 20px;
      align-items: start;
    }
    @media (max-width: 820px) {
      .wrap { grid-template-columns: 1fr; }
    }
    .comic-box {
      background: var(--panel);
      border: 3.5px solid var(--ink);
      border-radius: 14px;
      box-shadow: 5px 5px 0 var(--ink);
      padding: 14px;
    }
    .title-plaque {
      display: inline-block;
      background: var(--yellow);
      color: var(--ink);
      border: 4px solid var(--ink);
      border-radius: 14px;
      box-shadow: 5px 5px 0 var(--ink);
      padding: 6px 18px;
      font-weight: 900;
      font-size: 26px;
      letter-spacing: 1px;
      margin-bottom: 10px;
    }
    .subtitle {
      font-size: 13px;
      color: var(--cyan);
      font-weight: 700;
      margin-bottom: 14px;
      line-height: 1.45;
    }
    .canvas-shell {
      position: relative;
      border: 4px solid var(--ink);
      border-radius: 16px;
      box-shadow: 6px 6px 0 var(--ink);
      overflow: hidden;
      background: var(--night);
      aspect-ratio: 9 / 16;
      max-height: 76vh;
      margin: 0 auto;
    }
    canvas {
      display: block;
      width: 100%;
      height: 100%;
      cursor: pointer;
      touch-action: manipulation;
    }
    .hud-row {
      display: flex;
      gap: 8px;
      flex-wrap: wrap;
      margin-top: 10px;
      justify-content: center;
    }
    button.cbtn {
      font-family: inherit;
      font-weight: 900;
      font-size: 12px;
      letter-spacing: 0.4px;
      border: 3px solid var(--ink);
      border-radius: 10px;
      box-shadow: 3px 3px 0 var(--ink);
      padding: 7px 12px;
      cursor: pointer;
      background: var(--yellow);
      color: var(--ink);
      transition: transform 0.08s ease;
    }
    button.cbtn:active { transform: translate(2px, 2px); box-shadow: 1px 1px 0 var(--ink); }
    button.cbtn.cyan { background: var(--cyan); }
    button.cbtn.purple { background: var(--purple); }
    button.cbtn.red { background: var(--red); color: #fff; }
    button.cbtn.green { background: var(--green); }
    button.cbtn.dark { background: var(--slate); color: var(--paper); }
    .stack { display: flex; flex-direction: column; gap: 14px; }
    h2 {
      font-size: 15px;
      font-weight: 900;
      color: var(--yellow);
      letter-spacing: 0.5px;
      margin-bottom: 8px;
    }
    .grid-skins {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(126px, 1fr));
      gap: 8px;
    }
    .skin-btn {
      text-align: left;
      padding: 8px 10px;
      border: 2.5px solid var(--ink);
      border-radius: 10px;
      box-shadow: 3px 3px 0 var(--ink);
      background: var(--slate);
      color: var(--paper);
      cursor: pointer;
      font-size: 11px;
      font-weight: 800;
    }
    .skin-btn.active { background: #1f4d3a; border-color: var(--green); color: var(--green); }
    .skin-btn:disabled { opacity: 0.45; cursor: not-allowed; }
    .list { font-size: 12px; line-height: 1.55; color: var(--paper); }
    .list li { margin-left: 18px; margin-bottom: 4px; }
    code {
      background: rgba(14,16,25,0.7);
      border: 1px solid #334770;
      border-radius: 5px;
      padding: 1px 5px;
      font-size: 11px;
      color: var(--yellow);
    }
    .pass-bar {
      width: 100%;
      height: 12px;
      background: var(--ink);
      border-radius: 6px;
      border: 2px solid var(--ink);
      overflow: hidden;
      margin: 6px 0;
    }
    .pass-fill {
      height: 100%;
      background: var(--yellow);
      transition: width 0.2s ease;
    }
    .note {
      font-size: 11px;
      color: #a8b5d1;
      line-height: 1.45;
    }
  </style>
</head>
<body>
  <div class="wrap">
    <div>
      <div class="canvas-shell">
        <canvas id="game" width="720" height="1280"></canvas>
      </div>
      <div class="hud-row">
        <button class="cbtn" id="btnStart">PLAY / RESTART</button>
        <button class="cbtn purple" id="btnBoss">TEST LVL 100 BOSS</button>
        <button class="cbtn cyan" id="btnEmote">EMOTE</button>
      </div>
    </div>

    <div class="stack">
      <div class="comic-box">
        <div class="title-plaque">REN FLIES</div>
        <div class="subtitle">
          Vanilla Node.js + HTML5 Canvas preview (zero React) so this container's dev server starts cleanly on port 3000. Your full <strong>Kotlin + Jetpack Compose</strong> Android project remains intact under <code>app/</code>.
        </div>
        <ul class="list">
          <li><strong>Level 100 boss bug fixed:</strong> <code>flap()</code> stays responsive during <code>BOSS_INTRO</code> &amp; <code>BOSS_CLEAR</code> with safe transition bounds, upper-arena non-blocking banner, and working boss retreat timer.</li>
          <li><strong>Comic-book art rework:</strong> Ink outlines, hard shadows, halftone sky, parallax skyline, riveted hazard pipes, mecha-owl Sky Warden boss, particles, callouts, and updated vector drawables.</li>
          <li><strong>Rebalanced power-ups:</strong> Shield (+6% wt/stack, +5 score at cap), Speed Boost (5s, 1.55×, rapid fire vs Boss), Berserker (6s, 205r vortex, 2× Boss dmg, +1 score per 3 absorbed bullets).</li>
          <li><strong>Build APK:</strong> Run <code>./gradlew testDebugUnitTest assembleDebug</code> locally or in GitHub Actions CI (no JDK/Android SDK in this web container).</li>
        </ul>
      </div>

      <div class="comic-box">
        <h2>WEARABLE SKINS &amp; EMOTES (MIRRORS Cosmetics.kt)</h2>
        <div style="display:flex; justify-content:space-between; align-items:center; gap:8px; flex-wrap:wrap;">
          <div style="font-size:12px; font-weight:800;" id="passLabel">Pass Level 1 · 0 XP</div>
          <div style="display:flex; gap:6px;">
            <button class="cbtn green" id="btnGainXp">+500 XP</button>
            <button class="cbtn red" id="btnResetPass">RESET LVL 1</button>
          </div>
        </div>
        <div class="pass-bar"><div class="pass-fill" id="passFill" style="width:0%"></div></div>
        <div class="grid-skins" id="skinGrid"></div>
        <div class="hud-row" style="justify-content:flex-start; margin-top:10px;" id="emoteGrid"></div>
      </div>

      <div class="comic-box">
        <h2>PREVIEW CONTROLS</h2>
        <p class="note">
          Click/tap the canvas (or press <code>Space</code>) to flap and fire at the Sky Warden boss.
          Try <strong>TEST LVL 100 BOSS</strong> to jump straight to score 100 and feel the fixed <code>BOSS_INTRO</code> control retention.
        </p>
      </div>
    </div>
  </div>

  <script>
    const SKINS = [
      { id:"classic", name:"Classic", lvl:1, body:"#FFD43B", shadow:"#E69F00", hi:"#FFF3B0", wing:"#FF7A21", wingS:"#C94B0A", beak:"#FF5C28", acc:"#FFFFFF", gear:"none" },
      { id:"crimson", name:"Crimson", lvl:4, body:"#E53935", shadow:"#9B1515", hi:"#FF8A80", wing:"#7B1113", wingS:"#420608", beak:"#FFC107", acc:"#FFD54F", gear:"headband" },
      { id:"midnight", name:"Midnight", lvl:7, body:"#283593", shadow:"#13194F", hi:"#5C6BC0", wing:"#1A237E", wingS:"#0A0F33", beak:"#4FC3F7", acc:"#00E5FF", gear:"visor" },
      { id:"golden", name:"Golden", lvl:10, body:"#FFC400", shadow:"#B8860B", hi:"#FFF59D", wing:"#FFA000", wingS:"#9C5700", beak:"#FF6D00", acc:"#FF1744", gear:"crown" },
      { id:"neon", name:"Neon", lvl:13, body:"#00E676", shadow:"#008B46", hi:"#B9F6CA", wing:"#00B8D4", wingS:"#006978", beak:"#FFEA00", acc:"#FFEA00", gear:"stripe" },
      { id:"phoenix", name:"Phoenix", lvl:16, body:"#FF6D00", shadow:"#B71C1C", hi:"#FFE082", wing:"#FF3D00", wingS:"#8E0000", beak:"#FFD600", acc:"#FFEA00", gear:"flame" },
      { id:"platinum", name:"Platinum", lvl:19, body:"#CFD8DC", shadow:"#78909C", hi:"#FFFFFF", wing:"#90CAF9", wingS:"#426B8A", beak:"#FFA726", acc:"#40C4FF", gear:"goggles" },
      { id:"legend", name:"Legend", lvl:20, body:"#212136", shadow:"#0C0C18", hi:"#4A4A75", wing:"#AA00FF", wingS:"#4A148C", beak:"#FFD740", acc:"#FFD740", gear:"halo" }
    ];
    const EMOTES = [
      { id:"wave", name:"Wave", lvl:2, text:"HI!", bg:"#FFF8E1", fg:"#11131C" },
      { id:"flap", name:"Flap", lvl:5, text:"WHOOSH!", bg:"#E3F2FD", fg:"#0D47A1" },
      { id:"spin", name:"Spin", lvl:8, text:"ZOOM!", bg:"#F3E5F5", fg:"#4A148C" },
      { id:"taunt", name:"Taunt", lvl:11, text:"HA!", bg:"#FFEBEE", fg:"#B71C1C" },
      { id:"victory", name:"Victory", lvl:14, text:"GG!", bg:"#FFFDE7", fg:"#E65100" },
      { id:"flex", name:"Flex", lvl:17, text:"POW!", bg:"#E8F5E9", fg:"#1B5E20" }
    ];
    const STEPS = [0,100,150,250,300,400,500,500,600,700,900,1000,1100,1200,1300,1400,1500,1600,1700,1800];
    const THRESH = [];
    { let s = 0; for (let i = 0; i < 20; i++) { s += STEPS[i]; THRESH.push(s); } }

    const W = 720, H = 1280, GROUND_Y = 1180;
    const canvas = document.getElementById("game");
    const ctx = canvas.getContext("2d");

    let totalXp = 0;
    let skinId = "classic";
    let emoteId = "";
    let phase = "MENU"; // MENU, PLAYING, BOSS_INTRO, BOSS, BOSS_CLEAR, GAME_OVER
    let score = 0, nextMilestone = 100, phaseTimer = 0, scrollX = 0, t = 0;
    let bird = { x: 180, y: 640, vy: 0, r: 26, shield: 0, speedT: 0, berserkT: 0, invuln: 0, emoteT: 0 };
    let pipes = [], pBullets = [], bBullets = [], particles = [], callouts = [], boss = null, bulletCd = 0, pipeT = 1.2;

    function levelForXp(xp) {
      let lv = 1;
      for (let i = 0; i < THRESH.length; i++) if (xp >= THRESH[i]) lv = i + 1;
      return lv;
    }
    function currentSkin() {
      const lv = levelForXp(totalXp);
      const s = SKINS.find(k => k.id === skinId) || SKINS[0];
      return lv >= s.lvl ? s : SKINS[0];
    }
    function currentEmote() {
      const lv = levelForXp(totalXp);
      const e = EMOTES.find(k => k.id === emoteId);
      return e && lv >= e.lvl ? e : null;
    }

    function renderPassUI() {
      const lv = levelForXp(totalXp);
      const cur = THRESH[lv - 1];
      const next = THRESH[lv] ?? cur;
      const pct = lv >= 20 ? 100 : Math.max(0, Math.min(100, ((totalXp - cur) / (next - cur)) * 100));
      document.getElementById("passLabel").textContent = "Pass Level " + lv + " · " + totalXp + " XP";
      document.getElementById("passFill").style.width = pct + "%";

      const sg = document.getElementById("skinGrid");
      sg.innerHTML = "";
      SKINS.forEach(s => {
        const unlocked = lv >= s.lvl;
        const active = currentSkin().id === s.id;
        const b = document.createElement("button");
        b.className = "skin-btn" + (active ? " active" : "");
        b.disabled = !unlocked;
        b.textContent = (active ? "WEARING: " : "") + s.name + " (Lvl " + s.lvl + ")";
        b.onclick = () => { skinId = s.id; renderPassUI(); };
        sg.appendChild(b);
      });

      const eg = document.getElementById("emoteGrid");
      eg.innerHTML = "";
      EMOTES.forEach(e => {
        const unlocked = lv >= e.lvl;
        const active = currentEmote()?.id === e.id;
        const b = document.createElement("button");
        b.className = "cbtn " + (active ? "green" : "dark");
        b.disabled = !unlocked;
        b.style.opacity = unlocked ? "1" : "0.45";
        b.textContent = e.name + " (" + e.text + ")";
        b.onclick = () => { emoteId = active ? "" : e.id; bird.emoteT = 1.6; renderPassUI(); };
        eg.appendChild(b);
      });
    }

    function addCallout(x, y, text, bg, fg) {
      callouts.push({ x, y, text, bg, fg, life: 0.7, max: 0.7 });
    }
    function burst(x, y, color, n) {
      for (let i = 0; i < n; i++) {
        const a = Math.random() * Math.PI * 2;
        const spd = 70 + Math.random() * 200;
        particles.push({ x, y, vx: Math.cos(a)*spd, vy: Math.sin(a)*spd, r: 5 + Math.random()*5, color, life: 0.35 + Math.random()*0.25, max: 0.6 });
      }
    }

    function startRun() {
      score = 0; nextMilestone = 100; phaseTimer = 0; pipeT = 1.2;
      pipes = []; pBullets = []; bBullets = []; particles = []; callouts = []; boss = null;
      bird = { x: 180, y: 640, vy: -220, r: 26, shield: 0, speedT: 0, berserkT: 0, invuln: 0, emoteT: currentEmote() ? 1.5 : 0 };
      phase = "PLAYING";
    }
    function jumpToBoss() {
      startRun();
      score = 100; nextMilestone = 100;
      phase = "BOSS_INTRO"; phaseTimer = 2.5;
      addCallout(360, 420, "KEEP FLAPPING!", "#FFD43B", "#0E1019");
    }
    function flap() {
      if (phase === "MENU" || phase === "GAME_OVER") { startRun(); return; }
      bird.vy = -620;
      burst(bird.x - 16, bird.y + 8, currentSkin().wing, 3);
      if (phase === "BOSS" && boss && bulletCd <= 0) {
        bulletCd = bird.speedT > 0 ? 0.09 : 0.15;
        const dx = boss.x - bird.x, dy = boss.y - bird.y, len = Math.hypot(dx, dy) || 1;
        pBullets.push({ x: bird.x + 30, y: bird.y, vx: dx/len*840, vy: dy/len*840, r: bird.berserkT > 0 ? 14 : 10 });
      }
    }

    function update(dt) {
      t += dt;
      if (phase === "MENU" || phase === "GAME_OVER") {
        bird.y = 600 + Math.sin(t * 2.8) * 18;
        scrollX += 60 * dt;
        return;
      }
      scrollX += (phase === "PLAYING" ? 260 : 160) * dt;
      if (bird.emoteT > 0) bird.emoteT = Math.max(0, bird.emoteT - dt);
      if (bird.invuln > 0) bird.invuln = Math.max(0, bird.invuln - dt);
      if (bulletCd > 0) bulletCd = Math.max(0, bulletCd - dt);

      const grav = 1900 * (bird.speedT > 0 ? 0.8 : 1) * (1 + bird.shield * 0.06);
      bird.vy = Math.min(1000, bird.vy + grav * dt);
      bird.y += bird.vy * dt;

      const safeBounds = phase === "BOSS_INTRO" || phase === "BOSS_CLEAR";
      if (bird.y - bird.r < 0) {
        bird.y = bird.r;
        if (safeBounds) bird.vy = 120; else { phase = "GAME_OVER"; return; }
      }
      if (bird.y + bird.r >= GROUND_Y) {
        bird.y = GROUND_Y - bird.r;
        if (safeBounds) bird.vy = -140; else { phase = "GAME_OVER"; return; }
      }

      if (phase === "PLAYING") {
        pipeT -= dt;
        if (pipeT <= 0) {
          const gap = Math.max(330, 430 - score);
          const cy = 280 + Math.random() * 580;
          pipes.push({ x: W + 96, cy, gap, w: 96, scored: false });
          pipeT = 380 / 260;
        }
        pipes.forEach(p => {
          p.x -= 260 * dt;
          if (!p.scored && p.x + p.w < bird.x - bird.r) {
            p.scored = true; score++;
            if (score >= nextMilestone) { phase = "BOSS_INTRO"; phaseTimer = 2.5; pipes = []; }
          }
          const inX = bird.x + bird.r > p.x && bird.x - bird.r < p.x + p.w;
          const hitTop = bird.y - bird.r < p.cy - p.gap / 2;
          const hitBot = bird.y + bird.r > p.cy + p.gap / 2;
          if (inX && (hitTop || hitBot) && bird.invuln <= 0) {
            phase = "GAME_OVER";
            totalXp += score + 50;
            renderPassUI();
          }
        });
        pipes = pipes.filter(p => p.x + p.w > -10);
      } else if (phase === "BOSS_INTRO") {
        phaseTimer -= dt;
        if (phaseTimer <= 0) {
          boss = { x: W + 120, y: 640, r: 62, hp: 13, maxHp: 13, shield: 4.5, state: "ENTER", fireT: 0.9, hitT: 0, encT: 25 };
          phase = "BOSS";
          bird.invuln = 0.6;
        }
      } else if (phase === "BOSS" && boss) {
        if (boss.hitT > 0) boss.hitT -= dt;
        if (boss.state === "ENTER") {
          boss.x -= 320 * dt;
          if (boss.x <= 560) { boss.x = 560; boss.state = "FIGHT"; }
        } else {
          boss.y = 640 + Math.sin(t * 1.6) * 90;
          boss.encT -= dt;
          if (boss.shield > 0) {
            boss.shield = Math.max(0, boss.shield - dt);
            if (boss.shield === 0) { addCallout(boss.x, boss.y - 70, "SHATTER!", "#38BDF8", "#0E1019"); burst(boss.x, boss.y, "#38BDF8", 16); }
          }
          boss.fireT -= dt;
          if (boss.fireT <= 0) {
            boss.fireT = 1.8;
            for (let i = -2; i <= 2; i++) {
              const base = Math.atan2(bird.y - boss.y, bird.x - boss.x) + i * 0.16;
              bBullets.push({ x: boss.x, y: boss.y, vx: Math.cos(base)*250, vy: Math.sin(base)*250, r: 11 });
            }
          }
        }
        pBullets.forEach(b => { b.x += b.vx*dt; b.y += b.vy*dt; });
        pBullets = pBullets.filter(b => {
          if (Math.hypot(b.x - boss.x, b.y - boss.y) < b.r + boss.r) {
            if (boss.shield <= 0) {
              boss.hp -= 1; boss.hitT = 0.12;
              addCallout(boss.x - 20, b.y, "POW!", "#FFD43B", "#0E1019");
              burst(b.x, b.y, "#FFD43B", 6);
              if (boss.hp <= 0) {
                score += 25; nextMilestone += 100; totalXp += 250; renderPassUI();
                burst(boss.x, boss.y, "#FFD43B", 24);
                addCallout(boss.x, boss.y, "KO!", "#FFD43B", "#0E1019");
                boss = null; bBullets = []; pBullets = [];
                phase = "BOSS_CLEAR"; phaseTimer = 2.0;
                bird.emoteT = 1.8;
              }
            }
            return false;
          }
          return b.x < W + 40 && b.y > -40 && b.y < H + 40;
        });
        bBullets.forEach(b => { b.x += b.vx*dt; b.y += b.vy*dt; });
        bBullets = bBullets.filter(b => {
          if (Math.hypot(b.x - bird.x, b.y - bird.y) < b.r + bird.r && bird.invuln <= 0) {
            phase = "GAME_OVER";
            totalXp += score + 50;
            renderPassUI();
            return false;
          }
          return b.x > -40 && b.x < W + 40 && b.y > -40 && b.y < H + 40;
        });
      } else if (phase === "BOSS_CLEAR") {
        phaseTimer -= dt;
        if (phaseTimer <= 0) { phase = "PLAYING"; pipeT = 0.8; }
      }

      particles.forEach(p => { p.life -= dt; p.x += p.vx*dt; p.y += p.vy*dt; p.vy += 380*dt; });
      particles = particles.filter(p => p.life > 0);
      callouts.forEach(c => { c.life -= dt; c.y -= 50*dt; });
      callouts = callouts.filter(c => c.life > 0);
    }

    function drawBird(cx, cy, r, skin) {
      const tilt = Math.max(-0.45, Math.min(0.6, bird.vy * 0.0009));
      ctx.save(); ctx.translate(cx, cy); ctx.rotate(tilt);
      ctx.lineWidth = 4; ctx.strokeStyle = "#0E1019"; ctx.lineJoin = "round";
      // Tail
      ctx.fillStyle = skin.wingS;
      ctx.beginPath(); ctx.moveTo(-r*0.85, -r*0.1); ctx.lineTo(-r*1.5, -r*0.35); ctx.lineTo(-r*1.25, r*0.1); ctx.lineTo(-r*1.45, r*0.4); ctx.lineTo(-r*0.8, r*0.3); ctx.closePath(); ctx.fill(); ctx.stroke();
      // Body
      ctx.fillStyle = skin.body;
      ctx.beginPath(); ctx.ellipse(0, 0, r*1.06, r*0.96, 0, 0, Math.PI*2); ctx.fill(); ctx.stroke();
      // Highlight
      ctx.strokeStyle = skin.hi; ctx.lineWidth = 4;
      ctx.beginPath(); ctx.arc(-r*0.1, -r*0.15, r*0.62, Math.PI*1.12, Math.PI*1.6); ctx.stroke();
      // Gear
      ctx.strokeStyle = "#0E1019"; ctx.lineWidth = 3.2;
      if (skin.gear === "crown") {
        ctx.fillStyle = "#FFEA00";
        ctx.beginPath(); ctx.moveTo(-r*0.5, -r*0.82); ctx.lineTo(-r*0.55, -r*1.45); ctx.lineTo(-r*0.15, -r*1.1); ctx.lineTo(0, -r*1.6); ctx.lineTo(r*0.2, -r*1.1); ctx.lineTo(r*0.55, -r*1.45); ctx.lineTo(r*0.45, -r*0.82); ctx.closePath(); ctx.fill(); ctx.stroke();
      } else if (skin.gear === "headband") {
        ctx.fillStyle = skin.acc; ctx.fillRect(-r*0.95, -r*0.46, r*1.9, r*0.24); ctx.strokeRect(-r*0.95, -r*0.46, r*1.9, r*0.24);
      } else if (skin.gear === "flame") {
        ctx.fillStyle = "#FFEA00";
        ctx.beginPath(); ctx.moveTo(-r*0.4, -r*0.85); ctx.lineTo(0, -r*1.65); ctx.lineTo(r*0.2, -r*1.1); ctx.lineTo(r*0.45, -r*1.45); ctx.lineTo(r*0.5, -r*0.8); ctx.closePath(); ctx.fill(); ctx.stroke();
      } else if (skin.gear === "halo") {
        ctx.strokeStyle = skin.acc; ctx.lineWidth = 6;
        ctx.beginPath(); ctx.ellipse(0, -r*1.38, r*0.62, r*0.18, 0, 0, Math.PI*2); ctx.stroke();
      }
      // Wing
      ctx.strokeStyle = "#0E1019"; ctx.lineWidth = 3.8;
      const flap = Math.sin(t * 14) * 0.45;
      ctx.save(); ctx.translate(-r*0.12, r*0.1); ctx.rotate(flap);
      ctx.fillStyle = skin.wing;
      ctx.beginPath(); ctx.moveTo(r*0.15, -r*0.2); ctx.lineTo(-r*0.76, -r*0.05); ctx.lineTo(-r*0.62, r*0.28); ctx.lineTo(-r*0.3, r*0.52); ctx.lineTo(r*0.2, r*0.25); ctx.closePath(); ctx.fill(); ctx.stroke();
      ctx.restore();
      // Eye & beak
      ctx.fillStyle = "#fff"; ctx.beginPath(); ctx.arc(r*0.42, -r*0.24, r*0.34, 0, Math.PI*2); ctx.fill(); ctx.stroke();
      ctx.fillStyle = "#0E1019"; ctx.beginPath(); ctx.arc(r*0.5, -r*0.24, r*0.15, 0, Math.PI*2); ctx.fill();
      if (skin.gear === "visor") {
        ctx.fillStyle = "rgba(0,229,255,0.85)"; ctx.fillRect(r*0.05, -r*0.46, r*0.9, r*0.32); ctx.strokeRect(r*0.05, -r*0.46, r*0.9, r*0.32);
      }
      ctx.fillStyle = skin.beak;
      ctx.beginPath(); ctx.moveTo(r*0.78, -r*0.06); ctx.lineTo(r*1.55, r*0.14); ctx.lineTo(r*0.78, r*0.38); ctx.closePath(); ctx.fill(); ctx.stroke();
      ctx.restore();
    }

    function draw() {
      const grad = ctx.createLinearGradient(0, 0, 0, GROUND_Y);
      grad.addColorStop(0, "#0B132B"); grad.addColorStop(0.5, "#1C2541"); grad.addColorStop(0.85, "#3A2D5F"); grad.addColorStop(1, "#D96B43");
      ctx.fillStyle = grad; ctx.fillRect(0, 0, W, H);
      // Halftone
      for (let r = 0; r < 15; r++) {
        const fade = 1 - r / 15;
        ctx.fillStyle = "rgba(138,180,248," + (0.09 * fade) + ")";
        for (let c = 0; c < 20; c++) {
          ctx.beginPath(); ctx.arc(c * 38 + (r%2)*19, r * 38 + 20, 4.5 * fade, 0, Math.PI*2); ctx.fill();
        }
      }
      // Moon
      ctx.fillStyle = "#FFF3C4"; ctx.strokeStyle = "#0E1019"; ctx.lineWidth = 4;
      ctx.beginPath(); ctx.arc(580, 190, 56, 0, Math.PI*2); ctx.fill(); ctx.stroke();
      // Skyline
      const bw = 74, farShift = (scrollX * 0.25) % (bw * 8);
      const heights = [150,230,175,270,200,140,250,185];
      for (let x = -farShift - bw*2, i = 0; x < W + bw*2; x += bw, i++) {
        const h = heights[i % heights.length];
        ctx.fillStyle = "#151C36"; ctx.fillRect(x, GROUND_Y - h, bw+1, h);
        ctx.strokeStyle = "#0E1019"; ctx.lineWidth = 3; ctx.strokeRect(x, GROUND_Y - h, bw, h);
      }
      // Pipes
      pipes.forEach(p => {
        ctx.strokeStyle = "#0E1019"; ctx.lineWidth = 5;
        const drawShaft = (y, h) => {
          ctx.fillStyle = "#43A047"; ctx.fillRect(p.x, y, p.w, h);
          ctx.fillStyle = "#81C784"; ctx.fillRect(p.x+10, y, 20, h);
          ctx.fillStyle = "#1B5E20"; ctx.fillRect(p.x+p.w-26, y, 26, h);
          ctx.strokeRect(p.x, y, p.w, h);
        };
        const topB = p.cy - p.gap/2, botT = p.cy + p.gap/2;
        drawShaft(0, topB); drawShaft(botT, GROUND_Y - botT);
        ctx.fillStyle = "#2E7D32";
        ctx.fillRect(p.x - 10, topB - 38, p.w + 20, 38); ctx.strokeRect(p.x - 10, topB - 38, p.w + 20, 38);
        ctx.fillRect(p.x - 10, botT, p.w + 20, 38); ctx.strokeRect(p.x - 10, botT, p.w + 20, 38);
      });
      // Boss
      if (boss) {
        ctx.save(); ctx.translate(boss.x, boss.y);
        ctx.strokeStyle = "#0E1019"; ctx.lineWidth = 5;
        ctx.fillStyle = boss.hitT > 0 ? "#fff" : "#7E22CE";
        ctx.beginPath(); ctx.arc(0, 0, boss.r, 0, Math.PI*2); ctx.fill(); ctx.stroke();
        ctx.fillStyle = boss.shield > 0 ? "#38BDF8" : "#FF4D5A";
        ctx.beginPath(); ctx.arc(-22, -10, 12, 0, Math.PI*2); ctx.arc(22, -10, 12, 0, Math.PI*2); ctx.fill();
        ctx.fillStyle = "#1A1025"; ctx.fillRect(-28, 18, 56, 18); ctx.strokeRect(-28, 18, 56, 18);
        if (boss.shield > 0) {
          ctx.strokeStyle = "#38BDF8"; ctx.lineWidth = 8;
          ctx.beginPath(); ctx.arc(0, 0, boss.r + 18, 0, Math.PI*2); ctx.stroke();
        }
        ctx.restore();
      }
      // Bullets
      bBullets.forEach(b => { ctx.fillStyle="#FF4D5A"; ctx.strokeStyle="#0E1019"; ctx.lineWidth=3; ctx.beginPath(); ctx.arc(b.x,b.y,b.r,0,Math.PI*2); ctx.fill(); ctx.stroke(); });
      pBullets.forEach(b => { ctx.fillStyle="#FFD43B"; ctx.strokeStyle="#0E1019"; ctx.lineWidth=3; ctx.beginPath(); ctx.arc(b.x,b.y,b.r,0,Math.PI*2); ctx.fill(); ctx.stroke(); });
      // Ground
      ctx.fillStyle = "#43A047"; ctx.fillRect(0, GROUND_Y, W, 30);
      ctx.fillStyle = "#28423B"; ctx.fillRect(0, GROUND_Y + 30, W, H - GROUND_Y);
      ctx.strokeStyle = "#0E1019"; ctx.lineWidth = 6;
      ctx.beginPath(); ctx.moveTo(0, GROUND_Y); ctx.lineTo(W, GROUND_Y); ctx.stroke();
      // Bird
      drawBird(bird.x, bird.y, bird.r, currentSkin());
      // Emote bubble
      const em = currentEmote();
      if (bird.emoteT > 0 && em) {
        ctx.fillStyle = em.bg; ctx.strokeStyle = "#0E1019"; ctx.lineWidth = 4;
        ctx.fillRect(bird.x - 10, bird.y - 98, 130, 44); ctx.strokeRect(bird.x - 10, bird.y - 98, 130, 44);
        ctx.fillStyle = em.fg; ctx.font = "900 22px sans-serif"; ctx.textAlign = "center";
        ctx.fillText(em.text, bird.x + 55, bird.y - 68);
      }
      // Particles & callouts
      particles.forEach(p => { ctx.globalAlpha = Math.max(0, p.life/p.max); ctx.fillStyle = p.color; ctx.beginPath(); ctx.arc(p.x,p.y,p.r,0,Math.PI*2); ctx.fill(); ctx.globalAlpha = 1; });
      callouts.forEach(c => {
        ctx.globalAlpha = Math.max(0, c.life/c.max);
        ctx.fillStyle = c.bg; ctx.strokeStyle = "#0E1019"; ctx.lineWidth = 4;
        ctx.fillRect(c.x - 75, c.y - 22, 150, 38); ctx.strokeRect(c.x - 75, c.y - 22, 150, 38);
        ctx.fillStyle = c.fg; ctx.font = "900 22px sans-serif"; ctx.textAlign = "center"; ctx.fillText(c.text, c.x, c.y + 5);
        ctx.globalAlpha = 1;
      });
      // HUD
      ctx.fillStyle = "#1A2542"; ctx.strokeStyle = "#0E1019"; ctx.lineWidth = 4;
      ctx.fillRect(22, 22, 148, 72); ctx.strokeRect(22, 22, 148, 72);
      ctx.fillStyle = "#FFD43B"; ctx.font = "900 42px sans-serif"; ctx.textAlign = "left";
      ctx.fillText(String(score), 40, 72);
      if (phase === "BOSS_INTRO") {
        ctx.fillStyle = "#FF4D5A"; ctx.fillRect(150, 128, 420, 74); ctx.strokeRect(150, 128, 420, 74);
        ctx.fillStyle = "#FFF8E1"; ctx.font = "900 28px sans-serif"; ctx.textAlign = "center";
        ctx.fillText("⚠ BOSS INCOMING! ⚠", 360, 166);
        ctx.fillStyle = "#FFD43B"; ctx.font = "800 16px sans-serif";
        ctx.fillText("TAP TO KEEP FLAPPING", 360, 190);
      } else if (phase === "BOSS_CLEAR") {
        ctx.fillStyle = "#4ADE80"; ctx.fillRect(170, 128, 380, 62); ctx.strokeRect(170, 128, 380, 62);
        ctx.fillStyle = "#0E1019"; ctx.font = "900 28px sans-serif"; ctx.textAlign = "center";
        ctx.fillText("BOSS CLEARED! +25", 360, 169);
      } else if (phase === "BOSS" && boss) {
        ctx.fillStyle = "#1A2542"; ctx.fillRect(140, 122, 440, 48); ctx.strokeRect(140, 122, 440, 48);
        ctx.fillStyle = "#FF4D5A"; ctx.fillRect(152, 134, 416 * Math.max(0, boss.hp / boss.maxHp), 24);
      } else if (phase === "MENU" || phase === "GAME_OVER") {
        ctx.fillStyle = "rgba(14,16,25,0.68)"; ctx.fillRect(140, 480, 440, 170); ctx.strokeRect(140, 480, 440, 170);
        ctx.fillStyle = "#FFD43B"; ctx.font = "900 36px sans-serif"; ctx.textAlign = "center";
        ctx.fillText(phase === "MENU" ? "TAP TO PLAY" : "GAME OVER!", 360, 550);
        ctx.fillStyle = "#FFF8E1"; ctx.font = "700 20px sans-serif";
        ctx.fillText("Score: " + score + "  ·  Space / Tap", 360, 600);
      }
    }

    let last = performance.now();
    function loop(now) {
      const dt = Math.min(0.05, (now - last) / 1000); last = now;
      update(dt); draw(); requestAnimationFrame(loop);
    }
    canvas.addEventListener("pointerdown", e => { e.preventDefault(); flap(); });
    window.addEventListener("keydown", e => { if (e.code === "Space") { e.preventDefault(); flap(); } });
    document.getElementById("btnStart").onclick = startRun;
    document.getElementById("btnBoss").onclick = jumpToBoss;
    document.getElementById("btnEmote").onclick = () => { if (currentEmote()) bird.emoteT = 1.6; };
    document.getElementById("btnGainXp").onclick = () => { totalXp += 500; renderPassUI(); };
    document.getElementById("btnResetPass").onclick = () => { totalXp = 0; skinId = "classic"; emoteId = ""; renderPassUI(); };

    renderPassUI();
    requestAnimationFrame(loop);
  </script>
</body>
</html>`;

const server = http.createServer((req, res) => {
  if (req.url === "/health") {
    res.writeHead(200, { "Content-Type": "application/json" });
    res.end(JSON.stringify({ status: "ok", runtime: "node-vanilla-preview" }));
    return;
  }
  res.writeHead(200, { "Content-Type": "text/html; charset=utf-8" });
  res.end(HTML);
});

server.listen(PORT, HOST, () => {
  console.log(`Ren Flies plain Node.js preview server listening on http://${HOST}:${PORT}`);
});
