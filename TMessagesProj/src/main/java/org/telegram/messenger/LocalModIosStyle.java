package org.telegram.messenger;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;

public class LocalModIosStyle {

    public static int dp(Context context, float value) {
        float density = context.getResources().getDisplayMetrics().density;
        return Math.round(value * density);
    }

    public static GradientDrawable cardDrawable(Context context, int bgColor, int strokeColor, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(bgColor);
        d.setCornerRadius(dp(context, LocalModConfig.isIosUiEnabled() ? radiusDp : 6f));
        if (strokeColor != Color.TRANSPARENT) {
            d.setStroke(dp(context, 1f), strokeColor);
        }
        return d;
    }

    public static GradientDrawable buttonDrawable(Context context, int fillColor, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fillColor);
        d.setCornerRadius(dp(context, LocalModConfig.isIosUiEnabled() ? radiusDp : 8f));
        return d;
    }

    public static void applyCard(View view, int bgColor, int strokeColor, float radiusDp) {
        if (view == null) return;
        view.setBackground(cardDrawable(view.getContext(), bgColor, strokeColor, radiusDp));
        int pad = dp(view.getContext(), LocalModConfig.isIosUiEnabled() ? 14f : 10f);
        view.setPadding(pad, pad, pad, pad);
    }
}
