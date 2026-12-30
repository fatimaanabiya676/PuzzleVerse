/* PuzzleVerse front-end: it only DRAWS things and sends the player's moves to Java.
   All rules (answers, timers, scores, coins, unlocking, power-up effects) are decided by the Java server. */
const $ = s => document.querySelector(s), $$ = s => [...document.querySelectorAll(s)];
const QUIZ_CATS = ["English", "Mathematics", "IQ & Logic", "General Knowledge"];
const POWERUPS = [["Hint Bulb", "💡"], ["Extra Life", "❤️"], ["Magic Hand", "✋"], ["Power Bomb", "💣"]];
const GAME_NAMES = { "word-to-image": "Word to Image", "image-to-word": "Image to Word", "jigsaw": "Jigsaw Puzzle", "crossword": "Crossword", "quiz": "Quiz", "memory": "Memory Matrix" };

let token = localStorage.getItem("pv_session") || "", authMode = "login";
let gameType = "", difficulty = "", category = "All", level = 1;
let puzzle = null, timerId = null, timeLeft = 0, roundOver = true, inventory = {}, lastResult = null;
let getAnswer = () => "", extraState = () => ({}), onEffect = () => {};   // set by each game renderer

function api(path, data = {}) {
  return fetch(path, { method: "POST", headers: { "Content-Type": "application/x-www-form-urlencoded", "X-Session": token }, body: new URLSearchParams(data) })
    .then(async r => { const j = await r.json(); if (!r.ok) throw Error(j.error || "Something went wrong"); return j; });
}
function toast(t) { const e = $("#toast"); e.textContent = t; e.classList.add("show"); clearTimeout(toast.id); toast.id = setTimeout(() => e.classList.remove("show"), 2600); }
function esc(s) { return String(s).replace(/[&<>"']/g, c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c])); }
function show(id) {
  if (id !== "playView") clearInterval(timerId);
  ["authView", "dashboard", "difficultyView", "levelsView", "playView", "shopView"].forEach(x => $("#" + x).classList.toggle("hidden", x !== id));
}

/* ---------- login ---------- */
function showAuth(mode) {
  $("#loginBox").classList.toggle("hidden", mode !== "login");
  $("#signupBox").classList.toggle("hidden", mode !== "signup");
  if (mode === "signup") startSignup();
}
$("#toSignup").onclick = () => showAuth("signup");
$("#toLogin").onclick = () => showAuth("login");
$$("[data-eye]").forEach(b => b.onclick = () => { const i = $("#" + b.dataset.eye), hide = i.type === "password"; i.type = hide ? "text" : "password"; b.textContent = hide ? "\u{1F648}" : "\u{1F441}"; });
const remembered = localStorage.getItem("pv_user");
if (remembered) { $("#loginName").value = remembered; $("#rememberMe").checked = true; }
$("#loginForm").onsubmit = async e => {
  e.preventDefault(); $("#loginMsg").textContent = "";
  const btn = $("#loginSubmit"); btn.disabled = true; btn.textContent = "Logging in...";
  try {
    const r = await api("/api/login", { username: $("#loginName").value, password: $("#loginPass").value });
    if ($("#rememberMe").checked) localStorage.setItem("pv_user", $("#loginName").value.trim().toLowerCase()); else localStorage.removeItem("pv_user");
    token = r.token; localStorage.setItem("pv_session", token); $("#loginPass").value = ""; await dashboard();
  } catch (err) { $("#loginMsg").textContent = err.message; }
  btn.disabled = false; btn.textContent = "Log in";
};

/* ---------- sign-up wizard: 4 steps. The browser only shows steps, Java checks every rule. ---------- */
const STEP_NAMES = ["Username", "Password", "Your profile", "Review"];
let su = {}, avatarsLoaded = false, nameTimer, nameSeq = 0, passTimer, passSeq = 0;
async function startSignup() {
  su = { step: 1, name: "", nameOk: false, pass: "", passOk: false, confirm: "", avatar: "", emoji: "", display: "", fav: "" };
  ["suName", "suPass", "suConfirm", "suDisplay"].forEach(id => $("#" + id).value = "");
  $("#suNameMsg").textContent = ""; $("#signupMsg").textContent = ""; $("#matchMsg").textContent = ""; $("#strengthText").textContent = "";
  $("#meter").className = "meter"; $("#passRules").innerHTML = "";
  try {
    if (!avatarsLoaded) {
      const r = await api("/api/avatars");
      $("#avatarGrid").innerHTML = r.avatars.map(a => `<button type="button" class="avatar-pick" data-av="${a.id}" data-emoji="${a.emoji}" aria-label="${a.id}">${a.emoji}</button>`).join("");
      $("#suFav").innerHTML = '<option value="">No favourite yet</option>' + r.games.map(g => `<option>${esc(g)}</option>`).join("");
      $$(".avatar-pick").forEach(b => b.onclick = () => pickAvatar(b));
      avatarsLoaded = true;
    }
    pickAvatar($(".avatar-pick")); $("#suFav").value = "";
  } catch (e) { $("#signupMsg").textContent = e.message; }
  showStep(1);
}
function pickAvatar(b) { su.avatar = b.dataset.av; su.emoji = b.dataset.emoji; $$(".avatar-pick").forEach(x => x.classList.toggle("selected", x === b)); }
function stepReady() {
  if (su.step === 1) return su.nameOk;
  if (su.step === 2) return su.passOk && su.pass !== "" && su.pass === su.confirm;
  return true;
}
function updateNext() { $("#wizNext").disabled = !stepReady(); }
function showStep(n) {
  su.step = n;
  $$(".step").forEach(s => s.classList.toggle("active", +s.dataset.step === n));
  $("#stepFill").style.width = (n * 25) + "%";
  $("#stepLabel").textContent = "Step " + n + " of 4 \u00B7 " + STEP_NAMES[n - 1];
  $("#wizBack").classList.toggle("off", n === 1);
  $("#wizNext").textContent = n === 4 ? "Start playing" : "Next";
  $("#signupMsg").textContent = "";
  if (n === 2) checkPass();
  if (n === 4) {
    const shown = su.display.trim() || su.name;
    $("#reviewBox").innerHTML = `<div class="big">${su.emoji}</div><div><b>${esc(shown)}</b><small>Username: ${esc(su.name)}</small><small>Favourite game: ${esc(su.fav || "none yet")}</small></div>`;
  }
  updateNext();
}
$("#suName").oninput = () => {
  su.name = $("#suName").value.trim().toLowerCase(); su.nameOk = false; updateNext();
  const msg = $("#suNameMsg"); clearTimeout(nameTimer);
  if (!su.name) { msg.className = "field-msg"; msg.textContent = ""; return; }
  msg.className = "field-msg"; msg.textContent = "Checking...";
  const seq = ++nameSeq;
  nameTimer = setTimeout(async () => {
    try {
      const r = await api("/api/check-username", { username: su.name });
      if (seq !== nameSeq) return;
      su.nameOk = r.available; msg.className = "field-msg " + (r.available ? "ok" : "bad");
      msg.textContent = (r.available ? "\u2713 " : "\u2717 ") + r.message; updateNext();
    } catch (e) { msg.textContent = e.message; }
  }, 300);
};
function matchMsg() {
  const m = $("#matchMsg");
  if (!su.confirm) { m.className = "field-msg"; m.textContent = ""; return; }
  const same = su.confirm === su.pass;
  m.className = "field-msg " + (same ? "ok" : "bad"); m.textContent = same ? "\u2713 Passwords match" : "\u2717 Passwords do not match";
}
function checkPass() {
  su.pass = $("#suPass").value; su.confirm = $("#suConfirm").value; su.passOk = false; updateNext(); matchMsg();
  clearTimeout(passTimer); const seq = ++passSeq;
  passTimer = setTimeout(async () => {
    try {
      const r = await api("/api/check-password", { password: su.pass, username: su.name });
      if (seq !== passSeq) return;
      su.passOk = r.valid; $("#meter").className = "meter s" + r.strength; $("#strengthText").textContent = su.pass ? "Strength: " + r.label : "";
      $("#passRules").innerHTML = r.rules.map(x => `<li class="${x.ok ? "ok" : ""}">${esc(x.text)}</li>`).join("");
      updateNext();
    } catch (e) {}
  }, 200);
}
$("#suPass").oninput = checkPass;
$("#suConfirm").oninput = () => { su.confirm = $("#suConfirm").value; matchMsg(); updateNext(); };
$("#suDisplay").oninput = () => su.display = $("#suDisplay").value;
$("#suFav").onchange = () => su.fav = $("#suFav").value;
$("#wizBack").onclick = () => { if (su.step > 1) showStep(su.step - 1); };
$("#wizNext").onclick = async () => {
  if (su.step < 4) { showStep(su.step + 1); return; }
  const btn = $("#wizNext"); btn.disabled = true; btn.textContent = "Creating account...";
  try {
    const r = await api("/api/register", { username: su.name, password: su.pass, confirm: su.confirm, displayName: su.display, avatar: su.avatar, favorite: su.fav });
    token = r.token; localStorage.setItem("pv_session", token); await dashboard();
    toast("Welcome to PuzzleVerse! +" + r.welcomeCoins + " welcome coins");
  } catch (e) { $("#signupMsg").textContent = e.message; btn.textContent = "Start playing"; btn.disabled = false; }
};
$("#signupBox").onkeydown = e => { if (e.key === "Enter" && e.target.tagName !== "BUTTON") { e.preventDefault(); if (!$("#wizNext").disabled) $("#wizNext").click(); } };

async function loadProfile() {
  const p = await api("/api/me");
  $("#topUser").classList.remove("hidden");
  $("#username").textContent = p.displayName; $("#dashName").textContent = p.displayName; $("#avatar").textContent = p.avatar;
  $("#coins").textContent = p.coins; $("#dashCoins").textContent = p.coins;
  $("#dashCleared").textContent = p.clearedCount; $("#dashScore").textContent = p.totalScore;
  $$("[data-prog]").forEach(e => e.textContent = (p.progress[e.dataset.prog] || 0) + " / " + (e.dataset.prog === "Quiz" ? 800 : 200) + " levels");
  inventory = p.inventory || {}; renderInventory(inventory);
  return p;
}
async function dashboard() {
  try { await loadProfile(); show("dashboard"); }
  catch (e) { token = ""; localStorage.removeItem("pv_session"); show("authView"); }
}
$("#logout").onclick = async () => {
  try { await api("/api/logout"); } catch (e) {}
  token = ""; localStorage.removeItem("pv_session"); $("#topUser").classList.add("hidden"); showAuth("login"); show("authView");
};

/* ---------- dashboard -> difficulty -> levels ---------- */
$$(".game-card").forEach(b => b.onclick = () => {
  gameType = b.dataset.type; category = gameType === "quiz" ? "English" : "All";
  $("#difficultyTitle").innerHTML = `Choose difficulty for <span class="gradient">${esc(GAME_NAMES[gameType])}</span>.`;
  show("difficultyView");
});
$$("[data-diff]").forEach(b => b.onclick = () => { difficulty = b.dataset.diff; showLevels(); });
$$("[data-back]").forEach(b => b.onclick = () => {
  const target = b.dataset.back;
  if (target === "dashboard") { loadProfile().catch(() => {}); show("dashboard"); }
  else if (target === "levelsView") showLevels();   // ask Java again, so the newly cleared levels show up
  else show(target);
});

async function showLevels() {
  try {
    const r = await api("/api/levels", { type: gameType, category, difficulty });
    $("#levelEyebrow").textContent = (GAME_NAMES[gameType] + " · " + difficulty + (gameType === "quiz" ? " · " + category : "")).toUpperCase();
    $("#levelTitle").innerHTML = `Your <span class="gradient">${esc(difficulty)} journey.</span>`;
    $("#progressCount").textContent = r.cleared.length + " / " + r.total;
    $("#progressBar").style.width = (r.cleared.length * 2) + "%";
    const tabs = $("#catTabs");
    tabs.classList.toggle("hidden", gameType !== "quiz");
    tabs.innerHTML = QUIZ_CATS.map(c => `<button class="cat-tab ${c === category ? "active" : ""}" data-cat="${esc(c)}">${esc(c)}</button>`).join("");
    $$("[data-cat]").forEach(b => b.onclick = () => { category = b.dataset.cat; showLevels(); });
    let html = "";
    for (let i = 1; i <= r.total; i++) {
      const cleared = r.cleared.includes(i), open = i <= r.unlocked;
      html += `<button class="level ${cleared ? "cleared" : open ? "unlocked" : "locked"}" ${open ? `data-level="${i}"` : "disabled"} title="${cleared ? "Completed" : open ? "Play level" : "Clear the previous level first"}">${cleared ? "✓" : open ? i : "🔒"}</button>`;
    }
    $("#levelGrid").innerHTML = html;
    $$("[data-level]").forEach(b => b.onclick = () => startLevel(+b.dataset.level));
    show("levelsView");
  } catch (e) { toast(e.message); }
}

/* ---------- starting a level ---------- */
async function startLevel(n) {
  try {
    $("#resultModal").classList.add("hidden");
    puzzle = await api("/api/start", { type: gameType, category, difficulty, level: n });
    level = n; roundOver = false;
    $("#playPath").textContent = (puzzle.type + " · " + puzzle.difficulty).toUpperCase();
    $("#playLevel").textContent = "LEVEL " + String(level).padStart(2, "0") + " / 50";
    $("#playCategory").textContent = puzzle.type === "Quiz" ? puzzle.category.toUpperCase() : "";
    $("#qNumber").textContent = String(level).padStart(2, "0");
    $("#questionText").textContent = puzzle.prompt;
    $("#instruction").textContent = puzzle.instruction;
    $("#hintText").textContent = ""; $("#playFeedback").textContent = "";
    $("#submitAnswer").disabled = true;
    $("#submitAnswer").textContent = puzzle.kind === "jigsaw" || puzzle.kind === "crossword" ? "Check puzzle →" : "Submit answer →";
    $("#submitAnswer").classList.toggle("hidden", puzzle.kind === "memory");   // memory submits by itself when all pairs match
    updateAttempts(puzzle.attempts);
    const area = $("#playArea"); area.innerHTML = ""; extraState = () => ({}); onEffect = () => {};
    ({ choice: renderChoice, type: renderType, jigsaw: renderJigsaw, crossword: renderCrossword, memory: renderMemory })[puzzle.kind](area, puzzle);
    renderPowerBar();
    show("playView"); startTimer(puzzle.timer);
  } catch (e) { toast(e.message); }
}
function updateAttempts(n) { $("#attemptInfo").textContent = puzzle && (puzzle.kind === "choice" || puzzle.kind === "type") ? "❤ Attempts: " + n : ""; }
function startTimer(n) {
  clearInterval(timerId); timeLeft = n; $("#timer").textContent = timeLeft;
  timerId = setInterval(() => {
    timeLeft--; $("#timer").textContent = Math.max(0, timeLeft);
    if (timeLeft <= 0) { clearInterval(timerId); roundOver = true; $("#submitAnswer").disabled = true; showResult({ timeUp: true }); }
  }, 1000);
}

/* ---------- Game 1, 2 and 5: choice screens (Quiz, Word to Image, Image to Word) ---------- */
function renderChoice(area, p) {
  let selected = "";
  const emoji = p.optionStyle === "emoji";
  area.innerHTML = (p.word ? `<div class="big-word">${esc(p.word)}</div>` : "") + (p.picture ? `<div class="big-picture">${esc(p.picture)}</div>` : "") +
    `<div class="options ${emoji ? "emoji-grid" : ""}">` + p.options.map(o => `<button class="option ${emoji ? "pic" : ""}" data-id="${o.id}">${esc(o.text)}</button>`).join("") + "</div>";
  $$("#playArea .option").forEach(b => b.onclick = () => {
    if (roundOver) return;
    $$("#playArea .option").forEach(x => x.classList.remove("selected")); b.classList.add("selected");
    selected = b.dataset.id; $("#submitAnswer").disabled = false;
  });
  getAnswer = () => selected;
  onEffect = fx => {
    if (fx.effect === "remove") fx.ids.forEach(id => { const b = $(`#playArea .option[data-id="${id}"]`); if (b) { b.disabled = true; b.classList.add("removed"); if (selected === String(id)) { selected = ""; $("#submitAnswer").disabled = true; } } });
  };
  window.wrongChoice = () => { const b = $(`#playArea .option[data-id="${selected}"]`); if (b) { b.disabled = true; b.classList.remove("selected"); b.classList.add("wrong"); } selected = ""; $("#submitAnswer").disabled = true; };
}

/* ---------- Game 2 (Hard / Super Hard): type the word ---------- */
function renderType(area, p) {
  area.innerHTML = `<div class="big-picture">${esc(p.picture)}</div><div class="pattern" id="pattern">${esc(p.pattern)}</div><input id="typed" class="typed" autocomplete="off" placeholder="Type the word here">`;
  const input = $("#typed");
  input.oninput = () => $("#submitAnswer").disabled = !input.value.trim();
  input.onkeydown = e => { if (e.key === "Enter" && !$("#submitAnswer").disabled) $("#submitAnswer").click(); };
  setTimeout(() => input.focus(), 50);
  getAnswer = () => input.value;
  onEffect = fx => { if (fx.effect === "pattern") $("#pattern").textContent = fx.pattern; };
  window.wrongChoice = () => { input.value = ""; $("#submitAnswer").disabled = true; input.focus(); };
}

/* ---------- Game 3: Jigsaw with real drag and drop ---------- */
function renderJigsaw(area, p) {
  const { rows, cols } = p, n = rows * cols;
  const url = `url("data:image/svg+xml,${encodeURIComponent(p.svg)}")`;
  const slots = Array(n).fill(-1), locked = new Set();
  let held = -1;   // piece chosen by tapping (touch-friendly alternative to dragging)
  area.innerHTML = `<div class="jig-wrap"><div class="jig-board" id="jigBoard"></div><div class="jig-tray" id="jigTray"></div><div class="jig-preview hidden" id="jigPreview"></div></div>`;
  const board = $("#jigBoard"), tray = $("#jigTray"), preview = $("#jigPreview");
  const bw = Math.min(520, area.clientWidth || 520, window.innerWidth - 60), bh = Math.round(bw * 2 / 3);
  const pw = bw / cols, ph = bh / rows;
  board.style.cssText = `width:${bw}px;height:${bh}px;grid-template-columns:repeat(${cols},${pw}px);grid-template-rows:repeat(${rows},${ph}px)`;
  preview.style.cssText = `width:${bw}px;height:${bh}px;background-image:${url};background-size:100% 100%`;

  function pieceEl(id) {
    const r = Math.floor(id / cols), c = id % cols, d = document.createElement("div");
    d.className = "piece" + (held === id ? " held" : "") + (locked.has(id) ? " locked" : "");
    d.style.cssText = `width:${pw}px;height:${ph}px;background-image:${url};background-size:${cols * pw}px ${rows * ph}px;background-position:${-c * pw}px ${-r * ph}px`;
    d.draggable = !locked.has(id);
    d.ondragstart = e => { e.dataTransfer.setData("text/plain", String(id)); held = -1; };
    d.onclick = e => { e.stopPropagation(); if (locked.has(id)) return; held = held === id ? -1 : id; draw(); };
    return d;
  }
  function place(piece, slot) {
    if (locked.has(piece) || locked.has(slots[slot] === undefined ? -2 : slots[slot])) return;
    const old = slots.indexOf(piece); if (old >= 0) slots[old] = -1;
    slots[slot] = piece; held = -1; draw(); autoCheck();
  }
  function toTray(piece) { const old = slots.indexOf(piece); if (old >= 0 && !locked.has(piece)) slots[old] = -1; held = -1; draw(); }
  function draw() {
    board.innerHTML = ""; tray.innerHTML = "";
    for (let s = 0; s < n; s++) {
      const slot = document.createElement("div"); slot.className = "slot";
      slot.ondragover = e => e.preventDefault();
      slot.ondrop = e => { e.preventDefault(); place(+e.dataTransfer.getData("text/plain"), s); };
      slot.onclick = () => { if (held >= 0) place(held, s); };
      if (slots[s] >= 0) slot.appendChild(pieceEl(slots[s]));
      board.appendChild(slot);
    }
    puzzle.order.filter(id => !slots.includes(id)).forEach(id => tray.appendChild(pieceEl(id)));
    tray.ondragover = e => e.preventDefault();
    tray.ondrop = e => { e.preventDefault(); toTray(+e.dataTransfer.getData("text/plain")); };
    tray.onclick = () => { if (held >= 0) toTray(held); };
    $("#submitAnswer").disabled = slots.includes(-1) || roundOver;
  }
  let sentFull = "";
  function autoCheck() { const key = slots.join(","); if (!slots.includes(-1) && key !== sentFull && !roundOver) { sentFull = key; $("#submitAnswer").click(); } }
  draw();
  getAnswer = () => "";
  extraState = () => ({ placement: slots.join(",") });
  window.wrongChoice = () => {};
  onEffect = fx => {
    if (fx.effect === "preview") { preview.classList.remove("hidden"); setTimeout(() => preview.classList.add("hidden"), fx.ms); }
    if (fx.effect === "place") fx.moves.forEach(m => { const old = slots.indexOf(m.piece); if (old >= 0) slots[old] = -1; slots[m.slot] = m.piece; locked.add(m.piece); draw(); autoCheck(); });
  };
}

/* ---------- Game 4: Crossword with a real letter grid ---------- */
function renderCrossword(area, p) {
  const { rows, cols, layout } = p;
  let dir = "A", cur = null, checkTimer = null;
  const solved = new Set(), cellOf = {}, numAt = {};
  const entries = [...p.across.map(e => ({ ...e, d: "A", id: "A" + e.n })), ...p.down.map(e => ({ ...e, d: "D", id: "D" + e.n }))];
  entries.forEach(e => numAt[e.r + "," + e.c] = e.n);
  area.innerHTML = `<div class="cw-wrap"><div class="cw-grid" id="cwGrid" style="grid-template-columns:repeat(${cols},38px)"></div><div class="cw-clues"><h4>Across</h4><ul id="clueA"></ul><h4>Down</h4><ul id="clueD"></ul></div></div>`;
  const grid = $("#cwGrid");
  for (let r = 0; r < rows; r++) for (let c = 0; c < cols; c++) {
    const ch = layout[r][c], cell = document.createElement("div");
    if (ch === "#") { cell.className = "cw-cell block"; grid.appendChild(cell); continue; }
    cell.className = "cw-cell";
    const given = ch !== ".";
    cell.innerHTML = (numAt[r + "," + c] ? `<i>${numAt[r + "," + c]}</i>` : "") + `<input maxlength="1" autocomplete="off" ${given ? "readonly" : ""} value="${given ? ch : ""}">`;
    if (given) cell.classList.add("given");
    const input = cell.querySelector("input"); cellOf[r + "," + c] = { cell, input, given };
    input.onfocus = () => { if (cur === r + "," + c) dir = dir === "A" ? "D" : "A"; cur = r + "," + c; highlight(); };
    input.oninput = () => { input.value = input.value.replace(/[^a-zA-Z]/g, "").toUpperCase(); if (input.value) step(r, c, 1); schedule(); };
    input.onkeydown = e => {
      if (e.key === "Backspace" && !input.value) { e.preventDefault(); step(r, c, -1); }
      const mv = { ArrowLeft: [0, -1], ArrowRight: [0, 1], ArrowUp: [-1, 0], ArrowDown: [1, 0] }[e.key];
      if (mv) { e.preventDefault(); focusCell(r + mv[0], c + mv[1]); }
    };
    grid.appendChild(cell);
  }
  function focusCell(r, c) { const x = cellOf[r + "," + c]; if (x) x.input.focus(); }
  function step(r, c, k) { dir === "A" ? focusCell(r, c + k) : focusCell(r + k, c); }
  function cellsOf(e) { return Array.from({ length: e.len }, (_, i) => (e.d === "A" ? e.r + "," + (e.c + i) : (e.r + i) + "," + e.c)); }
  function highlight() {
    Object.values(cellOf).forEach(x => x.cell.classList.remove("hl"));
    const [r, c] = (cur || "0,0").split(",").map(Number);
    const e = entries.find(e => e.d === dir && cellsOf(e).includes(r + "," + c)) || entries.find(e => cellsOf(e).includes(r + "," + c));
    if (e) cellsOf(e).forEach(k => cellOf[k].cell.classList.add("hl"));
  }
  ["A", "D"].forEach(d => $("#clue" + d).innerHTML = entries.filter(e => e.d === d).map(e => `<li data-id="${e.id}"><b>${e.n}.</b> ${esc(e.clue)}</li>`).join(""));
  $$("#playArea .cw-clues li").forEach(li => li.onclick = () => { const e = entries.find(x => x.id === li.dataset.id); dir = e.d; cur = null; focusCell(e.r, e.c); });
  function serialize() {
    return Array.from({ length: rows }, (_, r) => Array.from({ length: cols }, (_, c) => { const x = cellOf[r + "," + c]; return layout[r][c] === "#" ? "#" : (x.input.value || ".").toUpperCase(); }).join("")).join("|");
  }
  function schedule() { clearTimeout(checkTimer); checkTimer = setTimeout(liveCheck, 250); }
  async function liveCheck() {
    if (roundOver) return;
    try {
      const r = await api("/api/check", { grid: serialize() });
      r.solved.forEach(id => {
        if (solved.has(id)) return; solved.add(id);
        const e = entries.find(x => x.id === id); cellsOf(e).forEach(k => { cellOf[k].cell.classList.add("solved"); cellOf[k].input.readOnly = true; });
        document.querySelector(`#playArea li[data-id="${id}"]`).classList.add("done");
      });
      $("#submitAnswer").disabled = false;
      if (r.allSolved) $("#submitAnswer").click();
    } catch (e) {}
  }
  getAnswer = () => "";
  extraState = () => ({ grid: serialize() });
  window.wrongChoice = () => {};
  $("#submitAnswer").disabled = false;
  onEffect = fx => {
    if (fx.effect === "reveal") { fx.cells.forEach(c => { const x = cellOf[c.r + "," + c.c]; x.input.value = c.ch; x.cell.classList.add("revealed"); }); liveCheck(); }
  };
  const first = entries[0]; if (first) setTimeout(() => focusCell(first.r, first.c), 50);
}

/* ---------- Game 6: Memory Matrix. Java hides the cards; every flip is a request to Java. ---------- */
function renderMemory(area, p) {
  let busy = false, first = -1;
  area.innerHTML = `<div class="mem-wrap"><div class="mem-bar"><span>MEMORY MATRIX</span><span>Moves: <b id="memMoves">0</b></span><span>Pairs: <b id="memPairs">0</b> / ${p.pairs}</span></div><div class="mem-grid" id="memGrid" style="grid-template-columns:repeat(${p.cols},1fr)"></div></div>`;
  const cards = [];
  for (let i = 0; i < p.rows * p.cols; i++) {
    const c = document.createElement("button"); c.type = "button"; c.className = "mem-card"; c.setAttribute("aria-label", "Card " + (i + 1));
    c.innerHTML = `<span class="mem-inner"><span class="mem-face mem-back">${p.back}</span><span class="mem-face mem-front"></span></span>`;
    c.onclick = () => flip(i); $("#memGrid").appendChild(c); cards.push(c);
  }
  const show = (i, sym) => { cards[i].querySelector(".mem-front").textContent = sym; cards[i].classList.add("up"); };
  const hide = i => cards[i].classList.remove("up");
  const finish = () => { $("#submitAnswer").disabled = false; $("#submitAnswer").click(); };
  async function flip(i) {
    if (busy || roundOver || cards[i].classList.contains("up") || cards[i].classList.contains("matched")) return;
    busy = true;
    try {
      const r = await api("/api/act", { card: i });
      if (r.state === "first") { first = i; show(i, r.symbol); busy = false; return; }
      show(r.a, r.symbolA); show(r.b, r.symbolB); first = -1; $("#memMoves").textContent = r.moves;
      if (r.match) {
        cards[r.a].classList.add("matched"); cards[r.b].classList.add("matched");
        $("#memPairs").textContent = r.pairsFound; busy = false; if (r.done) finish();
      } else setTimeout(() => { hide(r.a); hide(r.b); busy = false; }, r.flipBackMs);   // Java sends the delay
    } catch (e) { toast(e.message); busy = false; }
  }
  getAnswer = () => ""; window.wrongChoice = () => {};
  onEffect = fx => {
    if (fx.effect === "peek") {
      busy = true; const peeked = [];
      fx.cards.forEach(c => { if (!cards[c.i].classList.contains("up")) { show(c.i, c.symbol); cards[c.i].classList.add("peek"); peeked.push(c.i); } });
      setTimeout(() => { peeked.forEach(i => { hide(i); cards[i].classList.remove("peek"); }); busy = false; }, fx.ms);
    }
    if (fx.effect === "match") {
      if (fx.resetFirst && first >= 0) { hide(first); first = -1; }
      fx.pairs.forEach(m => { show(m.a, m.symbol); show(m.b, m.symbol); cards[m.a].classList.add("matched"); cards[m.b].classList.add("matched"); });
      $("#memPairs").textContent = fx.pairsFound; if (fx.done) setTimeout(finish, 600);
    }
  };
}

/* ---------- submit / result ---------- */
$("#submitAnswer").onclick = async () => {
  if (roundOver) return;
  const btn = $("#submitAnswer"); btn.disabled = true;
  const data = { answer: getAnswer(), ...extraState() };
  try {
    const r = await api("/api/answer", data);
    if (r.won) { clearInterval(timerId); roundOver = true; showResult(r); return; }
    if (r.finished) { clearInterval(timerId); roundOver = true; showResult(r); return; }
    $("#playFeedback").textContent = r.feedback; updateAttempts(r.attempts);
    window.wrongChoice();
    if (puzzle.kind === "jigsaw" || puzzle.kind === "crossword") btn.disabled = false;
  } catch (e) { toast(e.message); if (/Time is up|Start a level/.test(e.message)) { roundOver = true; showResult({ timeUp: true }); } else btn.disabled = false; }
};
async function showResult(r) {
  lastResult = r;
  const won = !!r.won;
  $("#resultIcon").textContent = won ? "✦" : r.timeUp ? "◷" : "↻";
  $("#resultTitle").textContent = won ? "Level cleared!" : r.timeUp ? "Time is up" : "Not quite";
  $("#resultText").textContent = won
    ? `Score: ${r.score}  ·  ${r.reward ? "Coins earned: +" + r.reward : "Coins already claimed for this level"}`
    : r.timeUp ? "The timer ran out. This level is not cleared. Try again!" : `The correct answer is ${r.answer}. You can retry this level.`;
  $("#resultExplain").textContent = won || !r.timeUp ? (r.explanation || "") : "";
  $("#resultButton").textContent = won ? (r.hasNext ? "Continue to next level" : "Back to level map") : "Try again";
  $("#resultModal").classList.remove("hidden");
  loadProfile().catch(() => {});
}
$("#resultButton").onclick = async () => {
  $("#resultModal").classList.add("hidden");
  if (lastResult && lastResult.won) { if (lastResult.hasNext) startLevel(level + 1); else showLevels(); }
  else startLevel(level);
};

/* ---------- power-ups during a level ---------- */
function renderPowerBar() {
  $("#powerBar").innerHTML = POWERUPS.map(([name, icon]) => `<button class="power" data-power="${name}" ${(inventory[name] || 0) < 1 ? "disabled" : ""} title="${name}">${icon} ${name} <b>×${inventory[name] || 0}</b></button>`).join("");
  $$("[data-power]").forEach(b => b.onclick = () => usePower(b.dataset.power));
}
async function usePower(item) {
  if (roundOver) return;
  try {
    const fx = await api("/api/powerup", { item, ...extraState() });
    inventory = fx.inventory || inventory; renderPowerBar();
    toast(fx.text || item + " used!");
    if (fx.effect === "hint") $("#hintText").textContent = "💡 " + fx.text;
    if (fx.effect === "time") { timeLeft += fx.seconds; $("#timer").textContent = timeLeft; }
    if (fx.effect === "life") updateAttempts(fx.attempts);
    onEffect(fx);
  } catch (e) { toast(e.message); }
}

/* ---------- shop ---------- */
$("#openShop").onclick = async () => { await loadProfile(); show("shopView"); };
function renderInventory(m) {
  $("#inventoryList").textContent = Object.keys(m || {}).filter(k => m[k] > 0).map(k => k + " × " + m[k]).join("   ·   ") || "No power-ups yet.";
}
$$("[data-buy]").forEach(b => b.onclick = async () => {
  try { const p = await api("/api/shop", { item: b.dataset.buy }); $("#coins").textContent = p.coins; $("#dashCoins").textContent = p.coins; inventory = p.inventory; renderInventory(p.inventory); toast(b.dataset.buy + " purchased!"); }
  catch (e) { toast(e.message); }
});

if (token) dashboard(); else show("authView");
