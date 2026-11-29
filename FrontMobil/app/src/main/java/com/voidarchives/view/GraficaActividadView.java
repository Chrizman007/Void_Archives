package com.voidarchives.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import com.voidarchives.model.ArticuloDTO;

import java.util.List;

/**
 * Vista personalizada (Canvas) para CU09 - Consultar Actividad de Artículos.
 * Renderiza gráficas de barras horizontales en tiempo real con la distribución
 * de crónicas y ecos (vistas) por categoría oficial del Reino.
 */
public class GraficaActividadView extends View {

    private static final String[] CATEGORIAS = {"Lore", "Items", "Enemigos", "Ubicaciones", "Personajes"};
    private static final int[] COLORES_BARRAS = {
            Color.parseColor("#8AB4F8"), // Azul Alma
            Color.parseColor("#E0C068"), // Oro de Hallownest
            Color.parseColor("#FF9E40"), // Naranja Infección
            Color.parseColor("#6EEBC8"), // Turquesa Vacío
            Color.parseColor("#B39DDB")  // Violeta Amatista
    };

    private final int[] conteoPorCategoria = new int[CATEGORIAS.length];
    private final int[] vistasPorCategoria = new int[CATEGORIAS.length];
    private int totalArticulos = 0;
    private int totalVistasGlobal = 0;
    private boolean estadoError = false;

    private final Paint paintTextoLabel = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintTextoValor = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintTextoSub = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintFondoBarra = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintBarra = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintBorde = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rectFondo = new RectF();
    private final RectF rectProgreso = new RectF();

    public GraficaActividadView(Context context) {
        super(context);
        init();
    }

    public GraficaActividadView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public GraficaActividadView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        float density = getResources().getDisplayMetrics().density;

        paintTextoLabel.setColor(Color.parseColor("#E6E8EE"));
        paintTextoLabel.setTextSize(11.5f * density);
        paintTextoLabel.setFakeBoldText(true);

        paintTextoValor.setColor(Color.parseColor("#8AB4F8"));
        paintTextoValor.setTextSize(10.5f * density);
        paintTextoValor.setFakeBoldText(true);

        paintTextoSub.setColor(Color.parseColor("#8C93A8"));
        paintTextoSub.setTextSize(10.5f * density);

        paintFondoBarra.setColor(Color.parseColor("#0B0D13"));
        paintFondoBarra.setStyle(Paint.Style.FILL);

        paintBarra.setStyle(Paint.Style.FILL);

        paintBorde.setColor(Color.parseColor("#2D3548"));
        paintBorde.setStyle(Paint.Style.STROKE);
        paintBorde.setStrokeWidth(1f * density);
    }

    public void actualizarDatos(List<ArticuloDTO> articulos) {
        this.estadoError = false;
        this.totalArticulos = 0;
        this.totalVistasGlobal = 0;

        for (int i = 0; i < CATEGORIAS.length; i++) {
            conteoPorCategoria[i] = 0;
            vistasPorCategoria[i] = 0;
        }

        if (articulos != null) {
            this.totalArticulos = articulos.size();
            for (ArticuloDTO art : articulos) {
                int vistas = Math.max(0, art.getVistas());
                totalVistasGlobal += vistas;
                String cat = art.getCategoria() != null ? art.getCategoria().trim() : "";
                for (int i = 0; i < CATEGORIAS.length; i++) {
                    if (CATEGORIAS[i].equalsIgnoreCase(cat)) {
                        conteoPorCategoria[i]++;
                        vistasPorCategoria[i] += vistas;
                        break;
                    }
                }
            }
        }
        invalidate();
    }

    public void mostrarErrorAnalitico() {
        this.estadoError = true;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float density = getResources().getDisplayMetrics().density;
        int width = getWidth();
        int height = getHeight();

        if (estadoError) {
            // CU09 - EX01: Error al obtener datos analíticos
            paintTextoLabel.setColor(Color.parseColor("#E65F5F"));
            String msgError = "⚠ Error al obtener datos analíticos del servidor (EX01)";
            float tw = paintTextoLabel.measureText(msgError);
            canvas.drawText(msgError, Math.max(12 * density, (width - tw) / 2f), height / 2f, paintTextoLabel);
            paintTextoLabel.setColor(Color.parseColor("#E6E8EE"));
            return;
        }

        int maxConteo = 1;
        for (int c : conteoPorCategoria) {
            if (c > maxConteo) maxConteo = c;
        }

        float padH = 10f * density;
        float topOffset = 18f * density;

        // Subtítulo resumen o mensaje FA01 si está vacío
        if (totalArticulos == 0) {
            // CU09 - FA01: Base de datos vacía o sistema nuevo
            paintTextoSub.setColor(Color.parseColor("#E0C068"));
            canvas.drawText("Esperando datos — Base de datos sin actividad registrada (0 crónicas)", padH, topOffset, paintTextoSub);
            paintTextoSub.setColor(Color.parseColor("#8C93A8"));
        } else {
            String resumen = "Total: " + totalArticulos + " crónicas  |  Acumulado: " + totalVistasGlobal + " Ecos (vistas)";
            canvas.drawText(resumen, padH, topOffset, paintTextoSub);
        }

        float startY = topOffset + 12f * density;
        float rowHeight = (height - startY - 6f * density) / CATEGORIAS.length;
        float labelWidth = 82f * density;
        float rightValueWidth = 92f * density;
        float barStartX = padH + labelWidth;
        float barEndX = Math.max(barStartX + 40f * density, width - padH - rightValueWidth);
        float maxBarWidth = barEndX - barStartX;
        float barHeight = Math.min(12f * density, rowHeight * 0.48f);
        float cornerRadius = 4f * density;

        for (int i = 0; i < CATEGORIAS.length; i++) {
            float centerY = startY + i * rowHeight + rowHeight / 2f;

            // Etiqueta de Categoría
            canvas.drawText(CATEGORIAS[i], padH, centerY + 4f * density, paintTextoLabel);

            // Barra de fondo
            float barTop = centerY - barHeight / 2f;
            float barBottom = centerY + barHeight / 2f;
            rectFondo.set(barStartX, barTop, barEndX, barBottom);
            canvas.drawRoundRect(rectFondo, cornerRadius, cornerRadius, paintFondoBarra);
            canvas.drawRoundRect(rectFondo, cornerRadius, cornerRadius, paintBorde);

            // Barra de progreso proporcional
            int count = conteoPorCategoria[i];
            if (count > 0) {
                float fillRatio = (float) count / (float) maxConteo;
                float fillWidth = Math.max(8f * density, maxBarWidth * fillRatio);
                rectProgreso.set(barStartX, barTop, barStartX + fillWidth, barBottom);
                paintBarra.setColor(COLORES_BARRAS[i % COLORES_BARRAS.length]);
                canvas.drawRoundRect(rectProgreso, cornerRadius, cornerRadius, paintBarra);
            }

            // Valor numérico y ecos a la derecha
            String textoDerecha = count + " (" + vistasPorCategoria[i] + " Ecos)";
            paintTextoValor.setColor(COLORES_BARRAS[i % COLORES_BARRAS.length]);
            canvas.drawText(textoDerecha, barEndX + 8f * density, centerY + 4f * density, paintTextoValor);
        }
    }
}
