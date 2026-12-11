<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="es_MX"/>
<jsp:include page="/WEB-INF/vistas/fragmentos/cabecera.jsp"/>

<h1>Materia prima</h1>
<p class="subtitulo">Aquí tienes el inventario de materia prima que hay en el negocio</p>

<form class="barra" method="get" action="${ctx}/materia-prima">
    <input type="search" name="q" placeholder="Buscar material..." value="<c:out value='${param.q}'/>">
    <select name="categoria" onchange="this.form.submit()">
        <option value="">Categoría: Todas</option>
        <c:forEach var="cat" items="${categorias}">
            <option value="<c:out value='${cat}'/>" ${param.categoria == cat ? 'selected' : ''}><c:out value="${cat}"/></option>
        </c:forEach>
    </select>
    <select name="unidad" onchange="this.form.submit()">
        <option value="">Unidad: Todas</option>
        <c:forEach var="u" items="${unidades}">
            <option value="${u}" ${param.unidad == u ? 'selected' : ''}>${u}</option>
        </c:forEach>
    </select>
    <button type="submit" class="btn claro">Buscar</button>
    <span class="espacio"></span>
    <button type="button" class="btn" onclick="nuevoMaterial()">+ Nuevo material</button>
</form>

<div class="tarjeta">
    <table>
        <thead>
        <tr>
            <th>ID</th><th>Nombre del insumo</th><th>Categoría</th><th>Stock disponible</th>
            <th>Unidad de medida</th><th>Estado</th><th>Acciones</th>
        </tr>
        </thead>
        <tbody>
        <c:forEach var="m" items="${materiales}">
            <tr>
                <td><c:out value="${m.id}"/></td>
                <td><c:out value="${m.nombre}"/></td>
                <td><c:out value="${m.categoria}"/></td>
                <td><fmt:formatNumber value="${m.cantidadDisponible}" maxFractionDigits="2"/></td>
                <td><c:out value="${m.unidadMedida}"/></td>
                <td><span class="badge ${m.claseEstado}">${m.estado}</span></td>
                <td>
                    <div class="acciones">
                        <button type="button" class="icono-btn" title="Editar"
                                data-id="<c:out value='${m.id}'/>"
                                data-nombre="<c:out value='${m.nombre}'/>"
                                data-categoria="<c:out value='${m.categoria}'/>"
                                data-unidad="<c:out value='${m.unidadMedida}'/>"
                                data-minimo="${m.stockMinimo}"
                                onclick="editarMaterial(this)">✎</button>
                        <button type="button" class="icono-btn" title="Reabastecer stock"
                                data-id="<c:out value='${m.id}'/>"
                                data-nombre="<c:out value='${m.nombre}'/>"
                                data-unidad="<c:out value='${m.unidadMedida}'/>"
                                onclick="reabastecerMaterial(this)">＋</button>
                        <form method="post" action="${ctx}/materia-prima" onsubmit="return confirm('¿Eliminar este material?')"><input type="hidden" name="csrf" value="${sessionScope.csrf}">
                            <input type="hidden" name="accion" value="eliminar">
                            <input type="hidden" name="id" value="<c:out value='${m.id}'/>">
                            <button type="submit" class="icono-btn" title="Eliminar">🗑</button>
                        </form>
                    </div>
                </td>
            </tr>
        </c:forEach>
        <c:if test="${empty materiales}"><tr><td colspan="7" class="vacio">No se encontraron materiales</td></tr></c:if>
        </tbody>
    </table>
</div>

<div class="modal" id="modalMaterial">
    <div class="modal-caja">
        <h2 id="tituloMaterial">Nuevo material</h2>
        <form id="formMaterial" novalidate onsubmit="return validarMaterialForm(this)" method="post" action="${ctx}/materia-prima"><input type="hidden" name="csrf" value="${sessionScope.csrf}">
            <input type="hidden" name="accion" value="crear">
            <div class="campos">
                <div class="campo">
                    <label>ID</label>
                    <input type="text" name="id" placeholder="Automático si se deja vacío" maxlength="10" pattern="[A-Za-z0-9-]+" title="Solo letras, números y guiones">
                </div>
                <div class="campo">
                    <label>Nombre del insumo</label>
                    <input type="text" name="nombre" maxlength="100" required>
                </div>
                <div class="campo">
                    <label>Categoría</label>
                    <select name="categoria" required>
                        <c:forEach var="cat" items="${categorias}"><option value="<c:out value='${cat}'/>"><c:out value="${cat}"/></option></c:forEach>
                    </select>
                </div>
                <div class="campo">
                    <label>Unidad de medida</label>
                    <select name="unidadMedida" required onchange="ajustarUnidadMaterial(this.form)">
                        <c:forEach var="u" items="${unidades}"><option value="${u}">${u}</option></c:forEach>
                    </select>
                </div>
                <div class="campo" id="grupoCantidad">
                    <label>Cantidad inicial</label>
                    <input type="number" name="cantidadDisponible" min="0" max="10000000" step="1" value="0">
                    <div class="ayuda unidad-ayuda"></div>
                </div>
                <div class="campo">
                    <label>Stock mínimo</label>
                    <input type="number" name="stockMinimo" min="0" max="10000000" step="1" value="10" required>
                    <div class="ayuda unidad-ayuda"></div>
                </div>
            </div>
            <div class="modal-pie">
                <button type="button" class="btn claro" onclick="cerrarModal('modalMaterial')">Cancelar</button>
                <button type="submit" class="btn">Guardar</button>
            </div>
        </form>
    </div>
</div>

<div class="modal" id="modalReabastecer">
    <div class="modal-caja">
        <h2>Reabastecer stock</h2>
        <p id="textoReabastecer" class="subtitulo" style="margin-bottom:16px"></p>
        <form id="formReabastecer" novalidate onsubmit="return validarReabastecerForm(this)" method="post" action="${ctx}/materia-prima"><input type="hidden" name="csrf" value="${sessionScope.csrf}">
            <input type="hidden" name="accion" value="reabastecer">
            <input type="hidden" name="id">
            <div class="campo">
                <label>Cantidad que ingresa</label>
                <input type="number" name="cantidad" min="1" max="10000000" step="1" required>
                <div class="ayuda" id="ayudaReabastecer"></div>
            </div>
            <div class="modal-pie">
                <button type="button" class="btn claro" onclick="cerrarModal('modalReabastecer')">Cancelar</button>
                <button type="submit" class="btn">Reabastecer</button>
            </div>
        </form>
    </div>
</div>

<jsp:include page="/WEB-INF/vistas/fragmentos/pie.jsp"/>
