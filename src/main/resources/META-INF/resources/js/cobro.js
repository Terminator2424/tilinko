(function () {
  var metodo = document.getElementById('metodo');
  if (!metodo) return;
  var caja = document.getElementById('caja-efectivo');
  var recibido = document.getElementById('recibido');
  var cambio = document.getElementById('cambio');
  var total = parseFloat(caja.getAttribute('data-total'));
  function actualizar() {
    caja.hidden = metodo.value !== 'EFECTIVO';
    var texto = recibido.value.replace(/[\s$.]/g, '').replace(',', '.');
    var dif = parseFloat(texto) - total;
    if (!texto || isNaN(dif)) { cambio.textContent = ''; return; }
    cambio.textContent = (dif < 0 ? 'Falta: $' : 'Cambio: $') + Math.abs(dif).toLocaleString('es-CO');
  }
  metodo.addEventListener('change', actualizar);
  recibido.addEventListener('input', actualizar);
  actualizar();
})();
