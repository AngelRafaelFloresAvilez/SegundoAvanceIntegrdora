function abrirModal(id) {
    document.getElementById(id).classList.add('abierto');
}

function cerrarModal(id) {
    document.getElementById(id).classList.remove('abierto');
}

document.addEventListener('click', function (e) {
    if (e.target.classList.contains('modal')) {
        e.target.classList.remove('abierto');
    }
});

function nuevaPulsera() {
    var f = document.getElementById('formPulsera');
    f.reset();
    document.getElementById('tituloPulsera').textContent = 'Nueva pulsera';
    f.accion.value = 'crear';
    f.codigo.readOnly = false;
    document.getElementById('grupoStock').style.display = '';
    f.stockActual.disabled = false;
    f.stockActual.value = '0';
    abrirModal('modalPulsera');
}

function editarPulsera(btn) {
    var d = btn.dataset;
    var f = document.getElementById('formPulsera');
    f.reset();
    document.getElementById('tituloPulsera').textContent = 'Editar pulsera';
    f.accion.value = 'editar';
    f.codigo.value = d.codigo;
    f.codigo.readOnly = true;
    f.nombre.value = d.nombre;
    f.tipoPiedra.value = d.piedra;
    f.diseno.value = d.diseno;
    f.talla.value = d.talla;
    f.precioVenta.value = d.precio;
    f.stockMinimo.value = d.minimo;
    f.descripcion.value = d.descripcion;
    f.receta.value = d.receta;
    document.getElementById('grupoStock').style.display = 'none';
    f.stockActual.disabled = true;
    abrirModal('modalPulsera');
}

function producirPulsera(btn) {
    var d = btn.dataset;
    var f = document.getElementById('formProducir');
    f.codigo.value = d.codigo;
    f.cantidad.value = '1';
    document.getElementById('textoProducir').textContent = d.codigo + ' - ' + d.nombre;
    document.getElementById('recetaProducir').textContent = d.receta ? 'Receta: ' + d.receta : 'Esta pulsera no tiene receta configurada';
    abrirModal('modalProducir');
}

function nuevoMaterial() {
    var f = document.getElementById('formMaterial');
    f.reset();
    document.getElementById('tituloMaterial').textContent = 'Nuevo material';
    f.accion.value = 'crear';
    f.elements['id'].readOnly = false;
    document.getElementById('grupoCantidad').style.display = '';
    f.cantidadDisponible.disabled = false;
    f.cantidadDisponible.value = '0';
    ajustarUnidadMaterial(f);
    abrirModal('modalMaterial');
}

/* Las piezas se cuentan en enteros; metros y gramos admiten hasta 2 decimales. */
function pasoUnidad(unidad) {
    return unidad === 'piezas' ? '1' : '0.01';
}

function textoUnidad(unidad) {
    return unidad === 'piezas'
        ? 'En piezas: solo números enteros (ejemplo: 25)'
        : 'En ' + unidad + ': hasta 2 decimales (ejemplo: 12.5)';
}

function ajustarUnidadMaterial(f) {
    var unidad = f.unidadMedida.value;
    f.cantidadDisponible.step = pasoUnidad(unidad);
    f.stockMinimo.step = pasoUnidad(unidad);
    f.querySelectorAll('.unidad-ayuda').forEach(function (ayuda) {
        ayuda.textContent = textoUnidad(unidad);
    });
}

function editarMaterial(btn) {
    var d = btn.dataset;
    var f = document.getElementById('formMaterial');
    f.reset();
    document.getElementById('tituloMaterial').textContent = 'Editar material';
    f.accion.value = 'editar';
    f.elements['id'].value = d.id;
    f.elements['id'].readOnly = true;
    f.nombre.value = d.nombre;
    f.categoria.value = d.categoria;
    f.unidadMedida.value = d.unidad;
    f.stockMinimo.value = String(parseFloat(d.minimo));
    document.getElementById('grupoCantidad').style.display = 'none';
    f.cantidadDisponible.disabled = true;
    ajustarUnidadMaterial(f);
    abrirModal('modalMaterial');
}

function reabastecerMaterial(btn) {
    var d = btn.dataset;
    var f = document.getElementById('formReabastecer');
    f.elements['id'].value = d.id;
    f.cantidad.value = '';
    f.cantidad.step = pasoUnidad(d.unidad);
    f.cantidad.min = pasoUnidad(d.unidad);
    document.getElementById('ayudaReabastecer').textContent = textoUnidad(d.unidad);
    document.getElementById('textoReabastecer').textContent = d.id + ' - ' + d.nombre + ' (' + d.unidad + ')';
    abrirModal('modalReabastecer');
}

function dinero(valor) {
    return '$' + valor.toLocaleString('es-MX', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

function recalcularVenta() {
    var total = 0;
    document.querySelectorAll('#filasVenta .fila-venta').forEach(function (fila) {
        var opcion = fila.querySelector('select').selectedOptions[0];
        var entrada = fila.querySelector('input');
        var cantidad = parseInt(entrada.value, 10) || 0;
        var precio = parseFloat(opcion.dataset.precio) || 0;
        var subtotal = precio * cantidad;
        entrada.max = opcion.dataset.stock || '';
        fila.querySelector('.subtotal').textContent = dinero(subtotal);
        total += subtotal;
    });
    document.getElementById('totalVenta').textContent = dinero(total);
}

function agregarFilaVenta() {
    if (document.querySelectorAll('#filasVenta .fila-venta').length >= 20) {
        var caja = document.getElementById('errorVenta');
        caja.textContent = 'Una venta admite máximo 20 renglones';
        caja.style.display = '';
        return;
    }
    var plantilla = document.getElementById('plantillaFila');
    var fila = plantilla.content.firstElementChild.cloneNode(true);
    document.getElementById('filasVenta').appendChild(fila);
    recalcularVenta();
}

function quitarFilaVenta(btn) {
    var contenedor = document.getElementById('filasVenta');
    if (contenedor.children.length > 1) {
        btn.closest('.fila-venta').remove();
    }
    recalcularVenta();
}

function abrirVenta() {
    document.getElementById('filasVenta').innerHTML = '';
    document.getElementById('errorVenta').style.display = 'none';
    agregarFilaVenta();
    abrirModal('modalVenta');
}

document.addEventListener('input', function (e) {
    if (e.target.closest && e.target.closest('#filasVenta')) {
        recalcularVenta();
    }
});

document.addEventListener('change', function (e) {
    if (e.target.closest && e.target.closest('#filasVenta')) {
        recalcularVenta();
    }
});

function mostrarPassword() {
    var campo = document.getElementById('password');
    campo.type = campo.type === 'password' ? 'text' : 'password';
}

document.addEventListener('click', function (e) {
    var panel = document.querySelector('.notificaciones');
    if (panel && !panel.contains(e.target)) {
        panel.removeAttribute('open');
    }
});

/* ===================== Validaciones en el navegador =====================
   El servidor vuelve a validar todo; esto solo avisa antes de enviar el formulario. */

var NOMBRE_VALIDO = /^[\p{L}\p{N} .,'()\/#&-]+$/u;
var TIENE_LETRA = /\p{L}/u;
var SOLO_LETRAS = /^[\p{L} ]+$/u;
var LETRAS_NUMEROS = /^[\p{L}\p{N} ]+$/u;
var CLAVE = /^[A-Za-z0-9-]{1,10}$/;
var RECETA = /^\s*[A-Za-z0-9-]+\s*:\s*\d+(\.\d{1,2})?\s*(,\s*[A-Za-z0-9-]+\s*:\s*\d+(\.\d{1,2})?\s*)*$/;
var DOS_DECIMALES = /^\d+(\.\d{1,2})?$/;

function errorFormulario(form, mensaje) {
    var caja = form.querySelector('.error-form');
    if (!caja) {
        caja = document.createElement('div');
        caja.className = 'alerta error error-form';
        form.insertBefore(caja, form.firstChild);
    }
    caja.textContent = mensaje;
    caja.style.display = mensaje ? '' : 'none';
    return !mensaje;
}

function limpiarTexto(valor) {
    return valor.trim().replace(/\s+/g, ' ');
}

function revisarNombre(valor, campo) {
    if (!valor) return 'El ' + campo + ' es obligatorio';
    if (valor.length > 100) return 'El ' + campo + ' admite máximo 100 caracteres';
    if (!TIENE_LETRA.test(valor)) return 'El ' + campo + ' debe contener letras, no solo números o símbolos';
    if (!NOMBRE_VALIDO.test(valor)) return 'El ' + campo + " solo admite letras, números, espacios y . , - ' ( ) / # &";
    return '';
}

function revisarNumero(texto, campo, minimo, maximo, entero) {
    if (texto === '') return campo + ' es obligatorio';
    if (/^-\d/.test(texto)) return campo + ' no puede ser negativo';
    if (!/^\d+(\.\d+)?$/.test(texto)) return campo + ' debe ser un número válido';
    if (!DOS_DECIMALES.test(texto)) return campo + (entero ? ' debe ser un número entero' : ' debe ser un número con máximo 2 decimales');
    var valor = parseFloat(texto);
    if (entero && valor !== Math.floor(valor)) return campo + ' debe ser un número entero';
    if (valor < minimo) return campo + ' debe ser mayor o igual a ' + minimo;
    if (valor > maximo) return campo + ' no puede ser mayor a ' + maximo.toLocaleString('es-MX');
    return '';
}

function validarPulseraForm(f) {
    var nombre = limpiarTexto(f.nombre.value);
    var piedra = limpiarTexto(f.tipoPiedra.value);
    var diseno = limpiarTexto(f.diseno.value);
    var codigo = f.codigo.value.trim();
    var error = '';
    if (f.accion.value === 'crear' && codigo && !CLAVE.test(codigo)) error = 'El código solo admite letras, números y guiones (máximo 10)';
    error = error || revisarNombre(nombre, 'nombre');
    if (!error && !piedra) error = 'El tipo de piedra es obligatorio';
    if (!error && (piedra.length > 50 || !SOLO_LETRAS.test(piedra))) error = 'El tipo de piedra solo admite letras y espacios (máximo 50)';
    if (!error && diseno && (diseno.length > 30 || !LETRAS_NUMEROS.test(diseno))) error = 'El diseño solo admite letras, números y espacios (máximo 30)';
    error = error || revisarNumero(f.precioVenta.value.trim(), 'El precio', 0.01, 1000000, false);
    // Existencias iniciales es opcional: vacío cuenta como 0 (igual que en el servidor)
    if (!error && f.accion.value === 'crear' && f.stockActual.value.trim() !== '') error = revisarNumero(f.stockActual.value.trim(), 'Las existencias iniciales', 0, 1000000, true);
    error = error || revisarNumero(f.stockMinimo.value.trim(), 'El stock mínimo', 0, 1000000, true);
    if (!error && f.descripcion.value.length > 400) error = 'La descripción admite máximo 400 caracteres';
    var receta = f.receta.value.trim();
    if (!error && receta) {
        if (!RECETA.test(receta)) {
            error = 'La receta debe tener el formato MP-01:21, MP-06:0.5';
        } else {
            var vistos = {};
            var enPiezas = (f.dataset.piezas || '').toUpperCase().split(',');
            receta.split(',').forEach(function (par) {
                var id = par.split(':')[0].trim().toUpperCase();
                var cantidad = parseFloat(par.split(':')[1]);
                if (!error && vistos[id]) error = 'La receta tiene el material ' + id + ' repetido; súmalo en un solo renglón';
                if (!error && cantidad <= 0) error = 'Las cantidades de la receta deben ser mayores a cero';
                if (!error && enPiezas.indexOf(id) >= 0 && cantidad !== Math.floor(cantidad)) {
                    error = 'El material ' + id + ' se mide en piezas: su cantidad en la receta debe ser un número entero';
                }
                vistos[id] = true;
            });
        }
    }
    return errorFormulario(f, error);
}

function validarProducirForm(f) {
    return errorFormulario(f, revisarNumero(f.cantidad.value.trim(), 'La cantidad a producir', 1, 10000, true));
}

function validarMaterialForm(f) {
    var id = f.elements['id'].value.trim();
    var piezas = f.unidadMedida.value === 'piezas';
    var error = '';
    if (f.accion.value === 'crear' && id && !CLAVE.test(id)) error = 'El ID solo admite letras, números y guiones (máximo 10)';
    error = error || revisarNombre(limpiarTexto(f.nombre.value), 'nombre');
    if (!error && !f.categoria.value) error = 'Selecciona una categoría';
    if (!error && !f.unidadMedida.value) error = 'Selecciona una unidad de medida';
    // La cantidad inicial es opcional: vacío cuenta como 0 (igual que en el servidor)
    if (!error && f.accion.value === 'crear' && f.cantidadDisponible.value.trim() !== '') error = revisarNumero(f.cantidadDisponible.value.trim(), 'La cantidad inicial', 0, 10000000, piezas);
    error = error || revisarNumero(f.stockMinimo.value.trim(), 'El stock mínimo', 0, 10000000, piezas);
    return errorFormulario(f, error);
}

function validarReabastecerForm(f) {
    var texto = document.getElementById('textoReabastecer').textContent;
    var piezas = texto.indexOf('(piezas)') >= 0;
    var error = revisarNumero(f.cantidad.value.trim(), 'La cantidad a reabastecer', 0.01, 10000000, piezas);
    return errorFormulario(f, error);
}

function validarVenta(f) {
    var filas = document.querySelectorAll('#filasVenta .fila-venta');
    var vistos = {};
    var total = 0;
    var error = '';
    if (filas.length === 0) error = 'Agrega al menos una pulsera a la venta';
    if (filas.length > 20) error = 'Una venta admite máximo 20 renglones';
    filas.forEach(function (fila, i) {
        if (error) return;
        var select = fila.querySelector('select');
        var opcion = select.selectedOptions[0];
        var texto = fila.querySelector('input').value.trim();
        if (!select.value) { error = 'Selecciona una pulsera en el renglón ' + (i + 1); return; }
        if (vistos[select.value]) { error = 'La pulsera ' + select.value + ' está repetida; usa un solo renglón con la cantidad total'; return; }
        vistos[select.value] = true;
        if (!/^\d+$/.test(texto) || parseInt(texto, 10) < 1) { error = 'La cantidad del renglón ' + (i + 1) + ' debe ser un número entero mayor a cero'; return; }
        var stock = parseInt(opcion.dataset.stock, 10);
        if (parseInt(texto, 10) > stock) { error = 'Solo hay ' + stock + ' pieza(s) de ' + select.value + ' en stock'; return; }
        total += parseInt(texto, 10) * parseFloat(opcion.dataset.precio);
    });
    if (!error && !f.metodoPago.value) error = 'Selecciona el método de pago';
    if (!error && total <= 0) error = 'El total de la venta debe ser mayor a cero';
    var caja = document.getElementById('errorVenta');
    caja.textContent = error;
    caja.style.display = error ? '' : 'none';
    if (error) return false;
    var boton = f.querySelector('button[type="submit"]');
    if (boton.disabled) return false;
    boton.disabled = true;
    boton.textContent = 'Registrando...';
    return true;
}

function validarLogin(f) {
    var correo = f.correo.value.trim();
    var error = '';
    if (!correo && !f.password.value) error = 'Escribe tu correo y tu contraseña';
    else if (!correo) error = 'Escribe tu correo electrónico';
    else if (!/^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/.test(correo)) error = 'Escribe un correo válido, por ejemplo nombre@dominio.com';
    else if (!f.password.value) error = 'Escribe tu contraseña';
    return errorFormulario(f, error);
}
