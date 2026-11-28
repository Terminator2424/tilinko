(function () {
  var efectivo = parseFloat(document.getElementById('arqueo').getAttribute('data-efectivo'));
  var base = document.getElementById('base'), contado = document.getElementById('contado'), out = document.getElementById('diferencia');
  function num(e) { return parseFloat(e.value.replace(/[\s$.]/g, '').replace(',', '.')); }
  function calc() {
    if (isNaN(num(contado))) { out.textContent = ''; return; }
    var d = num(contado) - (num(base) || 0) - efectivo;
    out.textContent = Math.abs(d) < 0.01 ? 'La caja cuadra' : (d < 0 ? 'Faltan: $' : 'Sobran: $') + Math.abs(d).toLocaleString('es-CO');
  }
  base.addEventListener('input', calc);
  contado.addEventListener('input', calc);
})();
