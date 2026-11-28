/* Escáner de FacturaDIAN. Tres fuentes, una sola API:
 *  - lector USB / Bluetooth / 2.4G en modo teclado: se reconoce por la velocidad de tecleo.
 *  - cámara de este equipo.
 *  - celular vinculado con un QR: el celular envía los códigos al servidor y esta página los recoge.
 * Uso: FDScanner.onScan(function (codigo, origen) { ... });   origen = 'lector' | 'camara' | 'celular'
 *      FDScanner.mountDock(elemento, { continuous: true });    panel de estado y botones */
(function () {
  'use strict';
  if (window.FDScanner) { return; }

  var CFG = { maxGapMs: 50, endGapMs: 150, minLength: 6, maxLength: 64, pollMs: 1000, staleMs: 120000, promptAfterMs: 12000 };
  var KEY_LECTOR = 'fd.lector', KEY_PAIR = 'fd.pair', KEY_SEQ = 'fd.seq:';
  var listeners = [], docks = [], libs = {};
  var buf = '', lastKey = 0, audioCtx = null, cam = null, modal = null;
  var lectorNow = false, promptOn = false;
  var pair = { token: null, seq: 0, online: false, timer: null };

  function sget(kind, k) { try { return window[kind].getItem(k); } catch (e) { return null; } }
  function sset(kind, k, v) { try { window[kind].setItem(k, v); } catch (e) { /* sin almacenamiento */ } }
  function sdel(kind, k) { try { window[kind].removeItem(k); } catch (e) { /* nada */ } }
  var lectorSeen = sget('localStorage', KEY_LECTOR) === '1';

  function h(tag, cls, text) {
    var n = document.createElement(tag);
    if (cls) { n.className = cls; }
    if (text !== undefined) { n.textContent = text; }
    return n;
  }

  function loadScript(src) {
    return new Promise(function (resolve, reject) {
      var s = document.createElement('script');
      s.src = src;
      s.onload = resolve;
      s.onerror = function () { reject(new Error('No se pudo cargar ' + src)); };
      document.head.appendChild(s);
    });
  }

  function ensureLib(name, src, ready) {
    if (ready()) { return Promise.resolve(); }
    if (!libs[name]) {
      libs[name] = loadScript(src)
        .then(function () { if (!ready()) { throw new Error('lib'); } })
        .catch(function (e) { libs[name] = null; throw e; });
    }
    return libs[name];
  }

  function csrfToken() {
    var i = document.querySelector('input[name="csrf-token"]');
    return i ? i.value : '';
  }
  function csrfHeaders(base) {
    var t = csrfToken();
    if (t) { base['X-CSRF-TOKEN'] = t; }
    return base;
  }
  function api(method, url) {
    return fetch(url, { method: method, credentials: 'same-origin', headers: csrfHeaders({ 'Accept': 'application/json' }) })
      .then(function (r) {
        return r.json().then(
          function (j) { return { ok: r.ok, status: r.status, data: j }; },
          function () { return { ok: false, status: r.status, data: {} }; });
      });
  }

  function feedback() {
    try {
      var AC = window.AudioContext || window.webkitAudioContext;
      if (AC) {
        audioCtx = audioCtx || new AC();
        var o = audioCtx.createOscillator();
        var g = audioCtx.createGain();
        o.type = 'square';
        o.frequency.value = 1800;
        g.gain.value = 0.05;
        o.connect(g);
        g.connect(audioCtx.destination);
        o.start();
        o.stop(audioCtx.currentTime + 0.08);
      }
      if (navigator.vibrate) { navigator.vibrate(60); }
    } catch (e) { /* sin sonido, no pasa nada */ }
  }

  function markLector() {
    lectorNow = true;
    if (!lectorSeen) {
      lectorSeen = true;
      sset('localStorage', KEY_LECTOR, '1');
    }
    refreshDocks();
  }

  function emit(code, source) {
    if (source === 'lector') { markLector(); }
    listeners.slice().forEach(function (fn) {
      try { fn(code, source); } catch (e) { console.error(e); }
    });
  }

  /* ---------- Lector físico (modo teclado) ---------- */

  function resetBuffer() { buf = ''; lastKey = 0; }

  function stripFrom(target, code) {
    if (target && target.hasAttribute && target.hasAttribute('data-scan-strip')
        && typeof target.value === 'string' && target.value.slice(-code.length) === code) {
      target.value = target.value.slice(0, -code.length);
      target.dispatchEvent(new Event('input', { bubbles: true }));
    }
  }

  document.addEventListener('keydown', function (e) {
    if (!listeners.length) { return; }
    if (e.ctrlKey || e.altKey || e.metaKey) { return; }
    var now = performance.now();

    if (e.key === 'Enter' || e.key === 'Tab') {
      if (buf.length >= CFG.minLength && lastKey && now - lastKey <= CFG.endGapMs) {
        var code = buf;
        var target = e.target;
        resetBuffer();
        e.preventDefault();
        e.stopImmediatePropagation();
        stripFrom(target, code);
        feedback();
        emit(code, 'lector');
      } else {
        resetBuffer();
      }
      return;
    }

    if (!e.key || e.key.length !== 1) { return; }
    if (lastKey && now - lastKey > CFG.maxGapMs) { buf = ''; }
    buf += e.key;
    lastKey = now;
    if (buf.length > CFG.maxLength) { resetBuffer(); }
  }, true);

  /* ---------- Estilos ---------- */

  function injectStyles() {
    if (document.getElementById('fd-style')) { return; }
    var s = document.createElement('style');
    s.id = 'fd-style';
    s.textContent =
      '.fd-cam{position:fixed;inset:0;z-index:2000;background:rgba(0,0,0,.85);display:flex;align-items:center;justify-content:center;padding:12px}' +
      '.fd-cam-box{background:#16130f;color:#f4efe4;width:100%;max-width:480px;max-height:100%;overflow:auto;border-radius:10px;padding:12px;box-shadow:0 10px 40px rgba(0,0,0,.6)}' +
      '.fd-cam-bar{display:flex;justify-content:space-between;align-items:center;gap:8px;margin-bottom:10px}' +
      '.fd-cam-bar button,.fd-modal-btn{background:#f4efe4;color:#16130f;border:0;border-radius:6px;padding:6px 12px;font:inherit;cursor:pointer;margin-left:6px}' +
      '.fd-cam-bar button[hidden]{display:none}' +
      '#fd-cam-view{width:100%;min-height:240px;background:#000;border-radius:6px;overflow:hidden}' +
      '.fd-cam-msg,.fd-note{margin:10px 0 0;font-size:.9rem;min-height:1.4em}' +
      '.fd-qr{display:block;margin:8px auto;width:min(260px,70vw);height:auto;image-rendering:pixelated;background:#fff;padding:8px;border-radius:6px}' +
      '.fd-steps{margin:8px 0 0;padding-left:1.2rem;font-size:.9rem}' +
      '.fd-url{display:block;word-break:break-all;margin:8px 0;padding:6px;background:#000;color:#9be29b;border-radius:4px;font-size:.8rem}' +
      '.fd-actions-row{display:flex;gap:8px;flex-wrap:wrap;margin-top:10px}.fd-actions-row .fd-modal-btn{margin-left:0}' +
      '.fd-dock{display:flex;flex-wrap:wrap;align-items:center;gap:8px 14px;margin:10px 0 14px;padding:8px 10px;border:1px dashed rgba(0,0,0,.35);border-radius:8px;background:rgba(255,255,255,.55);font-size:.85rem}' +
      '.fd-chip{display:inline-flex;align-items:center;gap:6px}' +
      '.fd-chip i{width:10px;height:10px;border-radius:50%;background:#9a948a;display:inline-block}' +
      '.fd-chip.is-ok i{background:#2f9e44}.fd-chip.is-wait i{background:#e0a100}' +
      '.fd-actions{display:inline-flex;gap:6px;flex-wrap:wrap;margin-left:auto}' +
      '.fd-btn{border:1px solid #16130f;background:#16130f;color:#f4efe4;border-radius:6px;padding:4px 10px;font:inherit;cursor:pointer}' +
      '.fd-btn.is-light{background:transparent;color:#16130f}' +
      '.fd-hint{flex-basis:100%;display:none;color:#a32a17}' +
      '.fd-dock.is-prompt .fd-hint{display:block}' +
      '.fd-dock.is-prompt [data-act="phone"]{animation:fd-pulse 1.6s ease-in-out infinite}' +
      '@keyframes fd-pulse{0%,100%{box-shadow:0 0 0 0 rgba(232,65,44,.5)}50%{box-shadow:0 0 0 6px rgba(232,65,44,0)}}' +
      '@media (prefers-reduced-motion:reduce){.fd-dock.is-prompt [data-act="phone"]{animation:none}}';
    document.head.appendChild(s);
  }

  /* ---------- Cámara de este equipo ---------- */

  function friendlyError(err) {
    var t = String((err && err.message) || err);
    if (/NotAllowed|Permission/i.test(t)) { return 'Permiso denegado. Habilita la cámara para este sitio en el navegador.'; }
    if (/NotFound|no camera/i.test(t)) { return 'No se encontró ninguna cámara en este dispositivo.'; }
    if (/NotReadable|in use/i.test(t)) { return 'La cámara está siendo usada por otra aplicación.'; }
    return 'No se pudo abrir la cámara: ' + t;
  }

  function closeCamera() {
    if (!cam) { return; }
    var c = cam;
    cam = null;
    var done = function () {
      try { if (c.instance) { c.instance.clear(); } } catch (e) { /* ya limpio */ }
      if (c.overlay.parentNode) { c.overlay.parentNode.removeChild(c.overlay); }
    };
    if (!c.instance) { done(); return; }
    Promise.resolve().then(function () { return c.instance.stop(); }).then(done, done);
  }

  function openCamera(opts) {
    opts = opts || {};
    if (cam) { return; }
    if (!window.isSecureContext || !navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
      alert('La cámara de este equipo necesita HTTPS (o localhost). Usa "Conectar celular" o abre la app con https://.');
      return;
    }
    injectStyles();
    var overlay = h('div', 'fd-cam');
    overlay.innerHTML =
      '<div class="fd-cam-box" role="dialog" aria-label="Escanear con la cámara">' +
      '<div class="fd-cam-bar"><strong>Escanear con la cámara</strong><span>' +
      '<button type="button" data-act="torch" hidden>Linterna</button>' +
      '<button type="button" data-act="close">Cerrar</button></span></div>' +
      '<div id="fd-cam-view"></div><p class="fd-cam-msg" role="status"></p></div>';
    document.body.appendChild(overlay);
    var msg = overlay.querySelector('.fd-cam-msg');
    var torchBtn = overlay.querySelector('[data-act="torch"]');
    var view = overlay.querySelector('#fd-cam-view');
    msg.textContent = 'Cargando la cámara…';
    var mine = { instance: null, overlay: overlay, continuous: !!opts.continuous };
    cam = mine;

    overlay.addEventListener('click', function (e) {
      if (e.target === overlay || (e.target.closest && e.target.closest('[data-act="close"]'))) { closeCamera(); }
    });

    ensureLib('engine', '/js/barcode-engine.js?v=2', function () { return !!window.FDEngine; })
      .then(function () {
        if (cam !== mine) { return null; }
        return FDEngine.start(view, {
          onCode: function (code) {
            if (cam !== mine) { return; }
            feedback();
            emit(code, 'camara');
            if (mine.continuous) { msg.textContent = 'Leído: ' + code; } else { closeCamera(); }
          },
          onHint: function (text) { if (cam === mine && text) { msg.textContent = text; } }
        });
      })
      .then(function (controller) {
        if (!controller) { return; }
        if (cam !== mine) { controller.stop(); return; }
        mine.instance = { stop: function () { return controller.stop(); }, clear: function () { /* nada */ } };
        msg.textContent = 'Motor ' + controller.engine + '. Apunta al código de barras, a unos 15-20 cm.';
        if (controller.torchSupported) {
          var on = false;
          torchBtn.hidden = false;
          torchBtn.onclick = function () { on = !on; controller.setTorch(on); };
        }
      })
      .catch(function (err) { msg.textContent = friendlyError(err); });
  }

  document.addEventListener('keydown', function (e) {
    if (e.key === 'Escape') { closeCamera(); closeQr(); }
  });

  /* ---------- Celular vinculado (QR) ---------- */

  function schedule(ms) {
    clearTimeout(pair.timer);
    pair.timer = setTimeout(poll, ms || CFG.pollMs);
  }

  function startPolling() {
    if (pair.token && listeners.length) { schedule(400); }
  }

  function setOnline(v) {
    if (pair.online === v) { return; }
    pair.online = v;
    if (v && modal) {
      if (modal.wait) { modal.wait.textContent = 'Celular conectado. Ya puedes escanear.'; }
      setTimeout(closeQr, 1200);
    }
    refreshDocks();
  }

  function poll() {
    if (!pair.token) { return; }
    if (!listeners.length) { return; } // nadie escucha: las lecturas esperan en el servidor
    var token = pair.token;
    fetch('/escaner/sesion/' + encodeURIComponent(token) + '/lecturas?desde=' + pair.seq,
          { credentials: 'same-origin', headers: { 'Accept': 'application/json' } })
      .then(function (r) { return r.status === 404 ? { gone: true } : r.json(); })
      .then(function (d) {
        if (pair.token !== token) { return; }
        if (d.gone) { unpair(true); return; }
        if (typeof d.lastSeq !== 'number') { throw new Error('respuesta'); }
        setOnline(!!d.phoneOnline);
        (d.readings || []).forEach(function (r) {
          pair.seq = Math.max(pair.seq, r.seq);
          if (r.ageMs <= CFG.staleMs) { emit(r.code, 'celular'); }
        });
        pair.seq = Math.max(pair.seq, d.lastSeq);
        sset('sessionStorage', KEY_SEQ + token, String(pair.seq));
        schedule(document.hidden ? 4000 : CFG.pollMs);
      })
      .catch(function () { schedule(4000); });
  }

  function setPair(token) {
    if (pair.token !== token) {
      pair.token = token;
      pair.online = false;
      pair.seq = parseInt(sget('sessionStorage', KEY_SEQ + token), 10) || 0;
    }
    sset('sessionStorage', KEY_PAIR, token);
    startPolling();
    refreshDocks();
  }

  function unpair(gone) {
    var t = pair.token;
    clearTimeout(pair.timer);
    pair.token = null;
    pair.online = false;
    pair.seq = 0;
    sdel('sessionStorage', KEY_PAIR);
    if (t) {
      sdel('sessionStorage', KEY_SEQ + t);
      if (!gone) { api('DELETE', '/escaner/sesion/' + encodeURIComponent(t)).catch(function () { /* nada */ }); }
    }
    closeQr();
    refreshDocks();
  }

  function closeQr() {
    if (modal && modal.overlay.parentNode) { modal.overlay.parentNode.removeChild(modal.overlay); }
    modal = null;
  }

  function renderQr(info) {
    var body = modal.body;
    body.textContent = '';
    modal.wait = null;

    function retry() {
      var b = h('button', 'fd-modal-btn', 'Reintentar');
      b.type = 'button';
      b.addEventListener('click', pairPhone);
      var row = h('div', 'fd-actions-row');
      row.appendChild(b);
      return row;
    }

    if (info.loading) { body.appendChild(h('p', 'fd-note', 'Preparando la vinculación…')); return; }
    if (info.error) { body.appendChild(h('p', 'fd-note', info.error)); body.appendChild(retry()); return; }
    if (!info.ready) {
      body.appendChild(h('p', 'fd-note', 'Ahora mismo la app solo se puede abrir desde este computador. El celular necesita entrar por la red Wi-Fi con HTTPS.'));
      body.appendChild(h('p', 'fd-note', 'Cierra la app y ejecútala así:'));
      body.appendChild(h('code', 'fd-url', 'powershell -ExecutionPolicy Bypass -File .\\dev-lan.ps1'));
      body.appendChild(retry());
      return;
    }

    var img = h('img', 'fd-qr');
    img.alt = 'Código QR para vincular el celular';
    body.appendChild(img);
    var steps = h('ol', 'fd-steps');
    [
      'Conecta el celular a la misma red Wi-Fi que este equipo.',
      'Escanea este código con la cámara del celular y abre el enlace.',
      'La primera vez acepta el aviso del certificado (es normal: es un certificado propio).',
      'Toca «Iniciar escáner» y apunta a los productos.'
    ].forEach(function (t) { steps.appendChild(h('li', '', t)); });
    body.appendChild(steps);
    body.appendChild(h('code', 'fd-url', info.phoneUrl));
    if (/^https?:\/\/(localhost|127\.0\.0\.1)/i.test(info.phoneUrl)) {
      body.appendChild(h('p', 'fd-note', 'Ojo: este enlace usa localhost, así que solo abre en este computador. Para el celular cierra la app y ejecuta dev-lan.ps1.'));
    }
    modal.wait = h('p', 'fd-note', 'Esperando al celular…');
    body.appendChild(modal.wait);

    var row = h('div', 'fd-actions-row');
    var copy = h('button', 'fd-modal-btn', 'Copiar enlace');
    copy.type = 'button';
    copy.addEventListener('click', function () {
      try { navigator.clipboard.writeText(info.phoneUrl); copy.textContent = 'Copiado'; } catch (e) { /* sin portapapeles */ }
    });
    var off = h('button', 'fd-modal-btn', 'Desvincular');
    off.type = 'button';
    off.addEventListener('click', function () { unpair(false); });
    row.appendChild(copy);
    row.appendChild(off);
    body.appendChild(row);

    ensureLib('qr', '/js/qrcode.js', function () { return typeof qrcode === 'function'; })
      .then(function () {
        var qr = qrcode(0, 'M');
        qr.addData(info.phoneUrl);
        qr.make();
        img.src = qr.createDataURL(8, 2);
      })
      .catch(function () {
        img.remove();
        body.insertBefore(h('p', 'fd-note', 'No se pudo dibujar el QR. Abre este enlace en el celular:'), body.firstChild);
      });
  }

  function showQr(info) {
    injectStyles();
    if (!modal) {
      var overlay = h('div', 'fd-cam');
      var box = h('div', 'fd-cam-box');
      box.setAttribute('role', 'dialog');
      box.setAttribute('aria-label', 'Usar el celular como escáner');
      var bar = h('div', 'fd-cam-bar');
      bar.appendChild(h('strong', '', 'Usar el celular como escáner'));
      var close = h('button', '', 'Cerrar');
      close.type = 'button';
      close.addEventListener('click', closeQr);
      bar.appendChild(close);
      var body = h('div');
      box.appendChild(bar);
      box.appendChild(body);
      overlay.appendChild(box);
      overlay.addEventListener('click', function (e) { if (e.target === overlay) { closeQr(); } });
      document.body.appendChild(overlay);
      modal = { overlay: overlay, body: body, wait: null };
    }
    renderQr(info);
  }

  function pairPhone() {
    showQr({ loading: true });
    api('POST', '/escaner/sesion').then(function (res) {
      var d = res.data || {};
      if (!res.ok || !d.token) { throw new Error('sesion'); }
      setPair(d.token);
      if (d.phoneOnline) { setOnline(true); }
      showQr({ ready: !!d.ready, phoneUrl: d.phoneUrl });
    }).catch(function () {
      showQr({ error: 'No se pudo iniciar la vinculación. Revisa que tu sesión siga abierta e inténtalo de nuevo.' });
    });
  }

  /* ---------- Panel de estado ---------- */

  function setChip(chip, kind, text) {
    chip.className = 'fd-chip' + (kind ? ' is-' + kind : '');
    chip.querySelector('em').textContent = text;
  }

  function refreshDocks() {
    docks.forEach(function (d) {
      setChip(d.querySelector('[data-chip="lector"]'),
        (lectorNow || lectorSeen) ? 'ok' : '',
        lectorNow ? 'activo' : (lectorSeen ? 'listo (ya se usó en este equipo)' : 'sin actividad'));
      setChip(d.querySelector('[data-chip="phone"]'),
        pair.token ? (pair.online ? 'ok' : 'wait') : '',
        pair.token ? (pair.online ? 'conectado' : 'vinculado, esperando al celular') : 'sin vincular');
      d.querySelector('[data-act="phone"]').textContent = pair.token ? 'Ver QR' : 'Conectar celular';
      d.classList.toggle('is-prompt', promptOn && !lectorSeen && !pair.token);
    });
  }

  function mountDock(anchor, opts) {
    opts = opts || {};
    injectStyles();
    var dock = h('div', 'fd-dock');
    dock.innerHTML =
      '<span class="fd-chip" data-chip="lector"><i></i><b>Lector</b><em></em></span>' +
      '<span class="fd-chip" data-chip="phone"><i></i><b>Celular</b><em></em></span>' +
      '<span class="fd-actions">' +
      '<button type="button" class="fd-btn" data-act="phone">Conectar celular</button>' +
      '<button type="button" class="fd-btn is-light" data-act="camera">Cámara de este equipo</button></span>' +
      '<small class="fd-hint">¿No tienes lector conectado? Usa tu celular como escáner: toca «Conectar celular» y escanea el QR.</small>';
    dock.addEventListener('click', function (e) {
      var b = e.target.closest && e.target.closest('[data-act]');
      if (!b) { return; }
      var act = b.getAttribute('data-act');
      if (act === 'phone') { pairPhone(); }
      if (act === 'camera') { openCamera({ continuous: !!opts.continuous }); }
    });
    anchor.insertAdjacentElement('afterend', dock);
    docks.push(dock);
    refreshDocks();
    return dock;
  }

  /* ---------- Arranque ---------- */

  try { promptOn = window.matchMedia('(pointer: coarse)').matches; } catch (e) { promptOn = false; }
  setTimeout(function () { promptOn = true; refreshDocks(); }, CFG.promptAfterMs);

  document.addEventListener('visibilitychange', function () {
    if (!document.hidden && pair.token) { startPolling(); }
  });

  var stored = sget('sessionStorage', KEY_PAIR);
  if (stored) { setPair(stored); }

  window.FDScanner = {
    onScan: function (fn) { listeners.push(fn); startPolling(); },
    openCamera: openCamera,
    closeCamera: closeCamera,
    pairPhone: pairPhone,
    mountDock: mountDock,
    config: CFG
  };
})();
