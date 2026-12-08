package com.proyecto.servicio;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.proyecto.modelo.Alerta;
import com.proyecto.modelo.FilaReporte;
import com.proyecto.modelo.Movimiento;
import com.proyecto.modelo.Venta;

import java.awt.Color;
import java.io.OutputStream;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Genera en PDF los mismos reportes de la pantalla Reportes (con OpenPDF):
 * resumen del periodo, top de pulseras, ventas por piedra, valuación del inventario,
 * lista crítica de reabastecimiento (en el orden de la cola), ventas del periodo y bitácora.
 */
public class ReportePdf {

    private static final Color CAFE = new Color(0x5B, 0x4A, 0x3F);
    private static final Color FONDO = new Color(0xF3, 0xEE, 0xE8);
    private static final Font TITULO = new Font(Font.HELVETICA, 18, Font.BOLD, CAFE);
    private static final Font SUBTITULO = new Font(Font.HELVETICA, 12, Font.BOLD, CAFE);
    private static final Font NORMAL = new Font(Font.HELVETICA, 9);
    private static final Font NEGRITA = new Font(Font.HELVETICA, 9, Font.BOLD);
    private static final Font GRIS = new Font(Font.HELVETICA, 8, Font.ITALIC, Color.GRAY);
    private static final Font ENCABEZADO = new Font(Font.HELVETICA, 9, Font.BOLD, Color.WHITE);

    private final NumberFormat moneda = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-MX"));
    private final NumberFormat numero = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-MX"));

    public ReportePdf() {
        numero.setMaximumFractionDigits(2);
    }

    public void generar(Almacen almacen, int dias, String usuario, OutputStream salida) throws DocumentException {
        Document doc = new Document(PageSize.LETTER, 40, 40, 40, 40);
        PdfWriter.getInstance(doc, salida);
        doc.addTitle("Reporte Stock Stone");
        doc.open();

        doc.add(new Paragraph("STOCK STONE - Reporte del negocio", TITULO));
        doc.add(new Paragraph("Periodo: " + periodo(dias) + "    Generado: "
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                + "    Por: " + usuario, GRIS));
        doc.add(Chunk.NEWLINE);

        // Resumen del periodo
        Object[] ventas = almacen.listarVentas();
        LocalDateTime desde = LocalDateTime.now().minusDays(dias);
        double ingresos = 0;
        int numeroVentas = 0;
        int piezas = 0;
        int i = 0;
        while (i < ventas.length) {
            Venta v = (Venta) ventas[i];
            if (dias <= 0 || v.getFecha().isAfter(desde)) {
                ingresos = ingresos + v.getTotal();
                numeroVentas++;
                piezas = piezas + v.getCantidadTotal();
            }
            i++;
        }
        PdfPTable resumen = tabla(new String[]{"Ventas", "Piezas vendidas", "Ingresos", "Ticket promedio", "Valor del inventario"},
                new float[]{1, 1.2f, 1.4f, 1.4f, 1.6f});
        celda(resumen, String.valueOf(numeroVentas));
        celda(resumen, String.valueOf(piezas));
        celda(resumen, moneda.format(ingresos));
        celda(resumen, moneda.format(numeroVentas == 0 ? 0 : ingresos / numeroVentas));
        celda(resumen, moneda.format(almacen.valorInventario()));
        seccion(doc, "Resumen del periodo", resumen);

        // Top pulseras
        FilaReporte[] top = almacen.topPulseras(dias, 5);
        PdfPTable tTop = tabla(new String[]{"#", "Pulsera", "Código", "Unidades", "Ingresos"}, new float[]{0.4f, 3, 1, 1, 1.4f});
        i = 0;
        while (i < top.length) {
            celda(tTop, String.valueOf(i + 1));
            celda(tTop, top[i].getEtiqueta());
            celda(tTop, top[i].getExtra());
            celda(tTop, String.valueOf(top[i].getUnidades()));
            celda(tTop, moneda.format(top[i].getMonto()));
            i++;
        }
        vacia(tTop, top.length, 5, "Sin ventas en el periodo");
        seccion(doc, "Top pulseras más vendidas", tTop);

        // Ventas por piedra
        FilaReporte[] piedras = almacen.ventasPorPiedra(dias);
        PdfPTable tPiedra = tabla(new String[]{"Piedra", "Unidades", "Ingresos", "Participación"}, new float[]{2.5f, 1, 1.4f, 1.2f});
        i = 0;
        while (i < piedras.length) {
            celda(tPiedra, piedras[i].getEtiqueta());
            celda(tPiedra, String.valueOf(piedras[i].getUnidades()));
            celda(tPiedra, moneda.format(piedras[i].getMonto()));
            celda(tPiedra, numero.format(piedras[i].getPorcentaje()) + " %");
            i++;
        }
        vacia(tPiedra, piedras.length, 4, "Sin ventas en el periodo");
        seccion(doc, "Ventas por tipo de piedra natural", tPiedra);

        // Valuación
        FilaReporte[] valuacion = almacen.valuacionInventario();
        PdfPTable tVal = tabla(new String[]{"Piedra", "Talla", "Piezas", "Valor"}, new float[]{2.5f, 1.2f, 1, 1.4f});
        i = 0;
        while (i < valuacion.length) {
            celda(tVal, valuacion[i].getEtiqueta());
            celda(tVal, valuacion[i].getExtra());
            celda(tVal, String.valueOf(valuacion[i].getUnidades()));
            celda(tVal, moneda.format(valuacion[i].getMonto()));
            i++;
        }
        vacia(tVal, valuacion.length, 4, "Sin existencias");
        seccion(doc, "Valuación del inventario actual (total " + moneda.format(almacen.valorInventario()) + ")", tVal);

        // Lista crítica (orden de la cola)
        Object[] alertas = almacen.listarAlertas();
        PdfPTable tAlertas = tabla(new String[]{"Orden", "Tipo", "Elemento", "Actual", "Mínimo"}, new float[]{0.7f, 1.3f, 3, 1, 1});
        i = 0;
        while (i < alertas.length) {
            Alerta a = (Alerta) alertas[i];
            celda(tAlertas, String.valueOf(i + 1));
            celda(tAlertas, a.getTipo());
            celda(tAlertas, a.getId() + " - " + a.getNombre());
            celda(tAlertas, numero.format(a.getActual()));
            celda(tAlertas, numero.format(a.getMinimo()));
            i++;
        }
        vacia(tAlertas, alertas.length, 5, "No hay elementos con stock bajo");
        seccion(doc, "Lista crítica de reabastecimiento (cola de alertas)", tAlertas);

        // Ventas del periodo
        PdfPTable tVentas = tabla(new String[]{"ID", "Fecha", "Productos", "Pago", "Total"}, new float[]{0.8f, 1.3f, 3.6f, 1.1f, 1.1f});
        int mostradas = 0;
        i = 0;
        while (i < ventas.length) {
            Venta v = (Venta) ventas[i];
            if (dias <= 0 || v.getFecha().isAfter(desde)) {
                celda(tVentas, v.getId());
                celda(tVentas, v.getFechaTexto());
                celda(tVentas, v.getResumen());
                celda(tVentas, v.getMetodoPago());
                celda(tVentas, moneda.format(v.getTotal()));
                mostradas++;
            }
            i++;
        }
        vacia(tVentas, mostradas, 5, "Sin ventas en el periodo");
        seccion(doc, "Ventas del periodo (" + mostradas + ")", tVentas);

        // Bitácora
        Object[] movimientos = almacen.ultimosMovimientos(30);
        PdfPTable tMov = tabla(new String[]{"Fecha", "Movimiento", "Categoría", "Ref.", "Cantidad", "Detalle", "Usuario"},
                new float[]{1.3f, 1, 1.2f, 0.7f, 0.9f, 2.6f, 1.2f});
        i = 0;
        while (i < movimientos.length) {
            Movimiento m = (Movimiento) movimientos[i];
            celda(tMov, m.getFechaTexto());
            celda(tMov, m.getTipo());
            celda(tMov, m.getCategoria());
            celda(tMov, m.getReferencia());
            celda(tMov, numero.format(m.getCantidad()));
            celda(tMov, m.getDetalle());
            celda(tMov, m.getUsuario());
            i++;
        }
        vacia(tMov, movimientos.length, 7, "Sin movimientos registrados");
        seccion(doc, "Bitácora: últimos " + movimientos.length + " movimientos de inventario", tMov);

        doc.close();
    }

    private String periodo(int dias) {
        if (dias <= 0) {
            return "todo el historial";
        }
        return "últimos " + dias + " días";
    }

    private PdfPTable tabla(String[] columnas, float[] anchos) {
        PdfPTable t = new PdfPTable(anchos);
        t.setWidthPercentage(100);
        t.setHeaderRows(1);
        int i = 0;
        while (i < columnas.length) {
            PdfPCell c = new PdfPCell(new Phrase(columnas[i], ENCABEZADO));
            c.setBackgroundColor(CAFE);
            c.setPadding(4);
            t.addCell(c);
            i++;
        }
        return t;
    }

    private void celda(PdfPTable t, String texto) {
        PdfPCell c = new PdfPCell(new Phrase(texto == null ? "" : texto, NORMAL));
        c.setPadding(4);
        c.setBorderColor(FONDO);
        t.addCell(c);
    }

    private void vacia(PdfPTable t, int filas, int columnas, String mensaje) {
        if (filas == 0) {
            PdfPCell c = new PdfPCell(new Phrase(mensaje, GRIS));
            c.setColspan(columnas);
            c.setHorizontalAlignment(Element.ALIGN_CENTER);
            c.setPadding(6);
            t.addCell(c);
        }
    }

    private void seccion(Document doc, String titulo, PdfPTable contenido) throws DocumentException {
        Paragraph p = new Paragraph(titulo, SUBTITULO);
        p.setSpacingBefore(10);
        p.setSpacingAfter(6);
        doc.add(p);
        doc.add(contenido);
    }
}
