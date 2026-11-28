(function () {
  'use strict';
  var root = document.getElementById('ps');
  if (!root) { return; }
  var token = root.getAttribute('data-token') || '';
  var valid = root.getAttribute('data-valid') === 'true';
  var base = '/m/' + encodeURIComponent(token);
  function $(id) { return document.getElementById(id); }
  var statusEl = $('ps-status'), startBtn = $('ps-start'), torchBtn = $('ps-torch'), resultEl = $('ps-result');
  var listEl = $('ps-list'), manualIn = $('ps-manual'), manualBtn = $('ps-send');
  var controller = null, torchOn = false, ended = false, starting = false;
  var audioCtx = null, wake = null, pingTimer = null;

  function setStatus(text, kind) {
    statusEl.textContent = text;
    statusEl.className = 'ps-status' + (kind ? ' is-' + kind : '');
  }

  function beep(freq) {
    try {
      var AC = window.AudioContext || window.webkitAudioContext;
      if (!AC) { return; }
      audioCtx = audioCtx || new AC();
      var o = audioCtx.createOscillator(), g = audioCtx.createGain();
      o.type = 'square'; o.frequency.value = freq; g.gain.value = 0.06;
      o.connect(g); g.connect(audioCtx.destination);
      o.start(); o.stop(audioCtx.currentTime + 0.09);
    } catch (e) { /* sin sonido */ }
  }
  function buzz(ms) { try { if (navigator.vibrate) { navigator.vibrate(ms); } } catch (e) { /* nada */ } }

  function csrf() {
    var i = document.querySelector('input[name="csrf-token"]');
    return i ? i.value : '';
  }
  function post(path, bodyObj) {
    return fetch(base + path, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'Accept': 'application/json', 'X-CSRF-TOKEN': csrf() },
      body: JSON.stringify(bodyObj || {})
    }).then(function (r) {
      return r.json().then(
        function (j) { return { ok: r.ok, status: r.status, data: j }; },
        function () { return { ok: r.ok, status: r.status, data: {} }; });
    });
  }

  function stopScanner() {
    if (!controller) { return; }
    var c = controller;
    controller = null;
    Promise.resolve().then(function () { return c.stop(); }).catch(function () { /* nada */ });
  }

  function expire() {
    if (ended) { return; }
    ended = true;
    stopScanner();
    clearInterval(pingTimer);
    setStatus('Esta vinculación venció. Vuelve a escanear el QR en el computador.', 'bad');
    [startBtn, manualBtn, manualIn, torchBtn].forEach(function (b) { if (b) { b.disabled = true; } });
  }

  function showResult(kind, title, detail) {
    resultEl.className = 'ps-result is-' + kind;
    resultEl.textContent = '';
    var b = document.createElement('b');
    b.textContent = title;
    var s = document.createElement('span');
    s.textContent = detail;
    resultEl.appendChild(b);
    resultEl.appendChild(s);
  }

  function addHistory(d) {
    var li = document.createElement('li');
    li.textContent = (d.found ? '\u2713 ' : '? ') + (d.name || d.code);
    listEl.insertBefore(li, listEl.firstChild);
    while (listEl.children.length > 6) { listEl.removeChild(listEl.lastChild); }
  }

  function send(code) {
    if (ended) { return; }
    post('/lectura', { code: code }).then(function (res) {
      if (res.status === 404) { expire(); return; }
      if (!res.ok) {
        showResult('bad', 'No se envió', (res.data && res.data.error) || 'Error al enviar el código.');
        beep(220); buzz(200);
        return;
      }
      var d = res.data;
      if (d.found) { showResult('ok', d.name, d.code + ' \u00b7 enviado al computador'); beep(1800); }
      else { showResult('warn', 'No está en el catálogo', d.code + ' \u00b7 enviado al computador'); beep(700); }
      buzz(60);
      addHistory(d);
    }).catch(function () {
      showResult('bad', 'Sin conexión', 'No se pudo llegar al computador. Revisa el Wi-Fi.');
    });
  }

  function friendly(err) {
    var t = String((err && err.message) || err);
    if (/NotAllowed|Permission/i.test(t)) { return 'Permiso denegado. Habilita la cámara para este sitio en el navegador.'; }
    if (/NotFound|no camera/i.test(t)) { return 'No se encontró ninguna cámara.'; }
    if (/NotReadable|in use/i.test(t)) { return 'La cámara está siendo usada por otra aplicación.'; }
    return 'No se pudo abrir la cámara: ' + t;
  }

  function keepAwake() {
    try {
      if (navigator.wakeLock) {
        navigator.wakeLock.request('screen').then(function (w) { wake = w; }, function () { /* nada */ });
      }
    } catch (e) { /* nada */ }
  }
  document.addEventListener('visibilitychange', function () {
    if (!document.hidden && controller && !ended) { keepAwake(); }
  });

  function start() {
    if (ended || starting || controller) { return; }
    if (!window.isSecureContext || !navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
      setStatus('El navegador bloqueó la cámara: abre el enlace con https://. Mientras tanto puedes escribir el código abajo.', 'bad');
      return;
    }
    if (!window.FDEngine) { setStatus('No se cargó el motor de lectura.', 'bad'); return; }
    starting = true;
    startBtn.disabled = true;
    setStatus('Abriendo la cámara\u2026');
    FDEngine.start($('ps-view'), {
      onCode: function (code) {
        setStatus('Escaneando\u2026 \u00faltimo c\u00f3digo le\u00eddo: ' + code, 'ok');
        send(code);
      },
      onHint: function (text) { setStatus(text, 'bad'); }
    }).then(function (c) {
      starting = false;
      if (ended) { c.stop(); return; }
      controller = c;
      startBtn.hidden = true;
      setStatus('Escaneando (motor ' + c.engine + '). C\u00f3digo horizontal, a 15-20 cm.', 'ok');
      keepAwake();
      if (c.torchSupported) {
        torchBtn.hidden = false;
        torchBtn.onclick = function () { torchOn = !torchOn; c.setTorch(torchOn); };
      }
    }).catch(function (err) {
      starting = false;
      startBtn.disabled = false;
      setStatus(friendly(err), 'bad');
    });
  }

  function ping() {
    post('/ping', {}).then(function (res) { if (res.status === 404) { expire(); } }).catch(function () { /* sin red */ });
  }

  startBtn.addEventListener('click', start);
  manualBtn.addEventListener('click', function () {
    var v = manualIn.value.trim();
    if (v) { send(v); manualIn.value = ''; }
  });
  manualIn.addEventListener('keydown', function (e) {
    if (e.key === 'Enter') { e.preventDefault(); manualBtn.click(); }
  });

  if (!valid) {
    expire();
  } else {
    ping();
    pingTimer = setInterval(ping, 5000);
  }
})();