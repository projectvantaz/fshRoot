package lol.stripes.groot;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/* JADX INFO: loaded from: classes.dex */
final class Ui {
    static final int CLEAR = 0;
    static final int BG = Color.parseColor("#000000");
    static final int APP = Color.parseColor("#0a0a0a");
    static final int SIDE = Color.parseColor("#070707");
    static final int SURFACE = Color.parseColor("#161616");
    static final int LINE = Color.parseColor("#2c2c2c");
    static final int LINE2 = Color.parseColor("#4a4a4a");
    static final int TEXT = Color.parseColor("#f5f5f5");
    static final int MUTED = Color.parseColor("#a8a8a8");
    static final int FAINT = Color.parseColor("#7c7c7c");
    static final int LEAF = Color.parseColor("#ffffff");
    static final int LEAF_DARK = Color.parseColor("#d8d8d8");
    static final int LEAF_SOFT = Color.parseColor("#242424");
    static final int INK = Color.parseColor("#050505");
    static final int LOGO_BG = Color.parseColor("#111111");
    static final int CODE_BG = Color.parseColor("#050505");
    static final int CODE_TEXT = Color.parseColor("#d0d0d0");
    static final int PRESS = Color.parseColor("#2c2c2c");
    private static final int TRACK_OFF = Color.parseColor("#363636");
    private static final int KNOB = Color.parseColor("#bdbdbd");

    /** Classic capsule switch: rounded track, circular sliding knob, monochrome. */
    static final class Switch extends View {
        private boolean on;
        private final Paint paint;
        private float knobPos = -1.0f;
        private ValueAnimator anim;

        Switch(Context context, boolean z) {
            super(context);
            this.paint = new Paint(1);
            this.on = z;
            setClickable(true);
            setFocusable(true);
        }

        boolean isOn() {
            return this.on;
        }

        @Override // android.view.View
        protected void onDraw(Canvas canvas) {
            float height = getHeight();
            float width = getWidth();
            float r = height / 2.0f;
            this.paint.setColor(this.on ? Ui.LEAF : Ui.TRACK_OFF);
            canvas.drawRoundRect(0.0f, 0.0f, width, height, r, r, this.paint);
            this.paint.setColor(this.on ? Ui.INK : Ui.KNOB);
            float center = knobPos >= 0.0f ? knobPos : (this.on ? width - r : r);
            canvas.drawCircle(center, r, r - Ui.dp(getContext(), 3.0f), this.paint);
        }

        @Override // android.view.View
        protected void onMeasure(int i, int i2) {
            setMeasuredDimension(Ui.dp(getContext(), 46.0f), Ui.dp(getContext(), 26.0f));
        }

        void setOn(boolean z) {
            if (this.on == z) {
                return;
            }
            this.on = z;
            float r = getHeight() / 2.0f;
            if (r <= 0.0f) {
                invalidate();
                return;
            }
            if (anim != null) {
                anim.cancel();
            }
            float from = knobPos >= 0.0f ? knobPos : (z ? r : getWidth() - r);
            float to = z ? getWidth() - r : r;
            anim = ValueAnimator.ofFloat(from, to);
            anim.setDuration(140L);
            anim.setInterpolator(new DecelerateInterpolator());
            anim.addUpdateListener(a -> {
                knobPos = (Float) a.getAnimatedValue();
                invalidate();
            });
            anim.start();
        }

        void toggle() {
            setOn(!this.on);
        }
    }

    private Ui() {
    }

    static TextView badge(Context context, CharSequence charSequence, int i, int i2) {
        TextView textViewText = text(context, charSequence, 12, i);
        textViewText.setTypeface(Typeface.DEFAULT_BOLD);
        textViewText.setBackground(box(i2, 0, dp(context, 99.0f)));
        textViewText.setPadding(dp(context, 10.0f), dp(context, 4.0f), dp(context, 10.0f), dp(context, 4.0f));
        return textViewText;
    }

    static GradientDrawable box(int i, int i2, int i3) {
        return box(i, i2, i3, 0);
    }

    static GradientDrawable box(int i, int i2, int i3, int i4) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(i);
        gradientDrawable.setCornerRadius(i3);
        if (i2 != 0) {
            if (i4 <= 0) {
                i4 = Math.max(1, i3 / 10);
            }
            gradientDrawable.setStroke(i4, i2);
        }
        return gradientDrawable;
    }

    static Button button(Context context, CharSequence charSequence) {
        Button button = new Button(context);
        button.setAllCaps(false);
        button.setText(charSequence);
        button.setTextSize(2, 14.0f);
        button.setTextColor(TEXT);
        button.setGravity(17);
        button.setBackground(press(box(SURFACE, LINE2, dp(context, 9.0f)), box(PRESS, LEAF, dp(context, 9.0f))));
        button.setPadding(dp(context, 16.0f), dp(context, 9.0f), dp(context, 16.0f), dp(context, 9.0f));
        button.setMinHeight(dp(context, 42.0f));
        button.setMinimumHeight(dp(context, 42.0f));
        button.setStateListAnimator(null);
        return button;
    }

    static LinearLayout card(Context context) {
        LinearLayout linearLayoutColumn = column(context);
        linearLayoutColumn.setBackground(box(SURFACE, LINE, dp(context, 12.0f)));
        linearLayoutColumn.setPadding(dp(context, 4.0f), dp(context, 4.0f), dp(context, 4.0f), dp(context, 4.0f));
        return linearLayoutColumn;
    }

    static LinearLayout codePanel(Context context) {
        LinearLayout linearLayoutColumn = column(context);
        linearLayoutColumn.setBackground(box(CODE_BG, LINE, dp(context, 12.0f)));
        linearLayoutColumn.setPadding(dp(context, 16.0f), dp(context, 14.0f), dp(context, 16.0f), dp(context, 14.0f));
        return linearLayoutColumn;
    }

    static LinearLayout column(Context context) {
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(1);
        return linearLayout;
    }

    static int dp(Context context, float f) {
        return Math.round(TypedValue.applyDimension(1, f, context.getResources().getDisplayMetrics()));
    }

    static EditText field(Context context, String str) {
        EditText editText = new EditText(context);
        editText.setHint(str);
        editText.setSingleLine(true);
        editText.setImeOptions(268435456);
        editText.setTextSize(2, 15.0f);
        editText.setTextColor(TEXT);
        editText.setHintTextColor(FAINT);
        StateListDrawable stateListDrawable = new StateListDrawable();
        stateListDrawable.addState(new int[]{android.R.attr.state_focused}, box(SURFACE, LEAF, dp(context, 9.0f), dp(context, 2.0f)));
        stateListDrawable.addState(new int[0], box(SURFACE, LINE2, dp(context, 9.0f), Math.max(1, dp(context, 1.0f))));
        editText.setBackground(stateListDrawable);
        editText.setPadding(dp(context, 13.0f), dp(context, 11.0f), dp(context, 13.0f), dp(context, 11.0f));
        return editText;
    }

    static ImageView icon(Context context, int i, int i2, int i3) {
        ImageView imageView = new ImageView(context);
        imageView.setImageResource(i);
        imageView.setColorFilter(i3, PorterDuff.Mode.SRC_IN);
        float f = i2;
        imageView.setLayoutParams(new LinearLayout.LayoutParams(dp(context, f), dp(context, f)));
        return imageView;
    }

    static LinearLayout iconRow(Context context, int i, CharSequence charSequence, CharSequence charSequence2, View view) {
        LinearLayout linearLayoutListRow = listRow(context, null, charSequence, charSequence2, view);
        FrameLayout frameLayout = new FrameLayout(context);
        frameLayout.setBackground(box(LEAF_SOFT, LINE2, dp(context, 9.0f), dp(context, 1.0f)));
        frameLayout.addView(icon(context, i, 20, LEAF), new FrameLayout.LayoutParams(dp(context, 20.0f), dp(context, 20.0f), 17));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(dp(context, 38.0f), dp(context, 38.0f));
        layoutParams.rightMargin = dp(context, 12.0f);
        linearLayoutListRow.addView(frameLayout, 0, layoutParams);
        return linearLayoutListRow;
    }

    static LinearLayout listRow(Context context, Drawable drawable, CharSequence charSequence, CharSequence charSequence2, View view) {
        LinearLayout linearLayoutRowBox = rowBox(context);
        linearLayoutRowBox.setMinimumHeight(dp(context, 56.0f));
        linearLayoutRowBox.setPadding(dp(context, 10.0f), dp(context, 13.0f), dp(context, 10.0f), dp(context, 13.0f));
        if (drawable != null) {
            ImageView imageView = new ImageView(context);
            imageView.setImageDrawable(drawable);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(dp(context, 36.0f), dp(context, 36.0f));
            layoutParams.rightMargin = dp(context, 13.0f);
            linearLayoutRowBox.addView(imageView, layoutParams);
        }
        LinearLayout linearLayoutColumn = column(context);
        TextView textViewText = text(context, charSequence, 15, TEXT);
        textViewText.setTypeface(Typeface.DEFAULT_BOLD);
        textViewText.setMaxLines(1);
        textViewText.setEllipsize(TextUtils.TruncateAt.END);
        linearLayoutColumn.addView(textViewText);
        if (charSequence2 != null) {
            TextView textViewMono = mono(context, charSequence2, 12, MUTED);
            textViewMono.setMaxLines(1);
            textViewMono.setEllipsize(TextUtils.TruncateAt.END);
            linearLayoutColumn.addView(textViewMono);
        }
        linearLayoutRowBox.addView(linearLayoutColumn, new LinearLayout.LayoutParams(0, -2, 1.0f));
        if (view != null) {
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-2, -2);
            layoutParams2.leftMargin = dp(context, 10.0f);
            linearLayoutRowBox.addView(view, layoutParams2);
        }
        return linearLayoutRowBox;
    }

    static TextView mono(Context context, CharSequence charSequence, int i, int i2) {
        TextView textViewText = text(context, charSequence, i, i2);
        textViewText.setTypeface(Typeface.MONOSPACE);
        return textViewText;
    }

    static LinearLayout panel(Context context) {
        LinearLayout linearLayoutColumn = column(context);
        linearLayoutColumn.setBackground(box(SURFACE, LINE2, dp(context, 12.0f)));
        linearLayoutColumn.setPadding(dp(context, 18.0f), dp(context, 16.0f), dp(context, 18.0f), dp(context, 16.0f));
        return linearLayoutColumn;
    }

    static void pill(Context context, Button button, boolean z) {
        button.setTextColor(z ? INK : TEXT);
        button.setTypeface(Typeface.DEFAULT, z ? 1 : 0);
        button.setBackground(z ? press(box(LEAF, 0, dp(context, 9.0f)), box(LEAF_DARK, 0, dp(context, 9.0f))) : press(box(SURFACE, LINE2, dp(context, 9.0f)), box(PRESS, LINE2, dp(context, 9.0f))));
    }

    static StateListDrawable press(Drawable drawable, Drawable drawable2) {
        StateListDrawable stateListDrawable = new StateListDrawable();
        stateListDrawable.addState(new int[]{android.R.attr.state_pressed}, drawable2);
        stateListDrawable.addState(new int[]{android.R.attr.state_focused}, drawable2);
        stateListDrawable.addState(new int[0], drawable);
        return stateListDrawable;
    }

    static Button primary(Context context, CharSequence charSequence) {
        Button button = button(context, charSequence);
        button.setTextColor(INK);
        button.setTextSize(2, 16.0f);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setBackground(press(box(LEAF, 0, dp(context, 10.0f)), box(LEAF_DARK, 0, dp(context, 10.0f))));
        button.setPadding(dp(context, 26.0f), dp(context, 13.0f), dp(context, 26.0f), dp(context, 13.0f));
        button.setMinHeight(dp(context, 48.0f));
        button.setMinimumHeight(dp(context, 48.0f));
        return button;
    }

    static void ripple(View view) {
        view.setBackgroundResource(R.drawable.row_ripple);
        view.setClickable(true);
    }

    static LinearLayout rowBox(Context context) {
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        return linearLayout;
    }

    static View rule(Context context) {
        View view = new View(context);
        view.setBackgroundColor(LINE);
        view.setLayoutParams(new LinearLayout.LayoutParams(-1, Math.max(1, dp(context, 1.0f))));
        return view;
    }

    static TextView subtitle(Context context, CharSequence charSequence) {
        return text(context, charSequence, 13, MUTED);
    }

    static Drawable tabBg(Context context, boolean z) {
        if (!z) {
            return context.getDrawable(R.drawable.row_ripple);
        }
        StateListDrawable stateListDrawable = new StateListDrawable();
        stateListDrawable.addState(new int[]{android.R.attr.state_pressed}, box(PRESS, 0, dp(context, 9.0f)));
        stateListDrawable.addState(new int[0], box(SURFACE, 0, dp(context, 9.0f)));
        return stateListDrawable;
    }

    static TextView text(Context context, CharSequence charSequence, int i, int i2) {
        TextView textView = new TextView(context);
        textView.setText(charSequence);
        textView.setTextSize(2, i);
        textView.setTextColor(i2);
        return textView;
    }

    static TextView title(Context context, CharSequence charSequence) {
        TextView textViewText = text(context, charSequence, 24, TEXT);
        textViewText.setTypeface(Typeface.DEFAULT_BOLD);
        return textViewText;
    }

    /** Small uppercase section label. */
    static TextView section(Context context, CharSequence charSequence) {
        TextView textViewText = text(context, charSequence, 11, MUTED);
        textViewText.setTypeface(Typeface.DEFAULT_BOLD);
        textViewText.setAllCaps(true);
        textViewText.setLetterSpacing(0.12f);
        return textViewText;
    }
}
