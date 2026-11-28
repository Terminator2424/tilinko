(function () {
  var code = document.getElementById('code');
  var name = document.getElementById('name');
  var price = document.getElementById('unitPrice');
  var category = document.getElementById('category');
  var status = document.getElementById('scan-status');
  if (!code || !name) { return; }

  var seq = 0;

  function normalize(v) { return v.toUpperCase().replace(/\s+/g, ''); }

  function setStatus(text, kind, link) {
    if (!status) { return; }
    status.textContent = text;
    status.className = 'form-text ' + (kind === 'warn' ? 'text-danger' : 'text-success');
    if (link) {
      status.appendChild(document.createTextNode(' '));
      var a = document.createElement('a');
      a.href = link;
      a.textContent = 'Editar ese producto';
      status.appendChild(a);
    }
  }

  var NOTES = {
    UNAVAILABLE: 'Sin conexión a internet o servicio no disponible: escribe el nombre a mano.',
    NOT_FOUND: 'No está en la base pública: escribe el nombre a mano.',
    DISABLED: 'Código leído. Completa el nombre y el precio.',
    SKIPPED: 'Código leído. Completa el nombre y el precio.'
  };

  function lookup(value) {
    var mine = ++seq;
    setStatus('Buscando ' + value + '\u2026', 'ok');
    fetch('/barcode/' + encodeURIComponent(value), {
      credentials: 'same-origin',
      headers: { Accept: 'application/json' }
    })
      .then(function (r) { return r.ok ? r.json() : null; })
      .then(function (d) {
        if (mine !== seq) { return; }
        if (!d) { setStatus('Código leído: ' + value + '. Completa el nombre y el precio.', 'ok'); name.focus(); return; }
        if (d.exists && d.product) {
          setStatus('Ya existe: ' + d.product.name + ' (' + d.product.code + ').', 'warn', '/productos/' + d.product.id + '/editar');
          return;
        }
        if (d.suggestion) {
          if (!name.value) { name.value = d.suggestion.name; }
          if (category && !category.value && d.suggestion.category) { category.value = d.suggestion.category; }
          setStatus('Sugerido por ' + d.suggestion.source + ' (revisa el nombre y la categoría). El precio lo pones tú.', 'ok');
          if (price) { price.focus(); }
          return;
        }
        setStatus(NOTES[d.external] || NOTES.SKIPPED, 'ok');
        name.focus();
      })
      .catch(function () {
        if (mine !== seq) { return; }
        setStatus('Código leído: ' + value + '. Completa el nombre y el precio.', 'ok');
        name.focus();
      });
  }

  if (window.FDScanner && !code.readOnly) {
    FDScanner.onScan(function (value) {
      code.value = normalize(value);
      lookup(code.value);
    });
    FDScanner.mountDock(code.closest('.mb-3') || code.parentNode, { continuous: false });
  }

  // Escribir el código a mano y pulsar Enter hace la misma búsqueda en vez de enviar el formulario.
  code.addEventListener('keydown', function (e) {
    if (e.key === 'Enter') {
      e.preventDefault();
      var v = normalize(code.value);
      if (v && !code.readOnly) { lookup(v); } else { name.focus(); }
    }
  });

  code.addEventListener('input', function () { code.value = normalize(code.value); });

  if (!code.readOnly && !code.value) {
    code.focus();
  } else {
    name.focus();
  }
})();