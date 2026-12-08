
package com.xper.glasscalc;

import android.animation.ObjectAnimator;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Vibrator;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.math.BigDecimal;
import java.math.MathContext;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Native Android 4.x (API 14 - 19) iOS-Styled Glassmorphic & Cyberdeck Calculator
 * Preserves exact UI layout, colors, animations, gestures, and 55555 passcode vault.
 */
public class MainActivity extends Activity {

    private static final String PASSCODE = "55555";
    private static final String PREFS_NAME = "ios_glass_calc_prefs_v1";
    private static final String KEY_HISTORY = "history_json";
    private static final int MAX_HISTORY = 30;
    private static final int MAX_DIGITS = 12;

    // Calculator State Machine
    private boolean isLocked = true;
    private String pinBuffer = "";
    private String currentInput = "0";
    private Double previousValue = null;
    private String pendingOperator = null;
    private String lastOperator = null;
    private Double lastOperand = null;
    private boolean waitingForOperand = false;
    private boolean justEvaluated = false;
    private boolean isError = false;
    private boolean isEasterEgg = false;
    private String expressionText = "";
    private boolean historyOpen = false;
    private boolean hackerMode = false;
    private boolean binaryRadix = false;

    private final List<HistoryItem> historyList = new ArrayList<HistoryItem>();
    private HistoryAdapter historyAdapter;

    // Views
    private FrameLayout rootContainer;
    private View ambientWarmGlow;
    private View headerBar;
    private FrameLayout segModeToggle;
    private View segThumb;
    private TextView segStd;
    private TextView segHex;
    private TextView btnLockVault;
    private TextView btnHistoryToggle;

    private LinearLayout displayCard;
    private TextView tacTelemetry;
    private TextView expressionLine;
    private TextView mainReadout;
    private TextView gestureHintLeft;
    private TextView gestureHintRight;

    private LinearLayout tacStrip;
    private Button btnRadixMode;
    private Button[] tacButtons;

    private LinearLayout keypadWrap;
    private View[] keyRows;
    private Button keyAc;
    private Button[] numButtons;
    private Button[] fnButtons;
    private Button[] opButtons;

    private LinearLayout historyDrawer;
    private TextView historyTitle;
    private TextView btnHistoryClear;
    private ListView historyListView;

    private TextView gestureToast;
    private LinearLayout lockScreen;
    private TextView lockSubtitle;
    private LinearLayout pinDotsRow;
    private View[] pinDots;

    private Vibrator vibrator;
    private final Handler uiHandler = new Handler();
    private Runnable hideToastRunnable;

    private static class HistoryItem {
        final String expr;
        final String resultFormatted;
        final String resultRaw;

        HistoryItem(String expr, String resultFormatted, String resultRaw) {
            this.expr = expr;
            this.resultFormatted = resultFormatted;
            this.resultRaw = resultRaw;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        try {
            vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        } catch (Exception ignored) {
            vibrator = null;
        }

        bindViews();
        setupThemeDrawables();
        setupListeners();
        setupGestures();
        loadHistory();
        updatePinDots(false);
        updateUI();
        runEntranceAnimations();
    }

    private void bindViews() {
        rootContainer = (FrameLayout) findViewById(R.id.root_container);
        ambientWarmGlow = findViewById(R.id.ambient_warm_glow);
        headerBar = findViewById(R.id.header_bar);
        segModeToggle = (FrameLayout) findViewById(R.id.seg_mode_toggle);
        segThumb = findViewById(R.id.seg_thumb);
        segStd = (TextView) findViewById(R.id.seg_std);
        segHex = (TextView) findViewById(R.id.seg_hex);
        btnLockVault = (TextView) findViewById(R.id.btn_lock_vault);
        btnHistoryToggle = (TextView) findViewById(R.id.btn_history_toggle);

        displayCard = (LinearLayout) findViewById(R.id.display_card);
        tacTelemetry = (TextView) findViewById(R.id.tac_telemetry);
        expressionLine = (TextView) findViewById(R.id.expression_line);
        mainReadout = (TextView) findViewById(R.id.main_readout);
        gestureHintLeft = (TextView) findViewById(R.id.gesture_hint_left);
        gestureHintRight = (TextView) findViewById(R.id.gesture_hint_right);

        tacStrip = (LinearLayout) findViewById(R.id.tac_strip);
        btnRadixMode = (Button) findViewById(R.id.btn_radix_mode);
        tacButtons = new Button[]{
                btnRadixMode,
                (Button) findViewById(R.id.btn_bit_not),
                (Button) findViewById(R.id.btn_bit_shl),
                (Button) findViewById(R.id.btn_bit_shr),
                (Button) findViewById(R.id.btn_bit_xor),
                (Button) findViewById(R.id.btn_bit_and)
        };

        keypadWrap = (LinearLayout) findViewById(R.id.keypad_wrap);
        keyRows = new View[]{
                findViewById(R.id.key_row_1),
                findViewById(R.id.key_row_2),
                findViewById(R.id.key_row_3),
                findViewById(R.id.key_row_4),
                findViewById(R.id.key_row_5)
        };

        keyAc = (Button) findViewById(R.id.key_ac);

        numButtons = new Button[]{
                (Button) findViewById(R.id.key_0),
                (Button) findViewById(R.id.key_1),
                (Button) findViewById(R.id.key_2),
                (Button) findViewById(R.id.key_3),
                (Button) findViewById(R.id.key_4),
                (Button) findViewById(R.id.key_5),
                (Button) findViewById(R.id.key_6),
                (Button) findViewById(R.id.key_7),
                (Button) findViewById(R.id.key_8),
                (Button) findViewById(R.id.key_9),
                (Button) findViewById(R.id.key_dot),
                (Button) findViewById(R.id.key_del)
        };

        fnButtons = new Button[]{
                keyAc,
                (Button) findViewById(R.id.key_sign),
                (Button) findViewById(R.id.key_percent)
        };

        opButtons = new Button[]{
                (Button) findViewById(R.id.key_div),
                (Button) findViewById(R.id.key_mul),
                (Button) findViewById(R.id.key_sub),
                (Button) findViewById(R.id.key_add),
                (Button) findViewById(R.id.key_eq)
        };

        historyDrawer = (LinearLayout) findViewById(R.id.history_drawer);
        historyTitle = (TextView) findViewById(R.id.history_title);
        btnHistoryClear = (TextView) findViewById(R.id.btn_history_clear);
        historyListView = (ListView) findViewById(R.id.history_list);
        historyAdapter = new HistoryAdapter();
        historyListView.setAdapter(historyAdapter);

        gestureToast = (TextView) findViewById(R.id.gesture_toast);
        lockScreen = (LinearLayout) findViewById(R.id.lock_screen);
        lockSubtitle = (TextView) findViewById(R.id.lock_subtitle);
        pinDotsRow = (LinearLayout) findViewById(R.id.pin_dots_row);
        pinDots = new View[]{
                findViewById(R.id.pin_dot_0),
                findViewById(R.id.pin_dot_1),
                findViewById(R.id.pin_dot_2),
                findViewById(R.id.pin_dot_3),
                findViewById(R.id.pin_dot_4)
        };
    }

    private int dp(float value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()));
    }

    @SuppressWarnings("deprecation")
    private void setViewBackground(View view, GradientDrawable drawable) {
        view.setBackgroundDrawable(drawable);
    }

    private GradientDrawable createGradientPill(int topColor, int bottomColor, int strokeColor, int radiusDp) {
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{topColor, bottomColor});
        gd.setCornerRadius(dp(radiusDp));
        gd.setStroke(dp(1), strokeColor);
        return gd;
    }

    private void setupThemeDrawables() {
        // Ambient radial orange glow in top-right corner (no blue background blur)
        GradientDrawable warmGlow = new GradientDrawable();
        warmGlow.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        warmGlow.setGradientRadius(dp(160));
        warmGlow.setColors(hackerMode
                ? new int[]{Color.parseColor("#2600E676"), Color.parseColor("#0800E676"), Color.TRANSPARENT}
                : new int[]{Color.parseColor("#38FF9F0A"), Color.parseColor("#0DFF9F0A"), Color.TRANSPARENT});
        setViewBackground(ambientWarmGlow, warmGlow);

        if (!hackerMode) {
            rootContainer.setBackgroundColor(Color.parseColor("#09090D"));

            setViewBackground(segModeToggle, createGradientPill(
                    Color.parseColor("#C7202026"), Color.parseColor("#C7202026"),
                    Color.parseColor("#24FFFFFF"), 15));
            setViewBackground(segThumb, createGradientPill(
                    Color.parseColor("#29FFFFFF"), Color.parseColor("#29FFFFFF"),
                    Color.parseColor("#38FFFFFF"), 12));
            segStd.setTextColor(Color.WHITE);
            segHex.setTextColor(Color.parseColor("#7AF5F5F7"));
            segStd.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
            segHex.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);

            GradientDrawable iconBg = createGradientPill(
                    Color.parseColor("#C7202026"), Color.parseColor("#C7202026"),
                    Color.parseColor("#24FFFFFF"), 15);
            setViewBackground(btnLockVault, iconBg);
            setViewBackground(btnHistoryToggle, createGradientPill(
                    Color.parseColor("#C7202026"), Color.parseColor("#C7202026"),
                    historyOpen ? Color.parseColor("#FF9F0A") : Color.parseColor("#24FFFFFF"), 15));

            setViewBackground(displayCard, createGradientPill(
                    Color.parseColor("#D42A2A32"), Color.parseColor("#BF1B1B21"),
                    Color.parseColor("#24FFFFFF"), 26));
            tacTelemetry.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
            tacTelemetry.setTextColor(Color.parseColor("#5CF5F5F7"));
            expressionLine.setTypeface(Typeface.SANS_SERIF, Typeface.NORMAL);
            expressionLine.setTextColor(Color.parseColor("#8AF5F5F7"));
            mainReadout.setTypeface(Typeface.create("sans-serif-thin", Typeface.NORMAL));
            mainReadout.setTextColor(isEasterEgg ? Color.parseColor("#FF9F0A") : Color.WHITE);
            gestureHintLeft.setTextColor(Color.parseColor("#47F5F5F7"));
            gestureHintRight.setTextColor(Color.parseColor("#47F5F5F7"));

            for (Button b : numButtons) {
                setViewBackground(b, createGradientPill(
                        Color.parseColor("#D42C2C34"), Color.parseColor("#BF1D1D23"),
                        Color.parseColor("#24FFFFFF"), 24));
                b.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
                b.setTextColor(Color.parseColor("#F5F5F7"));
            }
            numButtons[11].setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
            numButtons[11].setTextColor(Color.parseColor("#DCF5F5F7"));

            for (Button b : fnButtons) {
                setViewBackground(b, createGradientPill(
                        Color.parseColor("#D852525E"), Color.parseColor("#C73E3E48"),
                        Color.parseColor("#33FFFFFF"), 24));
                b.setTypeface(Typeface.SANS_SERIF, Typeface.NORMAL);
                b.setTextColor(Color.WHITE);
            }

            setViewBackground(historyDrawer, createGradientPill(
                    Color.parseColor("#F51A1A20"), Color.parseColor("#F5141418"),
                    Color.parseColor("#24FFFFFF"), 26));
            btnHistoryClear.setTextColor(Color.parseColor("#FF9F0A"));
            setViewBackground(btnHistoryClear, createGradientPill(
                    Color.parseColor("#1FFF9F0A"), Color.parseColor("#1FFF9F0A"),
                    Color.parseColor("#47FF9F0A"), 13));

            setViewBackground(gestureToast, createGradientPill(
                    Color.parseColor("#F02C2C34"), Color.parseColor("#F0222228"),
                    Color.parseColor("#6BFF9F0A"), 14));
            gestureToast.setTextColor(Color.WHITE);
        } else {
            // Hacker Cyberdeck Mode
            rootContainer.setBackgroundColor(Color.parseColor("#050807"));

            setViewBackground(segModeToggle, createGradientPill(
                    Color.parseColor("#0B110E"), Color.parseColor("#0B110E"),
                    Color.parseColor("#3D00E676"), 8));
            setViewBackground(segThumb, createGradientPill(
                    Color.parseColor("#00C853"), Color.parseColor("#00A844"),
                    Color.parseColor("#8C69F0AE"), 6));
            segStd.setTextColor(Color.parseColor("#7AF5F5F7"));
            segHex.setTextColor(Color.parseColor("#041009"));
            segStd.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            segHex.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);

            setViewBackground(btnLockVault, createGradientPill(
                    Color.parseColor("#0B110E"), Color.parseColor("#0B110E"),
                    Color.parseColor("#3800E676"), 8));
            setViewBackground(btnHistoryToggle, createGradientPill(
                    Color.parseColor("#0B110E"), Color.parseColor("#0B110E"),
                    historyOpen ? Color.parseColor("#00E676") : Color.parseColor("#3800E676"), 8));

            setViewBackground(displayCard, createGradientPill(
                    Color.parseColor("#0D1512"), Color.parseColor("#080D0B"),
                    Color.parseColor("#4200E676"), 12));
            tacTelemetry.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            tacTelemetry.setTextColor(Color.parseColor("#00E676"));
            expressionLine.setTypeface(Typeface.MONOSPACE, Typeface.NORMAL);
            expressionLine.setTextColor(Color.parseColor("#C780DEEA"));
            mainReadout.setTypeface(Typeface.MONOSPACE, Typeface.NORMAL);
            mainReadout.setTextColor(isEasterEgg ? Color.parseColor("#00E676") : Color.parseColor("#E8FFF3"));
            gestureHintLeft.setTextColor(Color.parseColor("#5700E676"));
            gestureHintRight.setTextColor(Color.parseColor("#5700E676"));

            for (Button tb : tacButtons) {
                boolean isRadix = (tb == btnRadixMode);
                setViewBackground(tb, createGradientPill(
                        Color.parseColor("#0E1814"), Color.parseColor("#0A110E"),
                        isRadix ? Color.parseColor("#7300E676") : Color.parseColor("#3800E676"), 8));
                tb.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
                tb.setTextColor(isRadix ? Color.parseColor("#00E676") : Color.parseColor("#A7F3D0"));
            }

            for (Button b : numButtons) {
                setViewBackground(b, createGradientPill(
                        Color.parseColor("#0F1714"), Color.parseColor("#090E0C"),
                        Color.parseColor("#2E00E676"), 10));
                b.setTypeface(Typeface.MONOSPACE, Typeface.NORMAL);
                b.setTextColor(Color.parseColor("#E2F8EC"));
            }
            numButtons[11].setTextColor(Color.parseColor("#00E676"));

            for (Button b : fnButtons) {
                setViewBackground(b, createGradientPill(
                        Color.parseColor("#13221D"), Color.parseColor("#0D1814"),
                        Color.parseColor("#4200E5FF"), 10));
                b.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
                b.setTextColor(Color.parseColor("#80DEEA"));
            }

            setViewBackground(historyDrawer, createGradientPill(
                    Color.parseColor("#F7070C0A"), Color.parseColor("#F7050807"),
                    Color.parseColor("#4200E676"), 12));
            btnHistoryClear.setTextColor(Color.parseColor("#00E676"));
            setViewBackground(btnHistoryClear, createGradientPill(
                    Color.parseColor("#1F00E676"), Color.parseColor("#1F00E676"),
                    Color.parseColor("#5700E676"), 6));

            setViewBackground(gestureToast, createGradientPill(
                    Color.parseColor("#F209100D"), Color.parseColor("#F2060B09"),
                    Color.parseColor("#7A00E676"), 8));
            gestureToast.setTextColor(Color.parseColor("#00E676"));
        }

        // Style Passcode Vault Keys
        int[] pinIds = new int[]{
                R.id.pin_0, R.id.pin_1, R.id.pin_2, R.id.pin_3, R.id.pin_4,
                R.id.pin_5, R.id.pin_6, R.id.pin_7, R.id.pin_8, R.id.pin_9,
                R.id.pin_clr, R.id.pin_del
        };
        for (int id : pinIds) {
            Button pb = (Button) findViewById(id);
            boolean isFn = (id == R.id.pin_clr || id == R.id.pin_del);
            setViewBackground(pb, createGradientPill(
                    isFn ? Color.parseColor("#C2363640") : Color.parseColor("#C724242B"),
                    isFn ? Color.parseColor("#C22A2A33") : Color.parseColor("#C71A1A20"),
                    Color.parseColor("#24FFFFFF"), 22));
            attachPressAnimation(pb);
        }

        refreshOperatorStyles();
    }

    private void refreshOperatorStyles() {
        String[] opCodes = new String[]{"/", "*", "-", "+", "="};
        for (int i = 0; i < opButtons.length; i++) {
            Button b = opButtons[i];
            String op = opCodes[i];
            boolean isActive = (pendingOperator != null && pendingOperator.equals(op) && waitingForOperand);

            if (!hackerMode) {
                b.setTypeface(Typeface.SANS_SERIF, Typeface.NORMAL);
                if (isActive) {
                    setViewBackground(b, createGradientPill(
                            Color.parseColor("#FFFFFF"), Color.parseColor("#F2F2F7"),
                            Color.parseColor("#FFFFFF"), 24));
                    b.setTextColor(Color.parseColor("#FF9F0A"));
                } else {
                    setViewBackground(b, createGradientPill(
                            Color.parseColor("#FFB038"), Color.parseColor("#FF9500"),
                            Color.parseColor("#70FFD28C"), 24));
                    b.setTextColor(Color.WHITE);
                }
            } else {
                b.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
                if (isActive) {
                    setViewBackground(b, createGradientPill(
                            Color.parseColor("#6EFFFF"), Color.parseColor("#00B8D4"),
                            Color.parseColor("#A7FFEB"), 10));
                    b.setTextColor(Color.parseColor("#031014"));
                } else {
                    setViewBackground(b, createGradientPill(
                            Color.parseColor("#00E676"), Color.parseColor("#00B84B"),
                            Color.parseColor("#738CFFC3"), 10));
                    b.setTextColor(Color.parseColor("#031209"));
                }
            }
        }
    }

    private void attachPressAnimation(final View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent event) {
                int action = event.getAction();
                if (action == MotionEvent.ACTION_DOWN) {
                    view.animate().scaleX(0.94f).scaleY(0.94f).setDuration(65).start();
                } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                    view.animate().scaleX(1.0f).scaleY(1.0f).setDuration(90).start();
                }
                return false;
            }
        });
    }

    private void setupListeners() {
        // Passcode Keypad Listeners
        int[] digitIds = new int[]{
                R.id.pin_0, R.id.pin_1, R.id.pin_2, R.id.pin_3, R.id.pin_4,
                R.id.pin_5, R.id.pin_6, R.id.pin_7, R.id.pin_8, R.id.pin_9
        };
        for (int i = 0; i < digitIds.length; i++) {
            final String d = String.valueOf(i);
            findViewById(digitIds[i]).setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    haptic(8);
                    handlePinDigit(d);
                }
            });
        }

        findViewById(R.id.pin_clr).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                haptic(8);
                pinBuffer = "";
                updatePinDots(false);
                lockSubtitle.setText("5-DIGIT SECURITY VAULT");
                lockSubtitle.setTextColor(Color.parseColor("#85F5F5F7"));
            }
        });

        findViewById(R.id.pin_del).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                haptic(8);
                if (pinBuffer.length() > 0) {
                    pinBuffer = pinBuffer.substring(0, pinBuffer.length() - 1);
                    updatePinDots(false);
                }
            }
        });

        // Top Instrument Bar
        segModeToggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                haptic(10);
                toggleHackerMode(!hackerMode);
            }
        });

        btnLockVault.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                haptic(14);
                lockVault();
            }
        });

        btnHistoryToggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                haptic(10);
                toggleHistoryDrawer(!historyOpen);
            }
        });

        btnHistoryClear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                haptic(10);
                historyList.clear();
                saveHistory();
                historyAdapter.notifyDataSetChanged();
                showToast("HISTORY CLEARED");
            }
        });

        historyListView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < historyList.size()) {
                    haptic(8);
                    HistoryItem item = historyList.get(position);
                    if (isError || isEasterEgg || justEvaluated) {
                        resetAll();
                    }
                    currentInput = item.resultRaw;
                    waitingForOperand = false;
                    justEvaluated = false;
                    toggleHistoryDrawer(false);
                    nudgeReadout();
                    updateUI();
                }
            }
        });

        // Number Keys
        int[] calcDigitIds = new int[]{
                R.id.key_0, R.id.key_1, R.id.key_2, R.id.key_3, R.id.key_4,
                R.id.key_5, R.id.key_6, R.id.key_7, R.id.key_8, R.id.key_9
        };
        for (int i = 0; i < calcDigitIds.length; i++) {
            final String d = String.valueOf(i);
            Button btn = (Button) findViewById(calcDigitIds[i]);
            attachPressAnimation(btn);
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    haptic(8);
                    handleDigit(d);
                }
            });
        }

        // Decimal, DEL, AC, +/-, %
        View dotBtn = findViewById(R.id.key_dot);
        attachPressAnimation(dotBtn);
        dotBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                haptic(8);
                handleDecimal();
            }
        });

        View delBtn = findViewById(R.id.key_del);
        attachPressAnimation(delBtn);
        delBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                haptic(8);
                handleBackspace();
            }
        });

        attachPressAnimation(keyAc);
        keyAc.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                haptic(8);
                handleClear();
            }
        });

        View signBtn = findViewById(R.id.key_sign);
        attachPressAnimation(signBtn);
        signBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                haptic(8);
                handleSign();
            }
        });

        View pctBtn = findViewById(R.id.key_percent);
        attachPressAnimation(pctBtn);
        pctBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                haptic(8);
                handlePercent();
            }
        });

        // Operator Keys (+, -, *, /, =)
        bindOperator(R.id.key_div, "/");
        bindOperator(R.id.key_mul, "*");
        bindOperator(R.id.key_sub, "-");
        bindOperator(R.id.key_add, "+");

        View eqBtn = findViewById(R.id.key_eq);
        attachPressAnimation(eqBtn);
        eqBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                haptic(8);
                handleEquals();
            }
        });

        // Hacker Cyberdeck Bitwise Strip
        for (Button tb : tacButtons) {
            attachPressAnimation(tb);
        }

        btnRadixMode.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                haptic(8);
                binaryRadix = !binaryRadix;
                btnRadixMode.setText(binaryRadix ? "0bBIN" : "0xHEX");
                updateUI();
            }
        });

        findViewById(R.id.btn_bit_not).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                haptic(8);
                handleBitwiseUnary("not");
            }
        });

        findViewById(R.id.btn_bit_shl).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                haptic(8);
                handleBitwiseUnary("shl");
            }
        });

        findViewById(R.id.btn_bit_shr).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                haptic(8);
                handleBitwiseUnary("shr");
            }
        });

        bindOperator(R.id.btn_bit_xor, "^");
        bindOperator(R.id.btn_bit_and, "&");
    }

    private void bindOperator(int viewId, final String op) {
        View btn = findViewById(viewId);
        attachPressAnimation(btn);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                haptic(8);
                handleOperator(op);
            }
        });
    }

    /* =========================================================================
       MULTI-GESTURE ENGINE (Display Swipe L/R/U/D, Double-Tap Copy, Drawer Swipe)
       ========================================================================= */
    private void setupGestures() {
        displayCard.setOnTouchListener(new View.OnTouchListener() {
            float startX = 0f;
            float startY = 0f;
            float lastStepX = 0f;
            boolean stepTriggered = false;
            String axis = null;
            long lastTapMs = 0L;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (isLocked) {
                    return true;
                }
                int action = event.getActionMasked();
                float x = event.getRawX();
                float y = event.getRawY();

                if (action == MotionEvent.ACTION_DOWN) {
                    startX = x;
                    startY = y;
                    lastStepX = x;
                    stepTriggered = false;
                    axis = null;
                    return true;
                } else if (action == MotionEvent.ACTION_MOVE) {
                    float dx = x - startX;
                    float dy = y - startY;
                    if (axis == null && (Math.abs(dx) > dp(8) || Math.abs(dy) > dp(8))) {
                        axis = (Math.abs(dx) >= Math.abs(dy)) ? "H" : "V";
                    }
                    if ("H".equals(axis)) {
                        float clampedDx = Math.max(-dp(36), Math.min(dp(36), dx * 0.42f));
                        mainReadout.setTranslationX(clampedDx);
                        if (Math.abs(x - lastStepX) >= dp(42)) {
                            lastStepX = x;
                            stepTriggered = true;
                            haptic(10);
                            handleBackspace();
                        }
                    } else if ("V".equals(axis)) {
                        float clampedDy = Math.max(-dp(22), Math.min(dp(22), dy * 0.32f));
                        mainReadout.setTranslationY(clampedDy);
                    }
                    return true;
                } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                    mainReadout.animate().translationX(0f).translationY(0f).setDuration(160).start();
                    if (action == MotionEvent.ACTION_UP) {
                        float dx = x - startX;
                        float dy = y - startY;
                        if (Math.abs(dx) < dp(8) && Math.abs(dy) < dp(8)) {
                            long now = System.currentTimeMillis();
                            if (now - lastTapMs < 340L) {
                                lastTapMs = 0L;
                                copyResultToClipboard();
                            } else {
                                lastTapMs = now;
                            }
                        } else if ("H".equals(axis)) {
                            if (!stepTriggered && Math.abs(dx) >= dp(24)) {
                                haptic(10);
                                handleBackspace();
                            }
                        } else if ("V".equals(axis)) {
                            if (dy <= -dp(32)) {
                                haptic(12);
                                toggleHistoryDrawer(true);
                            } else if (dy >= dp(32)) {
                                haptic(12);
                                resetAll();
                                updateUI();
                                showToast("ALL CLEAR");
                            }
                        }
                    }
                    return true;
                }
                return false;
            }
        });

        // Swipe Down on History Drawer Header to Dismiss
        historyDrawer.setOnTouchListener(new View.OnTouchListener() {
            float startY = 0f;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    startY = event.getRawY();
                    return true;
                } else if (event.getAction() == MotionEvent.ACTION_UP) {
                    if (event.getRawY() - startY >= dp(45)) {
                        haptic(10);
                        toggleHistoryDrawer(false);
                    }
                    return true;
                }
                return false;
            }
        });
    }

    /* =========================================================================
       PASSCODE VAULT LOGIC (55555)
       ========================================================================= */
    private void updatePinDots(boolean isWrong) {
        for (int i = 0; i < 5; i++) {
            GradientDrawable dotBg = new GradientDrawable();
            dotBg.setShape(GradientDrawable.OVAL);
            if (isWrong) {
                dotBg.setColor(Color.parseColor("#FF453A"));
                dotBg.setStroke(dp(1), Color.parseColor("#FF6961"));
            } else if (i < pinBuffer.length()) {
                dotBg.setColor(Color.parseColor("#FF9F0A"));
                dotBg.setStroke(dp(1), Color.parseColor("#FFB340"));
            } else {
                dotBg.setColor(Color.parseColor("#0AFFFFFF"));
                dotBg.setStroke(dp(1), Color.parseColor("#61FFFFFF"));
            }
            setViewBackground(pinDots[i], dotBg);
        }
    }

    private void handlePinDigit(String digit) {
        if (!isLocked || pinBuffer.length() >= 5) {
            return;
        }
        pinBuffer += digit;
        updatePinDots(false);

        if (pinBuffer.length() == 5) {
            if (PASSCODE.equals(pinBuffer)) {
                haptic(18);
                uiHandler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        isLocked = false;
                        pinBuffer = "";
                        updatePinDots(false);
                        lockScreen.animate().alpha(0f).scaleX(1.04f).scaleY(1.04f)
                                .setDuration(260)
                                .withEndAction(new Runnable() {
                                    @Override
                                    public void run() {
                                        lockScreen.setVisibility(View.GONE);
                                        lockScreen.setAlpha(1f);
                                        lockScreen.setScaleX(1f);
                                        lockScreen.setScaleY(1f);
                                        showToast("VAULT UNLOCKED");
                                    }
                                }).start();
                    }
                }, 110);
            } else {
                haptic(35);
                updatePinDots(true);
                lockSubtitle.setText("INCORRECT PASSCODE");
                lockSubtitle.setTextColor(Color.parseColor("#FF453A"));
                ObjectAnimator shake = ObjectAnimator.ofFloat(
                        pinDotsRow, "translationX",
                        0f, -dp(12), dp(11), -dp(8), dp(7), -dp(3), 0f);
                shake.setDuration(420);
                shake.start();

                uiHandler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        pinBuffer = "";
                        updatePinDots(false);
                        lockSubtitle.setText("5-DIGIT SECURITY VAULT");
                        lockSubtitle.setTextColor(Color.parseColor("#85F5F5F7"));
                    }
                }, 520);
            }
        }
    }

    private void lockVault() {
        isLocked = true;
        pinBuffer = "";
        updatePinDots(false);
        lockSubtitle.setText("5-DIGIT SECURITY VAULT");
        lockSubtitle.setTextColor(Color.parseColor("#85F5F5F7"));
        if (historyOpen) {
            toggleHistoryDrawer(false);
        }
        lockScreen.setVisibility(View.VISIBLE);
    }

    /* =========================================================================
       MODE SWITCHING, ANIMATIONS & CLIPBOARD
       ========================================================================= */
    private void toggleHackerMode(boolean enableHacker) {
        hackerMode = enableHacker;
        float targetX = hackerMode ? dp(52) : 0f;
        segThumb.animate().translationX(targetX).setDuration(210)
                .setInterpolator(new DecelerateInterpolator()).start();

        tacStrip.setVisibility(hackerMode ? View.VISIBLE : View.GONE);
        showToast(hackerMode ? "HEX CYBERDECK MODE" : "STANDARD GLASS MODE");
        setupThemeDrawables();
        updateUI();
    }

    private void toggleHistoryDrawer(boolean open) {
        historyOpen = open;
        if (historyOpen) {
            historyAdapter.notifyDataSetChanged();
            historyDrawer.setVisibility(View.VISIBLE);
            historyDrawer.setTranslationY(dp(24));
            historyDrawer.setAlpha(0f);
            historyDrawer.animate().translationY(0f).alpha(1f).setDuration(220).start();
        } else {
            historyDrawer.setVisibility(View.GONE);
        }
        setupThemeDrawables();
    }

    private void runEntranceAnimations() {
        View[] sequence = new View[]{
                headerBar, displayCard,
                keyRows[0], keyRows[1], keyRows[2], keyRows[3], keyRows[4]
        };
        for (int i = 0; i < sequence.length; i++) {
            View v = sequence[i];
            v.setAlpha(0f);
            v.setTranslationY(dp(16));
            v.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(40L + (i * 48L))
                    .setDuration(380L)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        }
    }

    private void nudgeReadout() {
        mainReadout.setTranslationY(dp(4));
        mainReadout.setScaleX(0.985f);
        mainReadout.setScaleY(0.985f);
        mainReadout.animate()
                .translationY(0f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(160)
                .setInterpolator(new OvershootInterpolator(1.1f))
                .start();
    }

    private void showToast(String message) {
        gestureToast.setText(message);
        gestureToast.setVisibility(View.VISIBLE);
        gestureToast.setAlpha(0f);
        gestureToast.animate().alpha(1f).setDuration(150).start();

        if (hideToastRunnable != null) {
            uiHandler.removeCallbacks(hideToastRunnable);
        }
        hideToastRunnable = new Runnable() {
            @Override
            public void run() {
                gestureToast.animate().alpha(0f).setDuration(180)
                        .withEndAction(new Runnable() {
                            @Override
                            public void run() {
                                gestureToast.setVisibility(View.GONE);
                            }
                        }).start();
            }
        };
        uiHandler.postDelayed(hideToastRunnable, 1150);
    }

    private void copyResultToClipboard() {
        String text = formatDisplayString(currentInput);
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("GlassCalc", text));
                haptic(14);
                showToast("COPIED: " + text);
            }
        } catch (Exception ignored) {
        }
    }

    private void haptic(int ms) {
        try {
            if (vibrator != null) {
                vibrator.vibrate(ms);
            }
        } catch (Exception ignored) {
        }
    }

    /* =========================================================================
       ARITHMETIC STATE MACHINE (Zero eval, 12-Digit Precision, iOS Chaining)
       ========================================================================= */
    private void resetAll() {
        currentInput = "0";
        previousValue = null;
        pendingOperator = null;
        lastOperator = null;
        lastOperand = null;
        waitingForOperand = false;
        justEvaluated = false;
        isError = false;
        isEasterEgg = false;
        expressionText = "";
    }

    private double roundPrecision(double num) {
        if (Double.isNaN(num) || Double.isInfinite(num)) {
            return Double.NaN;
        }
        if (num == 0.0d) {
            return 0.0d;
        }
        try {
            return new BigDecimal(num, new MathContext(12)).doubleValue();
        } catch (Exception e) {
            return num;
        }
    }

    private String numberToRawString(double num) {
        if (Double.isNaN(num) || Double.isInfinite(num)) {
            return "Error";
        }
        double clean = roundPrecision(num);
        if (clean == 0.0d) {
            return "0";
        }
        double absVal = Math.abs(clean);
        if (absVal >= 1e12 || (absVal > 0 && absVal < 1e-9)) {
            return String.format(Locale.US, "%.6e", clean).replaceAll("\\.?0+e", "e");
        }
        BigDecimal bd = BigDecimal.valueOf(clean).stripTrailingZeros();
        String plain = bd.toPlainString();
        if (plain.length() > 16) {
            return String.format(Locale.US, "%.6e", clean).replaceAll("\\.?0+e", "e");
        }
        return plain;
    }

    private String formatDisplayString(String rawStr) {
        if ("Error".equals(rawStr) || "made by Xper".equals(rawStr)) {
            return rawStr;
        }
        if (rawStr.contains("e") || rawStr.contains("E")) {
            return rawStr;
        }
        boolean isNeg = rawStr.startsWith("-");
        String work = isNeg ? rawStr.substring(1) : rawStr;
        int dotIdx = work.indexOf('.');
        String intPart = (dotIdx >= 0) ? work.substring(0, dotIdx) : work;
        String decPart = (dotIdx >= 0) ? work.substring(dotIdx + 1) : null;

        if (intPart.length() == 0) {
            intPart = "0";
        }

        String formattedInt;
        try {
            long intVal = Long.parseLong(intPart);
            DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
            DecimalFormat df = new DecimalFormat("#,###", symbols);
            formattedInt = df.format(intVal);
        } catch (Exception e) {
            formattedInt = intPart;
        }

        String result = (isNeg ? "-" : "") + formattedInt;
        if (decPart != null) {
            result += "." + decPart;
        }
        return result;
    }

    private String operatorSymbol(String op) {
        if ("+".equals(op)) return "+";
        if ("-".equals(op)) return "−";
        if ("*".equals(op)) return "×";
        if ("/".equals(op)) return "÷";
        if ("^".equals(op)) return "XOR";
        if ("&".equals(op)) return "AND";
        return "";
    }

    private double computeArithmetic(double left, double right, String op) {
        double res;
        if ("+".equals(op)) {
            res = left + right;
        } else if ("-".equals(op)) {
            res = left - right;
        } else if ("*".equals(op)) {
            res = left * right;
        } else if ("/".equals(op)) {
            if (right == 0.0d) {
                return Double.NaN;
            }
            res = left / right;
        } else if ("^".equals(op)) {
            res = ((long) left) ^ ((long) right);
        } else if ("&".equals(op)) {
            res = ((long) left) & ((long) right);
        } else {
            res = right;
        }
        return roundPrecision(res);
    }

    private void handleDigit(String digit) {
        if (isError || isEasterEgg) {
            resetAll();
        }
        if (waitingForOperand) {
            currentInput = digit;
            waitingForOperand = false;
            justEvaluated = false;
            nudgeReadout();
            updateUI();
            return;
        }
        if (justEvaluated) {
            currentInput = digit;
            previousValue = null;
            pendingOperator = null;
            justEvaluated = false;
            expressionText = "";
            nudgeReadout();
            updateUI();
            return;
        }
        int digitCount = currentInput.replaceAll("[^0-9]", "").length();
        if (digitCount >= MAX_DIGITS) {
            return;
        }
        if ("0".equals(currentInput)) {
            currentInput = digit;
        } else if ("-0".equals(currentInput)) {
            currentInput = "-" + digit;
        } else {
            currentInput += digit;
        }
        updateUI();
    }

    private void handleDecimal() {
        if (isError || isEasterEgg) {
            resetAll();
        }
        if (waitingForOperand) {
            currentInput = "0.";
            waitingForOperand = false;
            justEvaluated = false;
            updateUI();
            return;
        }
        if (justEvaluated) {
            currentInput = "0.";
            previousValue = null;
            pendingOperator = null;
            justEvaluated = false;
            expressionText = "";
            updateUI();
            return;
        }
        if (!currentInput.contains(".")) {
            currentInput += ".";
            updateUI();
        }
    }

    private double parseSafeDouble(String s) {
        try {
            return Double.parseDouble(s);
        } catch (Exception e) {
            return 0.0d;
        }
    }

    private void handleOperator(String nextOp) {
        if (isError || isEasterEgg) {
            resetAll();
            updateUI();
            return;
        }
        double inputValue = parseSafeDouble(currentInput);

        if (pendingOperator != null && waitingForOperand) {
            pendingOperator = nextOp;
            expressionText = formatDisplayString(numberToRawString(previousValue)) + " " + operatorSymbol(nextOp);
            updateUI();
            return;
        }

        if (previousValue == null || justEvaluated) {
            previousValue = inputValue;
        } else if (pendingOperator != null) {
            String leftStr = formatDisplayString(numberToRawString(previousValue));
            String rightStr = formatDisplayString(numberToRawString(inputValue));
            String opSym = operatorSymbol(pendingOperator);
            double result = computeArithmetic(previousValue, inputValue, pendingOperator);

            if (Double.isNaN(result)) {
                expressionText = leftStr + " " + opSym + " " + rightStr;
                currentInput = "Error";
                isError = true;
                previousValue = null;
                pendingOperator = null;
                waitingForOperand = false;
                updateUI();
                return;
            }

            String resRaw = numberToRawString(result);
            addHistoryEntry(leftStr + " " + opSym + " " + rightStr, formatDisplayString(resRaw), resRaw);
            previousValue = result;
            currentInput = resRaw;
            nudgeReadout();
        }

        pendingOperator = nextOp;
        waitingForOperand = true;
        justEvaluated = false;
        expressionText = formatDisplayString(numberToRawString(previousValue)) + " " + operatorSymbol(nextOp);
        updateUI();
    }

    private void handleEquals() {
        if (isError || isEasterEgg) {
            resetAll();
            updateUI();
            return;
        }

        // Easter egg: typing 69 and pressing = shows "made by Xper"
        if (pendingOperator == null && !justEvaluated && parseSafeDouble(currentInput) == 69.0d) {
            expressionText = "69 =";
            currentInput = "made by Xper";
            isEasterEgg = true;
            previousValue = null;
            pendingOperator = null;
            waitingForOperand = false;
            justEvaluated = true;
            nudgeReadout();
            updateUI();
            return;
        }

        double currentVal = parseSafeDouble(currentInput);
        double leftVal;
        double rightVal;
        String op;

        if (pendingOperator != null) {
            leftVal = previousValue;
            rightVal = currentVal;
            op = pendingOperator;
            lastOperator = op;
            lastOperand = rightVal;
        } else if (lastOperator != null && lastOperand != null) {
            leftVal = currentVal;
            rightVal = lastOperand;
            op = lastOperator;
        } else {
            return;
        }

        String leftStr = formatDisplayString(numberToRawString(leftVal));
        String rightStr = formatDisplayString(numberToRawString(rightVal));
        String opSym = operatorSymbol(op);
        String exprLabel = leftStr + " " + opSym + " " + rightStr;
        double result = computeArithmetic(leftVal, rightVal, op);

        if (Double.isNaN(result)) {
            expressionText = exprLabel;
            currentInput = "Error";
            isError = true;
            previousValue = null;
            pendingOperator = null;
            waitingForOperand = false;
            justEvaluated = false;
            updateUI();
            return;
        }

        String resRaw = numberToRawString(result);
        String resFormatted = formatDisplayString(resRaw);
        expressionText = exprLabel + " =";
        currentInput = resRaw;
        previousValue = result;
        pendingOperator = null;
        waitingForOperand = false;
        justEvaluated = true;

        addHistoryEntry(exprLabel, resFormatted, resRaw);
        nudgeReadout();
        updateUI();
    }

    private void handleClear() {
        if (!isError && !isEasterEgg && !waitingForOperand && !"0".equals(currentInput)) {
            currentInput = "0";
            if (justEvaluated) {
                resetAll();
            }
        } else {
            resetAll();
        }
        updateUI();
    }

    private void handleSign() {
        if (isError || isEasterEgg) {
            resetAll();
            updateUI();
            return;
        }
        if (waitingForOperand) {
            currentInput = "-0";
            waitingForOperand = false;
            updateUI();
            return;
        }
        if (currentInput.startsWith("-")) {
            currentInput = currentInput.substring(1);
        } else {
            currentInput = "-" + currentInput;
        }
        if (justEvaluated) {
            previousValue = parseSafeDouble(currentInput);
        }
        updateUI();
    }

    private void handlePercent() {
        if (isError || isEasterEgg) {
            resetAll();
            updateUI();
            return;
        }
        double val = parseSafeDouble(currentInput);
        double pctResult;
        if (previousValue != null && ("+".equals(pendingOperator) || "-".equals(pendingOperator))) {
            pctResult = roundPrecision(previousValue * (val / 100.0d));
        } else {
            pctResult = roundPrecision(val / 100.0d);
        }
        currentInput = numberToRawString(pctResult);
        waitingForOperand = false;
        if (justEvaluated) {
            previousValue = pctResult;
        }
        nudgeReadout();
        updateUI();
    }

    private void handleBackspace() {
        if (isError || isEasterEgg) {
            resetAll();
            updateUI();
            return;
        }
        if (waitingForOperand || justEvaluated) {
            return;
        }
        if (currentInput.contains("e") || currentInput.contains("E")) {
            currentInput = "0";
            updateUI();
            return;
        }
        if (currentInput.length() <= 1 || (currentInput.length() == 2 && currentInput.startsWith("-"))) {
            currentInput = "0";
        } else {
            String next = currentInput.substring(0, currentInput.length() - 1);
            if ("-".equals(next) || "-0".equals(next) || next.length() == 0) {
                next = "0";
            }
            currentInput = next;
        }
        updateUI();
    }

    private void handleBitwiseUnary(String fnName) {
        if (isError || isEasterEgg) {
            resetAll();
        }
        long intVal = (long) parseSafeDouble(currentInput);
        long res;
        String label;

        if ("not".equals(fnName)) {
            res = ~intVal;
            label = "~(" + intVal + ")";
        } else if ("shl".equals(fnName)) {
            res = intVal << 1;
            label = intVal + " << 1";
        } else if ("shr".equals(fnName)) {
            res = intVal >> 1;
            label = intVal + " >> 1";
        } else {
            return;
        }

        String resRaw = numberToRawString((double) res);
        expressionText = label + " =";
        currentInput = resRaw;
        waitingForOperand = false;
        justEvaluated = true;
        if (pendingOperator == null) {
            previousValue = (double) res;
        }
        addHistoryEntry(label, formatDisplayString(resRaw), resRaw);
        nudgeReadout();
        updateUI();
    }

    private void updateUI() {
        String displayStr = formatDisplayString(currentInput);
        mainReadout.setText(displayStr);
        expressionLine.setText(expressionText);

        if (hackerMode) {
            if (isError || isEasterEgg) {
                tacTelemetry.setText(isError ? "SEGFAULT // 0x00" : "ROOT@SYS // READY");
            } else {
                int intNow = (int) parseSafeDouble(currentInput);
                if (binaryRadix) {
                    String binStr = Integer.toBinaryString(intNow & 0xFFFF);
                    while (binStr.length() < 8) {
                        binStr = "0" + binStr;
                    }
                    if (binStr.length() > 12) {
                        binStr = binStr.substring(binStr.length() - 12);
                    }
                    tacTelemetry.setText("0b" + binStr);
                } else {
                    tacTelemetry.setText("0x" + Integer.toHexString(intNow).toUpperCase(Locale.US));
                }
            }
        } else {
            tacTelemetry.setText("SWIPE L/R: DEL");
        }

        if (isEasterEgg) {
            mainReadout.setTextColor(hackerMode ? Color.parseColor("#00E676") : Color.parseColor("#FF9F0A"));
            mainReadout.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30);
        } else {
            mainReadout.setTextColor(hackerMode ? Color.parseColor("#E8FFF3") : Color.WHITE);
            int len = displayStr.length();
            float sizeSp = 54f;
            if (len > 14) {
                sizeSp = 28f;
            } else if (len > 11) {
                sizeSp = 34f;
            } else if (len > 9) {
                sizeSp = 40f;
            } else if (len > 7) {
                sizeSp = 46f;
            }
            mainReadout.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        }

        if (!isError && !isEasterEgg && !waitingForOperand && !"0".equals(currentInput)) {
            keyAc.setText("C");
        } else {
            keyAc.setText("AC");
        }

        refreshOperatorStyles();
    }

    /* =========================================================================
       PERSISTENT HISTORY STORAGE (SharedPreferences + ListView Adapter)
       ========================================================================= */
    private void addHistoryEntry(String expr, String resFormatted, String resRaw) {
        if (expr == null || expr.length() == 0 || "Error".equals(resFormatted)) {
            return;
        }
        historyList.add(0, new HistoryItem(expr, resFormatted, resRaw));
        while (historyList.size() > MAX_HISTORY) {
            historyList.remove(historyList.size() - 1);
        }
        saveHistory();
        historyAdapter.notifyDataSetChanged();
    }

    private void loadHistory() {
        historyList.clear();
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            String raw = prefs.getString(KEY_HISTORY, "[]");
            JSONArray arr = new JSONArray(raw);
            int limit = Math.min(arr.length(), MAX_HISTORY);
            for (int i = 0; i < limit; i++) {
                JSONObject obj = arr.getJSONObject(i);
                historyList.add(new HistoryItem(
                        obj.optString("expr", ""),
                        obj.optString("resFormatted", "0"),
                        obj.optString("resRaw", "0")));
            }
        } catch (Exception ignored) {
        }
    }

    private void saveHistory() {
        try {
            JSONArray arr = new JSONArray();
            for (HistoryItem item : historyList) {
                JSONObject obj = new JSONObject();
                obj.put("expr", item.expr);
                obj.put("resFormatted", item.resultFormatted);
                obj.put("resRaw", item.resultRaw);
                arr.put(obj);
            }
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            prefs.edit().putString(KEY_HISTORY, arr.toString()).commit();
        } catch (Exception ignored) {
        }
    }

    private class HistoryAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return historyList.isEmpty() ? 1 : historyList.size();
        }

        @Override
        public Object getItem(int position) {
            return historyList.isEmpty() ? null : historyList.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (historyList.isEmpty()) {
                TextView emptyView = new TextView(MainActivity.this);
                emptyView.setText("No calculations yet");
                emptyView.setGravity(Gravity.CENTER);
                emptyView.setPadding(dp(12), dp(44), dp(12), dp(44));
                emptyView.setTextColor(Color.parseColor("#61F5F5F7"));
                emptyView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                return emptyView;
            }

            HistoryItem item = historyList.get(position);
            LinearLayout card = new LinearLayout(MainActivity.this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(12), dp(10), dp(12), dp(10));
            setViewBackground(card, createGradientPill(
                    Color.parseColor("#0AFFFFFF"), Color.parseColor("#08FFFFFF"),
                    hackerMode ? Color.parseColor("#2400E676") : Color.parseColor("#12FFFFFF"),
                    hackerMode ? 8 : 14));

            TextView exprTv = new TextView(MainActivity.this);
            exprTv.setGravity(Gravity.RIGHT);
            exprTv.setText(item.expr);
            exprTv.setTextColor(Color.parseColor("#80F5F5F7"));
            exprTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);

            TextView resTv = new TextView(MainActivity.this);
            resTv.setGravity(Gravity.RIGHT);
            resTv.setText(item.resultFormatted);
            resTv.setTextColor(hackerMode ? Color.parseColor("#00E676") : Color.parseColor("#FF9F0A"));
            resTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
            if (hackerMode) {
                resTv.setTypeface(Typeface.MONOSPACE, Typeface.NORMAL);
            }

            card.addView(exprTv);
            card.addView(resTv);
            return card;
        }
    }
}
