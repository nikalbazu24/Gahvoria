package com.hatkid.mkxpz;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * In-game quick menu overlay (controller- and touch-friendly) for Gahvoria:
 * Turbo speed (1x-4x), Auto Fire, touch controls toggle, virtual keyboard, screenshot and exit.
 */
final class QuickMenuDialog extends Dialog
{
    interface Host
    {
        int speed();
        boolean autoFire();
        boolean touchEnabled();
        boolean touchVisible();
        void cycleSpeed();
        void toggleAutoFire();
        void toggleTouchVisibility();
        void openKeyboard();
        void screenshot();
        void exitGame();
    }

    private final Look look;

    QuickMenuDialog(Context c, Look look, String title, Host host)
    {
        super(c);
        this.look = look;
        requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(look.dp(20), look.dp(20), look.dp(20), look.dp(20));
        box.setBackground(look.box(Look.withAlpha(look.bg2, 0xF4), 24, look.line));

        TextView cap = new TextView(c);
        cap.setText("MENÚ RÁPIDO");
        cap.setTextColor(look.accent);
        cap.setTextSize(11);
        cap.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        box.addView(cap);

        TextView head = new TextView(c);
        head.setText(title == null || title.isEmpty() ? "Gahvoria" : title);
        head.setTextColor(look.ink);
        head.setTextSize(17);
        head.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        head.setPadding(0, look.dp(2), 0, look.dp(14));
        box.addView(head);

        TextView resumeBtn = addRow(box, c, "Seguir jugando", true, this::dismiss);

        addRow(box, c, "Velocidad Turbo: " + host.speed() + "x (toca para cambiar)", false, () -> {
            host.cycleSpeed();
            dismiss();
        });

        addRow(box, c, "Auto Fire: " + (host.autoFire() ? "Activado" : "Apagado"), false, () -> {
            host.toggleAutoFire();
            dismiss();
        });

        if (host.touchEnabled()) {
            addRow(box, c, host.touchVisible() ? "Ocultar controles táctiles" : "Mostrar controles táctiles", false, () -> {
                host.toggleTouchVisibility();
                dismiss();
            });
        }

        addRow(box, c, "Abrir teclado virtual", false, () -> {
            dismiss();
            host.openKeyboard();
        });

        addRow(box, c, "Tomar captura de pantalla", false, () -> {
            dismiss();
            host.screenshot();
        });

        addRow(box, c, "Salir del juego", false, () -> {
            dismiss();
            host.exitGame();
        });

        setContentView(box);
        setOnShowListener(d -> resumeBtn.requestFocus());
    }

    private TextView addRow(LinearLayout box, Context c, String text, boolean primary, Runnable onClick)
    {
        TextView v = new TextView(c);
        v.setText(text);
        v.setGravity(Gravity.CENTER);
        v.setTextSize(13);
        v.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        v.setTextColor(primary ? look.onAccent : look.ink);
        v.setPadding(look.dp(12), look.dp(12), look.dp(12), look.dp(12));
        v.setFocusable(true);
        v.setClickable(true);
        StateListDrawable bg = new StateListDrawable();
        bg.addState(new int[]{android.R.attr.state_focused},
            look.box(primary ? look.accent : Look.withAlpha(look.ink, 0x26), 14, look.accent3));
        bg.addState(new int[]{},
            primary ? look.gradient(14) : look.box(Look.withAlpha(look.ink, 0x14), 14, look.line));
        v.setBackground(bg);
        v.setOnClickListener(view -> onClick.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = look.dp(8);
        box.addView(v, lp);
        return v;
    }

    @Override
    protected void onStart()
    {
        super.onStart();
        Window w = getWindow();
        if (w == null) return;
        w.setBackgroundDrawable(new ColorDrawable(0));
        w.setDimAmount(0.6f);
        w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        DisplayMetrics dm = getContext().getResources().getDisplayMetrics();
        w.setLayout(Math.min(look.dp(400), (int) (dm.widthPixels * 0.9f)), WindowManager.LayoutParams.WRAP_CONTENT);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e)
    {
        if (e.getKeyCode() == KeyEvent.KEYCODE_BUTTON_B) {
            if (e.getAction() == KeyEvent.ACTION_UP) dismiss();
            return true;
        }
        if (e.getKeyCode() == KeyEvent.KEYCODE_BUTTON_A) {
            return super.dispatchKeyEvent(new KeyEvent(e.getAction(), KeyEvent.KEYCODE_DPAD_CENTER));
        }
        return super.dispatchKeyEvent(e);
    }
}
