package com.blockmobileads.col.adapter.ui;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.blockmobileads.col.R;

/** Borde a borde en todas las pantallas: el contenido se dibuja bajo las barras y se separa con insets. */
public abstract class BaseActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Iconos claros siempre: el tema es oscuro fijo aunque el sistema esté en modo claro.
        EdgeToEdge.enable(this, SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT));
        super.onCreate(savedInstanceState);
    }

    @Override
    public void setContentView(int layoutResID) {
        super.setContentView(layoutResID);
        applySystemBarInsets(((ViewGroup) findViewById(android.R.id.content)).getChildAt(0));
    }

    /** Separa la vista raíz de las barras del sistema y del teclado conservando su padding de diseño. */
    protected static void applySystemBarInsets(View root) {
        if (root == null) return;
        final int left = root.getPaddingLeft();
        final int top = root.getPaddingTop();
        final int right = root.getPaddingRight();
        final int bottom = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(left + bars.left, top + bars.top, right + bars.right, bottom + bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    /** Barra de pantalla secundaria: título, atrás y, si hay, menú de tres puntos. */
    protected View setupHeader(int titleRes, View.OnClickListener onMenu) {
        ((TextView) findViewById(R.id.header_title)).setText(titleRes);
        findViewById(R.id.header_back).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        View menu = findViewById(R.id.header_menu);
        if (onMenu == null) {
            menu.setVisibility(View.GONE);
        } else {
            menu.setOnClickListener(onMenu);
        }
        return menu;
    }
}
