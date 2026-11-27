package com.example.crypto

/**
 * Builds the self-contained, zero-server HTML5 CipherLoom Web Decoder page.
 * Uses Web Crypto API (SubtleCrypto AES-256-GCM + PBKDF2-HMAC-SHA256) matching
 * CryptoEngine.kt and CodeTranslator.kt byte-for-byte.
 */
object WebDecoderHtmlGenerator {

    fun buildHtml(): String {
        val emojiJsArray = CodeTranslator.EMOJI_ALPHABET.joinToString(",") { "0x${it.toString(16).uppercase()}" }

        return """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<title>CipherLoom — Encrypted Web Decoder</title>
<style>
  :root {
    --bg: #0A0E12;
    --surface: #111820;
    --surface-2: #18232E;
    --border: #26384A;
    --emerald: #2EE59D;
    --emerald-dim: rgba(46, 229, 157, 0.14);
    --amber: #FFB84D;
    --amber-dim: rgba(255, 184, 77, 0.14);
    --coral: #FF6B6B;
    --text: #EAF2F6;
    --muted: #8FA5B8;
  }
  * { box-sizing: border-box; margin: 0; padding: 0; }
  body {
    background: radial-gradient(circle at top right, #122624 0%, var(--bg) 55%);
    color: var(--text);
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
    min-height: 100vh;
    padding: 16px;
    line-height: 1.5;
  }
  .shell {
    max-width: 680px;
    margin: 0 auto;
    display: flex;
    flex-direction: column;
    gap: 14px;
  }
  .header {
    background: linear-gradient(135deg, #102026 0%, #0E151C 100%);
    border: 1px solid var(--border);
    border-radius: 18px;
    padding: 18px;
  }
  .badge {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
    font-size: 11px;
    letter-spacing: 0.08em;
    color: var(--emerald);
    background: var(--emerald-dim);
    border: 1px solid rgba(46, 229, 157, 0.3);
    border-radius: 999px;
    padding: 4px 10px;
    margin-bottom: 10px;
  }
  .dot {
    width: 7px; height: 7px; border-radius: 50%; background: var(--emerald);
  }
  h1 { font-size: 20px; font-weight: 700; letter-spacing: -0.02em; }
  .subtitle { color: var(--muted); font-size: 13px; margin-top: 4px; }
  .tabs {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 8px;
    background: var(--surface);
    padding: 5px;
    border-radius: 14px;
    border: 1px solid var(--border);
  }
  .tab {
    border: none;
    background: transparent;
    color: var(--muted);
    font-weight: 600;
    font-size: 13px;
    padding: 10px;
    border-radius: 10px;
    cursor: pointer;
    transition: all 0.2s;
  }
  .tab.active {
    background: var(--emerald);
    color: #042217;
  }
  .card {
    background: var(--surface);
    border: 1px solid var(--border);
    border-radius: 18px;
    padding: 16px;
    display: flex;
    flex-direction: column;
    gap: 12px;
  }
  label {
    font-size: 12px;
    font-weight: 600;
    color: var(--muted);
    text-transform: uppercase;
    letter-spacing: 0.06em;
    display: flex;
    justify-content: space-between;
    align-items: center;
  }
  .detected {
    font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
    color: var(--emerald);
    font-size: 11px;
    text-transform: none;
    letter-spacing: 0;
  }
  textarea, input, select {
    width: 100%;
    background: var(--surface-2);
    color: var(--text);
    border: 1px solid var(--border);
    border-radius: 12px;
    padding: 12px;
    font-size: 14px;
    outline: none;
    transition: border-color 0.2s;
  }
  textarea {
    min-height: 108px;
    resize: vertical;
    font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
    font-size: 13px;
  }
  textarea:focus, input:focus, select:focus {
    border-color: var(--emerald);
  }
  .btn-row { display: flex; gap: 8px; flex-wrap: wrap; }
  button.primary {
    flex: 1;
    min-height: 46px;
    background: var(--emerald);
    color: #042217;
    border: none;
    border-radius: 12px;
    font-weight: 700;
    font-size: 14px;
    cursor: pointer;
  }
  button.secondary {
    min-height: 46px;
    background: var(--surface-2);
    color: var(--text);
    border: 1px solid var(--border);
    border-radius: 12px;
    padding: 0 14px;
    font-weight: 600;
    font-size: 13px;
    cursor: pointer;
  }
  .result-box {
    display: none;
    border-radius: 14px;
    padding: 14px;
    background: rgba(46, 229, 157, 0.08);
    border: 1px solid rgba(46, 229, 157, 0.35);
    word-break: break-word;
  }
  .result-box.visible { display: block; }
  .result-box.error {
    background: rgba(255, 107, 107, 0.1);
    border-color: rgba(255, 107, 107, 0.45);
    color: #FFC7C7;
  }
  .result-label {
    font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
    font-size: 11px;
    color: var(--emerald);
    margin-bottom: 6px;
    letter-spacing: 0.06em;
  }
  .result-box.error .result-label { color: var(--coral); }
  .result-text {
    font-size: 16px;
    font-weight: 600;
    white-space: pre-wrap;
  }
  .mono-out {
    font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
    font-size: 12px;
    font-weight: 400;
    user-select: all;
  }
  .hidden { display: none; }
  .footer-note {
    text-align: center;
    font-size: 11px;
    color: var(--muted);
    padding: 4px 8px 12px;
  }
</style>
</head>
<body>
<div class="shell">
  <div class="header">
    <div class="badge"><span class="dot"></span>AES-256-GCM · ZERO-SERVER WEB PORTAL</div>
    <h1>CipherLoom Web Decoder</h1>
    <p class="subtitle">Paste any secret code from CipherLoom (Vault Token, Morse, Binary, Hex, Emoji, or Runic) to unlock it locally in your browser.</p>
  </div>

  <div class="tabs">
    <button id="tabDecrypt" class="tab active" onclick="switchTab('decrypt')">Unlock Code</button>
    <button id="tabEncrypt" class="tab" onclick="switchTab('encrypt')">Reply in Code</button>
  </div>

  <div id="panelDecrypt" class="card">
    <label for="cipherInput">
      <span>Encrypted Code</span>
      <span id="detectedLabel" class="detected">Waiting for code…</span>
    </label>
    <textarea id="cipherInput" placeholder="Paste CL1:..., Morse, Binary, Hex, Emoji, or Runic code here…" oninput="onCipherInput()"></textarea>

    <label for="decryptPass">Custom Passphrase (optional)</label>
    <input id="decryptPass" type="password" placeholder="Leave empty for App Vault Key" />

    <div class="btn-row">
      <button class="primary" onclick="runDecrypt()">Unlock Message</button>
      <button class="secondary" onclick="clearDecrypt()">Clear</button>
    </div>

    <div id="decryptResult" class="result-box">
      <div id="decryptResultLabel" class="result-label">AES-GCM AUTHENTICATED</div>
      <div id="decryptResultText" class="result-text"></div>
    </div>
  </div>

  <div id="panelEncrypt" class="card hidden">
    <label for="plainInput">Your Reply Message</label>
    <textarea id="plainInput" placeholder="Type a secret reply…"></textarea>

    <label for="langSelect">Code Language</label>
    <select id="langSelect">
      <option value="VAULT_TOKEN">Vault Token (CL1 Base64)</option>
      <option value="MORSE">Morse Cipher (·−)</option>
      <option value="BINARY">Binary Stream (01)</option>
      <option value="HEX">Hex Matrix (0x)</option>
      <option value="EMOJI">Emoji Cipher (◈)</option>
      <option value="RUNIC">Runic Script (ᚠᚲ)</option>
    </select>

    <label for="encryptPass">Custom Passphrase (optional)</label>
    <input id="encryptPass" type="password" placeholder="Leave empty for App Vault Key" />

    <div class="btn-row">
      <button class="primary" onclick="runEncrypt()">Encrypt Reply</button>
      <button class="secondary" onclick="copyEncrypted()">Copy Code</button>
    </div>

    <div id="encryptResult" class="result-box">
      <div id="encryptResultLabel" class="result-label">ENCRYPTED CODE</div>
      <div id="encryptResultText" class="result-text mono-out"></div>
    </div>
  </div>

  <div class="footer-note">All encryption &amp; decryption executes locally via Web Crypto SubtleCrypto. Nothing leaves this device.</div>
</div>

<script>
const APP_VAULT_SECRET = "CipherLoom::v1::ObsidianVault::2026";
const CUSTOM_KEY_PREFIX = "CipherLoom::v1::User::";
const VERSION_BYTE = 0x01;
const PBKDF2_ITERATIONS = 100000;
const HEX_CHARS = "0123456789ABCDEF";
const RUNIC_CHARS = ["ᚠ","ᚢ","ᚦ","ᚨ","ᚱ","ᚲ","ᚷ","ᚹ","ᚺ","ᚾ","ᛁ","ᛃ","ᛇ","ᛈ","ᛉ","ᛊ"];
const RUNIC_MAP = Object.fromEntries(RUNIC_CHARS.map((c, i) => [c, i]));
const HEX_TO_MORSE = {
  "0":"-----","1":".----","2":"..---","3":"...--","4":"....-",
  "5":".....","6":"-....","7":"--...","8":"---..","9":"----.",
  "A":".-","B":"-...","C":"-.-.","D":"-..","E":".","F":"..-."
};
const MORSE_TO_HEX = Object.fromEntries(Object.entries(HEX_TO_MORSE).map(([k, v]) => [v, k]));
const EMOJI_CPS = [$emojiJsArray];
const EMOJI_MAP = new Map(EMOJI_CPS.map((cp, i) => [cp, i]));

function resolveSecret(pass) {
  const t = (pass || "").trim();
  return t.length === 0 ? APP_VAULT_SECRET : CUSTOM_KEY_PREFIX + t;
}

async function deriveKey(secret, salt) {
  const enc = new TextEncoder();
  const baseKey = await crypto.subtle.importKey("raw", enc.encode(secret), "PBKDF2", false, ["deriveKey"]);
  return crypto.subtle.deriveKey(
    { name: "PBKDF2", salt, iterations: PBKDF2_ITERATIONS, hash: "SHA-256" },
    baseKey,
    { name: "AES-GCM", length: 256 },
    false,
    ["encrypt", "decrypt"]
  );
}

async function encryptBytes(plaintext, pass) {
  const salt = crypto.getRandomValues(new Uint8Array(16));
  const iv = crypto.getRandomValues(new Uint8Array(12));
  const key = await deriveKey(resolveSecret(pass), salt);
  const ctBuf = await crypto.subtle.encrypt({ name: "AES-GCM", iv }, key, new TextEncoder().encode(plaintext));
  const ct = new Uint8Array(ctBuf);
  const out = new Uint8Array(1 + 16 + 12 + ct.length);
  out[0] = VERSION_BYTE;
  out.set(salt, 1);
  out.set(iv, 17);
  out.set(ct, 29);
  return out;
}

async function decryptBytes(env, pass) {
  if (env.length < 45 || env[0] !== VERSION_BYTE) throw new Error("Invalid or unsupported cipher envelope.");
  const salt = env.slice(1, 17);
  const iv = env.slice(17, 29);
  const ct = env.slice(29);
  const key = await deriveKey(resolveSecret(pass), salt);
  const ptBuf = await crypto.subtle.decrypt({ name: "AES-GCM", iv }, key, ct);
  return new TextDecoder().decode(ptBuf);
}

function bytesToBase64Url(bytes) {
  let bin = "";
  for (const b of bytes) bin += String.fromCharCode(b);
  return "CL1:" + btoa(bin).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
}

function base64UrlToBytes(str) {
  let clean = str.trim().replace(/^CL1:/, "").replace(/\s+/g, "").replace(/-/g, "+").replace(/_/g, "/");
  while (clean.length % 4 !== 0) clean += "=";
  const bin = atob(clean);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}

function bytesToHex(bytes) {
  return Array.from(bytes, b => HEX_CHARS[b >> 4] + HEX_CHARS[b & 15]).join(" ");
}

function hexToBytes(str) {
  const clean = str.trim().replace(/^0[xX]/, "").replace(/\s+/g, "").toUpperCase();
  if (!clean.length || clean.length % 2 !== 0) throw new Error("Invalid Hex format.");
  const out = new Uint8Array(clean.length / 2);
  for (let i = 0; i < out.length; i++) {
    const val = parseInt(clean.substr(i * 2, 2), 16);
    if (Number.isNaN(val)) throw new Error("Invalid Hex digits.");
    out[i] = val;
  }
  return out;
}

function bytesToBinary(bytes) {
  return Array.from(bytes, b => b.toString(2).padStart(8, "0")).join(" ");
}

function binaryToBytes(str) {
  const bits = str.replace(/\s+/g, "");
  if (!bits.length || bits.length % 8 !== 0) throw new Error("Invalid Binary stream.");
  const out = new Uint8Array(bits.length / 8);
  for (let i = 0; i < out.length; i++) out[i] = parseInt(bits.substr(i * 8, 8), 2);
  return out;
}

function bytesToMorse(bytes) {
  const parts = [];
  bytes.forEach((b, idx) => {
    parts.push(HEX_TO_MORSE[HEX_CHARS[b >> 4]], HEX_TO_MORSE[HEX_CHARS[b & 15]]);
    if ((idx + 1) % 4 === 0 && idx < bytes.length - 1) parts.push("/");
  });
  return parts.join(" ");
}

function morseToBytes(str) {
  const norm = str.replace(/[·•]/g, ".").replace(/[−—]/g, "-").replace(/\//g, " ").trim();
  const toks = norm.split(/\s+/).filter(Boolean);
  if (!toks.length || toks.length % 2 !== 0) throw new Error("Incomplete Morse code.");
  let hex = "";
  for (const t of toks) {
    if (!MORSE_TO_HEX[t]) throw new Error("Unknown Morse token: " + t);
    hex += MORSE_TO_HEX[t];
  }
  return hexToBytes(hex);
}

function bytesToEmoji(bytes) {
  let out = "";
  bytes.forEach((b, idx) => {
    out += String.fromCodePoint(EMOJI_CPS[b]);
    if ((idx + 1) % 8 === 0 && idx < bytes.length - 1) out += " ";
  });
  return out;
}

function emojiToBytes(str) {
  const cps = Array.from(str).filter(ch => !/\s/.test(ch)).map(ch => ch.codePointAt(0));
  if (!cps.length) throw new Error("Empty Emoji cipher.");
  const out = new Uint8Array(cps.length);
  for (let i = 0; i < cps.length; i++) {
    if (!EMOJI_MAP.has(cps[i])) throw new Error("Unknown Emoji glyph.");
    out[i] = EMOJI_MAP.get(cps[i]);
  }
  return out;
}

function bytesToRunic(bytes) {
  let out = "";
  bytes.forEach((b, idx) => {
    out += RUNIC_CHARS[b >> 4] + RUNIC_CHARS[b & 15];
    if ((idx + 1) % 2 === 0 && idx < bytes.length - 1) out += " ";
  });
  return out;
}

function runicToBytes(str) {
  const chars = Array.from(str.replace(/\s+/g, ""));
  if (!chars.length || chars.length % 2 !== 0) throw new Error("Incomplete Runic cipher.");
  const out = new Uint8Array(chars.length / 2);
  for (let i = 0; i < out.length; i++) {
    const hi = RUNIC_MAP[chars[i * 2]];
    const lo = RUNIC_MAP[chars[i * 2 + 1]];
    if (hi === undefined || lo === undefined) throw new Error("Unknown rune character.");
    out[i] = (hi << 4) | lo;
  }
  return out;
}

function detectFormat(raw) {
  const t = raw.trim();
  if (!t) return null;
  if (t.startsWith("CL1:")) return "VAULT_TOKEN";
  const noWs = t.replace(/\s+/g, "");
  if (noWs && Array.from(noWs).every(c => RUNIC_MAP[c] !== undefined)) return "RUNIC";
  const cps = Array.from(t).filter(ch => !/\s/.test(ch)).map(ch => ch.codePointAt(0));
  if (cps.length && cps.every(cp => EMOJI_MAP.has(cp))) return "EMOJI";
  if (noWs.length >= 8 && /^[01]+$/.test(noWs)) return "BINARY";
  if (noWs && /^[.\-\/·•−—]+$/.test(noWs)) return "MORSE";
  const hexClean = t.replace(/^0[xX]/, "").replace(/\s+/g, "");
  if (hexClean.length >= 2 && hexClean.length % 2 === 0 && /^[0-9a-fA-F]+$/.test(hexClean)) return "HEX";
  if (noWs.length >= 40 && /^[A-Za-z0-9\-_=]+$/.test(noWs)) return "VAULT_TOKEN";
  return null;
}

const FORMAT_NAMES = {
  VAULT_TOKEN: "Vault Token (CL1)",
  MORSE: "Morse Cipher",
  BINARY: "Binary Stream",
  HEX: "Hex Matrix",
  EMOJI: "Emoji Cipher",
  RUNIC: "Runic Script"
};

function onCipherInput() {
  const val = document.getElementById("cipherInput").value;
  const fmt = detectFormat(val);
  document.getElementById("detectedLabel").textContent = fmt ? ("Detected: " + FORMAT_NAMES[fmt]) : (val.trim() ? "Unrecognized format" : "Waiting for code…");
}

function switchTab(mode) {
  document.getElementById("tabDecrypt").classList.toggle("active", mode === "decrypt");
  document.getElementById("tabEncrypt").classList.toggle("active", mode === "encrypt");
  document.getElementById("panelDecrypt").classList.toggle("hidden", mode !== "decrypt");
  document.getElementById("panelEncrypt").classList.toggle("hidden", mode !== "encrypt");
}

function clearDecrypt() {
  document.getElementById("cipherInput").value = "";
  document.getElementById("decryptPass").value = "";
  document.getElementById("decryptResult").className = "result-box";
  onCipherInput();
}

async function runDecrypt() {
  const box = document.getElementById("decryptResult");
  const lbl = document.getElementById("decryptResultLabel");
  const txt = document.getElementById("decryptResultText");
  try {
    if (!window.crypto || !window.crypto.subtle) {
      throw new Error("Web Crypto requires HTTPS or localhost context.");
    }
    const raw = document.getElementById("cipherInput").value;
    const pass = document.getElementById("decryptPass").value;
    const fmt = detectFormat(raw);
    if (!fmt) throw new Error("Unrecognized code format. Paste the complete encrypted code.");
    let bytes;
    switch (fmt) {
      case "VAULT_TOKEN": bytes = base64UrlToBytes(raw); break;
      case "MORSE": bytes = morseToBytes(raw); break;
      case "BINARY": bytes = binaryToBytes(raw); break;
      case "HEX": bytes = hexToBytes(raw); break;
      case "EMOJI": bytes = emojiToBytes(raw); break;
      case "RUNIC": bytes = runicToBytes(raw); break;
    }
    const plaintext = await decryptBytes(bytes, pass);
    box.className = "result-box visible";
    lbl.textContent = "AES-GCM AUTHENTICATED · " + FORMAT_NAMES[fmt].toUpperCase();
    txt.textContent = plaintext;
  } catch (e) {
    box.className = "result-box visible error";
    lbl.textContent = "DECRYPTION FAILED";
    txt.textContent = e && e.name === "OperationError" ? "Wrong passphrase or tampered ciphertext." : (e.message || String(e));
  }
}

async function runEncrypt() {
  const box = document.getElementById("encryptResult");
  const lbl = document.getElementById("encryptResultLabel");
  const txt = document.getElementById("encryptResultText");
  try {
    const plain = document.getElementById("plainInput").value;
    if (!plain) throw new Error("Enter a message first.");
    const lang = document.getElementById("langSelect").value;
    const pass = document.getElementById("encryptPass").value;
    const bytes = await encryptBytes(plain, pass);
    let out = "";
    switch (lang) {
      case "VAULT_TOKEN": out = bytesToBase64Url(bytes); break;
      case "MORSE": out = bytesToMorse(bytes); break;
      case "BINARY": out = bytesToBinary(bytes); break;
      case "HEX": out = bytesToHex(bytes); break;
      case "EMOJI": out = bytesToEmoji(bytes); break;
      case "RUNIC": out = bytesToRunic(bytes); break;
    }
    box.className = "result-box visible";
    lbl.textContent = "ENCRYPTED · " + FORMAT_NAMES[lang].toUpperCase();
    txt.textContent = out;
  } catch (e) {
    box.className = "result-box visible error";
    lbl.textContent = "ENCRYPTION ERROR";
    txt.textContent = e.message || String(e);
  }
}

function copyEncrypted() {
  const val = document.getElementById("encryptResultText").textContent;
  if (val && navigator.clipboard) navigator.clipboard.writeText(val);
}

window.loadCipherFromApp = function(code, passphrase) {
  switchTab("decrypt");
  document.getElementById("cipherInput").value = code || "";
  document.getElementById("decryptPass").value = passphrase || "";
  onCipherInput();
  if (code) runDecrypt();
};
</script>
</body>
</html>
        """.trimIndent()
    }
}
