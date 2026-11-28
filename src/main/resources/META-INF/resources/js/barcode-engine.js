/* Motor de lectura de códigos de barras de FacturaDIAN.
 *  - Usa BarcodeDetector nativo sobre el video (Chrome y Samsung Internet en Android).
 *    Si no existe, usa html5-qrcode (ZXing en JavaScript).
 *  - Descarta lecturas con dígito verificador inválido y exige confirmar el mismo código varias veces seguidas.
 * Uso: FDEngine.start(contenedor, { onCode: fn(codigo), onHint: fn(texto) })
 *      -> Promise<{ engine, torchSupported, setTorch(bool), stop() }> */
(function () {
  'use strict';
  if (window.FDEngine) { return; }

  var WINDOW_MS = 1600, COOLDOWN_MS = 2000, DETECT_EVERY_MS = 90, HINT_AFTER_BAD = 6;
  var CONFIRM_NATIVE = 2, CONFIRM_ZXING = 3;
  var FORMATS = ['ean_13', 'ean_8', 'upc_a', 'upc_e', 'code_128', 'code_39', 'qr_code'];

  /* Dígito verificador GTIN (EAN-8, UPC-A, EAN-13): pesos 3,1,3,1... desde la derecha, sin contar el verificador. */
  function gtinOk(code) {
    var n = code.length, sum = 0;
    for (var i = 0; i < n - 1; i++) {
      var d = code.charCodeAt(n - 2 - i) - 48;
      sum += (i % 2 === 0) ? d * 3 : d;
    }
    return (10 - (sum % 10)) % 10 === code.charCodeAt(n - 1) - 48;
  }

  function isGtinShape(code) {
    return /^\d+$/.test(code) && (code.length === 8 || (code.length >= 12 && code.length <= 14));
  }

  function makeFilter(confirm, onCode, onBad) {
    var seen = {}, accepted = {}, bad = 0, badAt = 0;
    return function push(raw, fmt) {
      var code = String(raw == null ? '' : raw).trim();
      if (code.length < 3) { return; }
      var f = String(fmt || '').toLowerCase();
      var needsCheck = f ? (f === 'ean_13' || f === 'ean_8' || f === 'upc_a') : (isGtinShape(code) && code.length !== 8);
      var now = Date.now();
      if (needsCheck && !(/^\d+$/.test(code) && gtinOk(code))) {
        if (now - badAt > 3000) { bad = 0; }
        badAt = now;
        bad++;
        if (bad === HINT_AFTER_BAD && onBad) { onBad(); }
        return;
      }
      var s = seen[code];
      if (!s || now - s.t > WINDOW_MS) { s = seen[code] = { n: 0, t: now }; }
      s.n++;
      s.t = now;
      if (s.n < confirm) { return; }
      if (accepted[code] && now - accepted[code] < COOLDOWN_MS) { return; }
      accepted[code] = now;
      delete seen[code];
      bad = 0;
      onCode(code);
    };
  }

  function stopStream(stream) {
    try { stream.getTracks().forEach(function (t) { t.stop(); }); } catch (e) { /* nada */ }
  }

  /* ---------- Motor nativo ---------- */

  function startNative(container, push) {
    var video = document.createElement('video');
    video.setAttribute('playsinline', '');
    video.setAttribute('muted', '');
    video.muted = true;
    video.autoplay = true;
    video.style.cssText = 'display:block;width:100%;max-height:60vh;object-fit:cover;background:#000;border-radius:8px';
    var guide = document.createElement('div');
    guide.style.cssText = 'position:absolute;left:8%;right:8%;top:50%;height:2px;background:rgba(232,65,44,.85);pointer-events:none';
    container.textContent = '';
    container.style.position = 'relative';
    container.appendChild(video);
    container.appendChild(guide);

    var stream = null, track = null, detector = null, timer = null, stopped = false, busy = false;

    function stop() {
      stopped = true;
      clearInterval(timer);
      if (stream) { stopStream(stream); stream = null; }
      video.srcObject = null;
      container.textContent = '';
    }

    return BarcodeDetector.getSupportedFormats()
      .then(function (supported) {
        var formats = FORMATS.filter(function (f) { return supported.indexOf(f) !== -1; });
        if (!formats.length) { throw new Error('El navegador no soporta los formatos necesarios'); }
        detector = new BarcodeDetector({ formats: formats });
        return navigator.mediaDevices.getUserMedia({
          video: { facingMode: { ideal: 'environment' }, width: { ideal: 1920 }, height: { ideal: 1080 } },
          audio: false
        });
      })
      .then(function (s) {
        stream = s;
        track = s.getVideoTracks()[0];
        video.srcObject = s;
        return video.play();
      })
      .then(function () {
        var caps = {};
        try { caps = track.getCapabilities ? track.getCapabilities() : {}; } catch (e) { caps = {}; }
        try {
          if (caps.focusMode && caps.focusMode.indexOf('continuous') !== -1) {
            track.applyConstraints({ advanced: [{ focusMode: 'continuous' }] }).catch(function () { /* nada */ });
          }
        } catch (e) { /* nada */ }
        timer = setInterval(function () {
          if (stopped || busy || video.readyState < 2) { return; }
          busy = true;
          detector.detect(video)
            .then(function (found) { found.forEach(function (b) { push(b.rawValue, b.format); }); })
            .catch(function () { /* cuadro sin código */ })
            .then(function () { busy = false; });
        }, DETECT_EVERY_MS);
        return {
          engine: 'nativo (BarcodeDetector)',
          torchSupported: !!caps.torch,
          setTorch: function (on) {
            try { track.applyConstraints({ advanced: [{ torch: !!on }] }).catch(function () { /* nada */ }); } catch (e) { /* nada */ }
          },
          stop: stop
        };
      })
      .catch(function (err) { stop(); throw err; });
  }

  /* ---------- Motor de respaldo (html5-qrcode / ZXing en JS) ---------- */

  function ensureZxing() {
    if (typeof Html5Qrcode !== 'undefined') { return Promise.resolve(); }
    return new Promise(function (resolve, reject) {
      var s = document.createElement('script');
      s.src = '/js/html5-qrcode.min.js';
      s.onload = resolve;
      s.onerror = function () { reject(new Error('No se pudo cargar html5-qrcode')); };
      document.head.appendChild(s);
    });
  }

  function startZxing(container, push) {
    return ensureZxing().then(function () {
      var F = Html5QrcodeSupportedFormats;
      var inst = new Html5Qrcode(container.id, {
        formatsToSupport: [F.EAN_13, F.EAN_8, F.UPC_A, F.UPC_E, F.CODE_128, F.CODE_39, F.QR_CODE],
        useBarCodeDetectorIfSupported: false,
        verbose: false
      });
      function config(withVideo) {
        var c = {
          fps: 15,
          disableFlip: true,
          qrbox: function (w) { var width = Math.min(w - 20, 340); return { width: width, height: Math.round(width * 0.5) }; }
        };
        if (withVideo) {
          c.videoConstraints = { facingMode: 'environment', width: { ideal: 1920 }, height: { ideal: 1080 } };
        }
        return c;
      }
      function onOk(text, result) {
        var name = result && result.result && result.result.format && result.result.format.formatName;
        push(text, name);
      }
      function begin(withVideo) {
        return inst.start({ facingMode: 'environment' }, config(withVideo), onOk, function () { /* sin código */ });
      }
      return begin(true).catch(function () { return begin(false); }).then(function () {
        var torch = null;
        try {
          var t = inst.getRunningTrackCameraCapabilities().torchFeature();
          if (t.isSupported()) { torch = t; }
        } catch (e) { /* sin linterna */ }
        return {
          engine: 'ZXing (JavaScript)',
          torchSupported: !!torch,
          setTorch: function (on) { if (torch) { torch.apply(!!on); } },
          stop: function () {
            return Promise.resolve().then(function () { return inst.stop(); })
              .then(function () { try { inst.clear(); } catch (e) { /* nada */ } }, function () { /* nada */ });
          }
        };
      });
    });
  }

  /* ---------- API ---------- */

  function start(container, opts) {
    opts = opts || {};
    function onBad() {
      if (opts.onHint) { opts.onHint('Lectura dudosa descartada: acércate un poco, enfoca y mantén el celular quieto.'); }
    }
    var onCode = opts.onCode || function () { /* nada */ };
    if ('BarcodeDetector' in window) {
      return startNative(container, makeFilter(CONFIRM_NATIVE, onCode, onBad)).catch(function (err) {
        var t = String(err && err.name) + ' ' + String(err && err.message);
        if (/NotAllowed|Permission|NotFound|NotReadable|Security/i.test(t)) { throw err; }
        return startZxing(container, makeFilter(CONFIRM_ZXING, onCode, onBad));
      });
    }
    return startZxing(container, makeFilter(CONFIRM_ZXING, onCode, onBad));
  }

  window.FDEngine = { start: start, gtinOk: gtinOk };
})();