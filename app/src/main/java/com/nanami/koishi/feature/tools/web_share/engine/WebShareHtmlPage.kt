package com.nanami.koishi.feature.tools.web_share.engine

object WebShareHtmlPage {

    fun render(): String = HTML_CONTENT

    private val HTML_CONTENT = """
<!doctype html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
<title>Koishi Web Share</title>
<style>
:root{
  --bg:#f4f5f7;--card:#ffffff;--subtle:#f0f2f5;--text:#181b20;--muted:#646b77;
  --border:#dde1e8;--accent:#2563eb;--accent-fg:#ffffff;--danger:#dc2626;--ok:#16a34a;
  --shadow:0 2px 10px rgba(15,23,42,.06);--radius:14px;
}
@media(prefers-color-scheme:dark){
  :root{
    --bg:#111318;--card:#1a1e26;--subtle:#232834;--text:#f1f5f9;--muted:#9aa3b2;
    --border:#2d3442;--accent:#3b82f6;--accent-fg:#ffffff;--danger:#f87171;--ok:#4ade80;
    --shadow:0 2px 12px rgba(0,0,0,.35);
  }
}
*{box-sizing:border-box}
body{
  margin:0;background:var(--bg);color:var(--text);
  font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,"PingFang SC","Microsoft YaHei",sans-serif;
  line-height:1.5;-webkit-font-smoothing:antialiased;
}
.wrap{max-width:760px;margin:0 auto;padding:20px 16px 40px}
.top{display:flex;align-items:center;justify-content:space-between;gap:12px;margin-bottom:16px}
.brand{display:flex;align-items:center;gap:10px;min-width:0}
.logo{
  width:38px;height:38px;border-radius:11px;background:var(--accent);color:var(--accent-fg);
  display:flex;align-items:center;justify-content:center;flex:none;
}
h1{font-size:19px;margin:0;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.sub{font-size:12px;color:var(--muted);margin-top:1px}
.card{
  background:var(--card);border:1px solid var(--border);border-radius:var(--radius);
  box-shadow:var(--shadow);padding:16px;margin-bottom:14px;
}
.card-head{display:flex;align-items:center;justify-content:space-between;gap:10px;margin-bottom:12px}
.card-title{font-size:15px;font-weight:600;margin:0;display:flex;align-items:center;gap:8px}
.badge{
  font-size:12px;padding:2px 8px;border-radius:999px;background:var(--subtle);
  color:var(--muted);font-weight:500;
}
.btn{
  appearance:none;border:1px solid var(--border);background:var(--card);color:var(--text);
  border-radius:10px;padding:8px 13px;font-size:13px;font-weight:600;cursor:pointer;
  display:inline-flex;align-items:center;gap:6px;text-decoration:none;transition:opacity .15s;
}
.btn:hover{opacity:.86}
.btn:disabled{opacity:.45;cursor:not-allowed}
.btn-primary{background:var(--accent);border-color:var(--accent);color:var(--accent-fg)}
.btn-sm{padding:6px 11px;font-size:12px}
.hidden{display:none!important}
.auth-form{display:flex;gap:8px;flex-wrap:wrap;margin-top:10px}
.input{
  flex:1;min-width:160px;padding:10px 12px;border-radius:10px;border:1px solid var(--border);
  background:var(--subtle);color:var(--text);font-size:15px;letter-spacing:.12em;
  font-family:ui-monospace,SFMono-Regular,Menlo,Consolas,monospace;
}
.input:focus{outline:2px solid var(--accent);outline-offset:1px}
.msg{font-size:13px;margin-top:8px;color:var(--muted)}
.msg.err{color:var(--danger)}
.msg.ok{color:var(--ok)}
.list{display:flex;flex-direction:column;gap:8px}
.item{
  display:flex;align-items:center;justify-content:space-between;gap:12px;
  padding:11px 12px;border-radius:11px;background:var(--subtle);border:1px solid transparent;
}
.item-info{min-width:0;flex:1}
.item-name{font-size:14px;font-weight:600;word-break:break-all}
.item-meta{font-size:12px;color:var(--muted);margin-top:2px}
.empty{text-align:center;color:var(--muted);font-size:13px;padding:20px 8px}
.dropzone{
  border:2px dashed var(--border);border-radius:12px;padding:24px 16px;text-align:center;
  background:var(--subtle);cursor:pointer;transition:border-color .15s,background .15s;
}
.dropzone.drag{border-color:var(--accent)}
.dropzone p{margin:6px 0 0;font-size:13px;color:var(--muted)}
.queue{display:flex;flex-direction:column;gap:8px;margin-top:12px}
.q-item{padding:10px 12px;border-radius:10px;background:var(--subtle)}
.q-row{display:flex;justify-content:space-between;gap:8px;font-size:13px}
.q-name{font-weight:600;word-break:break-all}
.q-state{color:var(--muted);white-space:nowrap;font-size:12px}
.q-state.ok{color:var(--ok)}
.q-state.err{color:var(--danger)}
.bar{height:6px;border-radius:999px;background:var(--border);overflow:hidden;margin-top:7px}
.bar>i{display:block;height:100%;width:0;background:var(--accent);transition:width .12s linear}
.bar>i.ok{background:var(--ok)}
.bar>i.err{background:var(--danger)}
@media(max-width:520px){
  .wrap{padding:14px 12px 32px}
  .item{flex-direction:column;align-items:stretch}
  .item .btn{justify-content:center}
}
</style>
</head>
<body>
<div class="wrap">
  <header class="top">
    <div class="brand">
      <div class="logo" aria-hidden="true">
        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
          <path d="M4 12v8a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-8"/>
          <polyline points="16 6 12 2 8 6"/><line x1="12" y1="2" x2="12" y2="15"/>
        </svg>
      </div>
      <div>
        <h1 id="tTitle">Koishi Web Share</h1>
        <div class="sub" id="deviceSub">LAN</div>
      </div>
    </div>
    <button class="btn btn-sm" id="langBtn" type="button">EN</button>
  </header>

  <section class="card hidden" id="authCard">
    <h2 class="card-title" id="tAuthTitle">Passcode Required</h2>
    <div class="msg" id="tAuthDesc">Enter the passcode shown on the phone to continue.</div>
    <form class="auth-form" id="authForm">
      <input class="input" id="passInput" type="text" autocomplete="off" maxlength="12" placeholder="PASSCODE">
      <button class="btn btn-primary" type="submit" id="tAuthBtn">Unlock</button>
    </form>
    <div class="msg err hidden" id="authErr"></div>
  </section>

  <main id="mainArea" class="hidden">
    <section class="card">
      <div class="card-head">
        <h2 class="card-title"><span id="tSharedTitle">Shared Files</span> <span class="badge" id="fileCount">0</span></h2>
        <button class="btn btn-sm" id="refreshBtn" type="button">Refresh</button>
      </div>
      <div id="fileList" class="list"></div>
    </section>

    <section class="card" id="uploadCard">
      <div class="card-head">
        <h2 class="card-title" id="tUploadTitle">Send to Phone</h2>
        <span class="badge" id="uploadBadge"></span>
      </div>
      <div id="uploadEnabledArea">
        <div class="dropzone" id="dropzone" tabindex="0" role="button">
          <strong id="tDropMain">Click or drop files here</strong>
          <p id="tDropSub">Supports multiple files</p>
        </div>
        <input id="fileInput" type="file" multiple class="hidden">
        <div id="uploadQueue" class="queue"></div>
      </div>
      <div id="uploadDisabledArea" class="empty hidden"></div>
    </section>
  </main>
</div>

<script>
(function(){
  const I18N = {
    zh: {
      title: "Koishi 网页快传",
      lang: "EN",
      authTitle: "需要访问口令",
      authDesc: "请输入手机端显示的访问口令以浏览、下载或上传文件。",
      authPlaceholder: "输入口令",
      authBtn: "验证进入",
      authErr: "口令不正确，请重试",
      authRate: "尝试次数过多，请稍后再试",
      sharedTitle: "可下载文件",
      refresh: "刷新",
      download: "下载",
      noFiles: "手机端暂未添加分享文件",
      uploadTitle: "上传文件到手机",
      uploadOn: "已开启",
      uploadOff: "已关闭",
      dropMain: "点击选择文件，或拖拽文件到此区域",
      dropSub: "支持多文件连续上传，将保存到 Download/Koishi/WebShare",
      uploadDisabled: "手机端已关闭网页上传功能",
      uploading: "上传中",
      done: "已完成",
      failed: "失败",
      waiting: "等待中",
      netErr: "连接已断开，请确认手机端服务已开启"
    },
    en: {
      title: "Koishi Web Share",
      lang: "中文",
      authTitle: "Passcode Required",
      authDesc: "Enter the passcode displayed on the phone to browse, download, or upload files.",
      authPlaceholder: "Passcode",
      authBtn: "Unlock",
      authErr: "Incorrect passcode. Try again.",
      authRate: "Too many attempts. Try again later.",
      sharedTitle: "Shared Files",
      refresh: "Refresh",
      download: "Download",
      noFiles: "No files shared from the phone yet",
      uploadTitle: "Upload to Phone",
      uploadOn: "Enabled",
      uploadOff: "Disabled",
      dropMain: "Click to choose files or drag and drop here",
      dropSub: "Multiple files supported · Saved to Download/Koishi/WebShare",
      uploadDisabled: "Uploads are currently disabled on the phone",
      uploading: "Uploading",
      done: "Done",
      failed: "Failed",
      waiting: "Queued",
      netErr: "Connection lost. Check that Web Share is running on the phone."
    }
  };

  let lang = (navigator.language || "").toLowerCase().startsWith("zh") ? "zh" : "en";
  let token = sessionStorage.getItem("koishi_ws_token") || "";
  let allowUpload = true;

  const el = id => document.getElementById(id);
  const t = k => I18N[lang][k];

  function fmtSize(bytes){
    if(bytes < 1024) return bytes + " B";
    const units = ["KB","MB","GB","TB"];
    let v = bytes / 1024, i = 0;
    while(v >= 1024 && i < units.length - 1){ v /= 1024; i++; }
    return v.toFixed(v >= 100 ? 0 : 1) + " " + units[i];
  }

  function applyLang(){
    document.documentElement.lang = lang === "zh" ? "zh-CN" : "en";
    el("tTitle").textContent = t("title");
    el("langBtn").textContent = t("lang");
    el("tAuthTitle").textContent = t("authTitle");
    el("tAuthDesc").textContent = t("authDesc");
    el("passInput").placeholder = t("authPlaceholder");
    el("tAuthBtn").textContent = t("authBtn");
    el("tSharedTitle").textContent = t("sharedTitle");
    el("refreshBtn").textContent = t("refresh");
    el("tUploadTitle").textContent = t("uploadTitle");
    el("tDropMain").textContent = t("dropMain");
    el("tDropSub").textContent = t("dropSub");
    el("uploadDisabledArea").textContent = t("uploadDisabled");
    updateUploadState();
  }

  function updateUploadState(){
    el("uploadBadge").textContent = allowUpload ? t("uploadOn") : t("uploadOff");
    el("uploadEnabledArea").classList.toggle("hidden", !allowUpload);
    el("uploadDisabledArea").classList.toggle("hidden", allowUpload);
  }

  function headers(){
    return token ? { "X-WebShare-Token": token } : {};
  }

  async function loadStatus(){
    try{
      const res = await fetch("/api/status", { headers: headers(), cache: "no-store" });
      const data = await res.json();
      el("deviceSub").textContent = data.deviceName || "Koishi";
      allowUpload = !!data.allowUpload;
      updateUploadState();
      if(data.authRequired && !data.authenticated){
        token = "";
        sessionStorage.removeItem("koishi_ws_token");
        el("authCard").classList.remove("hidden");
        el("mainArea").classList.add("hidden");
      }else{
        el("authCard").classList.add("hidden");
        el("mainArea").classList.remove("hidden");
        await loadFiles();
      }
    }catch(e){
      el("fileList").innerHTML = '<div class="empty">' + t("netErr") + '</div>';
    }
  }

  async function loadFiles(){
    try{
      const res = await fetch("/api/files", { headers: headers(), cache: "no-store" });
      if(res.status === 401){
        token = "";
        sessionStorage.removeItem("koishi_ws_token");
        el("authCard").classList.remove("hidden");
        el("mainArea").classList.add("hidden");
        return;
      }
      const data = await res.json();
      allowUpload = !!data.allowUpload;
      updateUploadState();
      const files = Array.isArray(data.files) ? data.files : [];
      el("fileCount").textContent = String(files.length);
      const list = el("fileList");
      list.innerHTML = "";
      if(files.length === 0){
        const empty = document.createElement("div");
        empty.className = "empty";
        empty.textContent = t("noFiles");
        list.appendChild(empty);
        return;
      }
      files.forEach(f => {
        const row = document.createElement("div");
        row.className = "item";
        const info = document.createElement("div");
        info.className = "item-info";
        const name = document.createElement("div");
        name.className = "item-name";
        name.textContent = f.name;
        const meta = document.createElement("div");
        meta.className = "item-meta";
        meta.textContent = fmtSize(f.size) + (f.mimeType ? " · " + f.mimeType : "");
        info.appendChild(name);
        info.appendChild(meta);
        const link = document.createElement("a");
        link.className = "btn btn-primary btn-sm";
        const q = token ? ("?token=" + encodeURIComponent(token)) : "";
        link.href = "/api/files/" + encodeURIComponent(f.id) + q;
        link.download = f.name;
        link.textContent = t("download");
        row.appendChild(info);
        row.appendChild(link);
        list.appendChild(row);
      });
    }catch(e){
      el("fileList").innerHTML = '<div class="empty">' + t("netErr") + '</div>';
    }
  }

  el("authForm").addEventListener("submit", async e => {
    e.preventDefault();
    const err = el("authErr");
    err.classList.add("hidden");
    const passcode = el("passInput").value.trim();
    try{
      const res = await fetch("/api/auth", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ passcode })
      });
      const data = await res.json().catch(() => ({}));
      if(res.ok && data.ok){
        if(data.token){
          token = data.token;
          sessionStorage.setItem("koishi_ws_token", token);
        }
        el("passInput").value = "";
        await loadStatus();
      }else{
        err.textContent = res.status === 429 ? t("authRate") : t("authErr");
        err.classList.remove("hidden");
      }
    }catch(_){
      err.textContent = t("netErr");
      err.classList.remove("hidden");
    }
  });

  const queue = [];
  let uploading = false;

  function enqueueFiles(fileList){
    if(!allowUpload || !fileList || !fileList.length) return;
    Array.from(fileList).forEach(file => {
      const box = document.createElement("div");
      box.className = "q-item";
      const row = document.createElement("div");
      row.className = "q-row";
      const name = document.createElement("span");
      name.className = "q-name";
      name.textContent = file.name + " (" + fmtSize(file.size) + ")";
      const st = document.createElement("span");
      st.className = "q-state";
      st.textContent = t("waiting");
      row.appendChild(name);
      row.appendChild(st);
      const bar = document.createElement("div");
      bar.className = "bar";
      const fill = document.createElement("i");
      bar.appendChild(fill);
      box.appendChild(row);
      box.appendChild(bar);
      el("uploadQueue").prepend(box);
      queue.push({ file, st, fill });
    });
    processQueue();
  }

  function processQueue(){
    if(uploading || queue.length === 0) return;
    uploading = true;
    const job = queue.shift();
    uploadSingle(job).finally(() => {
      uploading = false;
      processQueue();
    });
  }

  function uploadSingle(job){
    return new Promise(resolve => {
      const xhr = new XMLHttpRequest();
      const url = "/api/upload?name=" + encodeURIComponent(job.file.name);
      xhr.open("POST", url, true);
      if(token) xhr.setRequestHeader("X-WebShare-Token", token);
      xhr.setRequestHeader("X-File-Size", String(job.file.size));
      xhr.setRequestHeader("Content-Type", job.file.type || "application/octet-stream");
      job.st.textContent = t("uploading") + " 0%";
      xhr.upload.onprogress = ev => {
        if(ev.lengthComputable && ev.total > 0){
          const pct = Math.min(100, Math.round(ev.loaded * 100 / ev.total));
          job.fill.style.width = pct + "%";
          job.st.textContent = t("uploading") + " " + pct + "%";
        }
      };
      xhr.onload = () => {
        if(xhr.status >= 200 && xhr.status < 300){
          job.fill.style.width = "100%";
          job.fill.classList.add("ok");
          job.st.classList.add("ok");
          job.st.textContent = t("done");
        }else{
          job.fill.classList.add("err");
          job.st.classList.add("err");
          job.st.textContent = t("failed") + " (" + xhr.status + ")";
          if(xhr.status === 401 || xhr.status === 403) loadStatus();
        }
        resolve();
      };
      xhr.onerror = () => {
        job.fill.classList.add("err");
        job.st.classList.add("err");
        job.st.textContent = t("failed");
        resolve();
      };
      xhr.send(job.file);
    });
  }

  const dropzone = el("dropzone");
  const fileInput = el("fileInput");
  dropzone.addEventListener("click", () => fileInput.click());
  dropzone.addEventListener("keydown", e => {
    if(e.key === "Enter" || e.key === " "){ e.preventDefault(); fileInput.click(); }
  });
  fileInput.addEventListener("change", () => {
    enqueueFiles(fileInput.files);
    fileInput.value = "";
  });
  ["dragenter","dragover"].forEach(ev => dropzone.addEventListener(ev, e => {
    e.preventDefault(); dropzone.classList.add("drag");
  }));
  ["dragleave","drop"].forEach(ev => dropzone.addEventListener(ev, e => {
    e.preventDefault(); dropzone.classList.remove("drag");
  }));
  dropzone.addEventListener("drop", e => enqueueFiles(e.dataTransfer && e.dataTransfer.files));

  el("refreshBtn").addEventListener("click", loadFiles);
  el("langBtn").addEventListener("click", () => {
    lang = lang === "zh" ? "en" : "zh";
    applyLang();
    loadFiles();
  });

  applyLang();
  loadStatus();
})();
</script>
</body>
</html>
""".trimIndent()
}
