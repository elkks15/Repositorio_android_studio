package com.example.fakewhatsapp.util;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;

import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

public final class Barras {
    private Barras() {
    }

    public static void iconosClaros(Activity activity) {
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(
                activity.getWindow(),
                activity.getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(false);
        controller.setAppearanceLightNavigationBars(true);
    }

    public static void altoStatus(View spacer) {
        ViewCompat.setOnApplyWindowInsetsListener(spacer, (view, insets) -> {
            int top = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
            ViewGroup.LayoutParams params = view.getLayoutParams();
            if (params.height != top) {
                params.height = top;
                view.setLayoutParams(params);
            }
            return insets;
        });
    }

    public static void inferior(View view) {
        int left = view.getPaddingLeft();
        int top = view.getPaddingTop();
        int right = view.getPaddingRight();
        int bottom = view.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(view, (target, insets) -> {
            int system = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
            int ime = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
            target.setPadding(left, top, right, Math.max(system, ime) + bottom);
            return insets;
        });
    }
}
