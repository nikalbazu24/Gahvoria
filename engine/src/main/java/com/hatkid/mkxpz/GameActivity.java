package com.hatkid.mkxpz;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.Base64;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;

import com.hatkid.mkxpz.gamepad.Gamepad;
import com.hatkid.mkxpz.gamepad.GamepadConfig;

import org.libsdl.app.SDLActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.cert.X509Certificate;
import java.util.Locale;
import java.util.concurrent.FutureTask;

import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;

/**
 * Gahvoria's game screen: hosts the mkxp-z engine (modern Ruby 3.1 or classic Ruby 1.8).
 *
 * The app starts it with {@link #intent}. The native engine reads {@code GAME_PATH} and calls
 * the static methods below by name (see mkxp-z/src), so their names and signatures must not change.
 * It runs in its own process (":game"): Ruby cannot start twice in one process, so the process
 * ends with the game.
 */
public class GameActivity extends SDLActivity
{
    private static final String TAG = "Gahvoria[Game]";

    public static final String EXTRA_GAME_PATH = "gahvoria.GAME_PATH";
    public static final String EXTRA_TITLE = "gahvoria.TITLE";
    public static final String EXTRA_SAVE_DIR = "gahvoria.SAVE_DIR";
    public static final String EXTRA_ENGINE = "gahvoria.ENGINE";
    public static final String EXTRA_SCREEN = "gahvoria.SCREEN";
    public static final String EXTRA_RTP_ROOT = "gahvoria.RTP_ROOT";
    public static final String EXTRA_TOUCH = "gahvoria.TOUCH";
    /** Short line under the title on the loading screen ("Essentials 17.2 · motor clásico"). */
    public static final String EXTRA_INFO = "gahvoria.INFO";
    /** The palette in use: bg, bg2, ink, muted, accent, accent2, accent3, onAccent, ok, warn (ARGB ints). */
    public static final String EXTRA_COLORS = "gahvoria.COLORS";
    /** The player's arrangement of the touch controls ("dpad,0.05,-0.02,1.2,0;..."), empty for the default. */
    public static final String EXTRA_PAD = "gahvoria.PAD";
    /** A small copy of the game's cover, for the blurred background of the loading screen ("" if none). */
    public static final String EXTRA_COVER = "gahvoria.COVER";
    /** Translation: the folder that keeps this game's translations, the provider, the target language and the DeepL key. */
    public static final String EXTRA_TR_DIR = "gahvoria.TR_DIR";
    public static final String EXTRA_TR_PROVIDER = "gahvoria.TR_PROVIDER";
    public static final String EXTRA_TR_TARGET = "gahvoria.TR_TARGET";
    public static final String EXTRA_TR_KEY = "gahvoria.TR_KEY";
    /** Picture style ("crt" = old TV lines) and the wide-screen mode value. */
    public static final String EXTRA_FILTER = "gahvoria.FILTER";
    /** Lean-back angle in degrees (0 to 60) of the experimental 2.5D / 3D effect; 0 = flat. */
    public static final String EXTRA_TILT = "gahvoria.TILT";
    /** Physical controller remapping + combos spec (core/ControllerMap). */
    public static final String EXTRA_CONTROLLER_MAP = "gahvoria.CONTROLLER_MAP";
    /** Screen orientation: "landscape", "portrait" or "auto". */
    public static final String EXTRA_ORIENTATION = "gahvoria.ORIENTATION";
    public static final String EXTRA_DIAGONAL = "gahvoria.DIAGONAL";
    public static final String EXTRA_HAPTICS = "gahvoria.HAPTICS";
    public static final String EXTRA_TOUCH_MOUSE = "gahvoria.TOUCH_MOUSE";
    public static final String EXTRA_PATH_CACHE = "gahvoria.PATH_CACHE";
    public static final String EXTRA_IDLE_GC = "gahvoria.IDLE_GC";
    public static final String EXTRA_PURE_RMXP = "gahvoria.PURE_RMXP";
    public static final String EXTRA_TEXT_PATCH = "gahvoria.TEXT_PATCH";
    public static final String EXTRA_ADRENO_SAFE = "gahvoria.ADRENO_SAFE";
    public static final String EXTRA_SHOW_FPS = "gahvoria.SHOW_FPS";

    public static final String ENGINE_MODERN = "modern";
    public static final String ENGINE_CLASSIC = "classic";
    public static final String SCREEN_ORIGINAL = "original";
    /** Wide only on the map; menus and battles keep their own shape in the middle. */
    public static final String SCREEN_WIDE = "wide_safe";
    /** Wide everywhere, battles included. */
    public static final String SCREEN_WIDE_FULL = "wide";

    /** Read by the native engine through JNI (main.cpp). */
    @SuppressWarnings("unused")
    private static String GAME_PATH = "";

    private static Handler sMain;
    private static Vibrator sVibrator;
    private static TextView sFps;
    private static LoadingScreen sScreen;

    private boolean mClassic;
    private boolean mTouch = true;
    private final Gamepad mGamepad = new Gamepad();
    private boolean mPadHidden;
    private boolean mPadManuallyHidden;
    private LinearLayout mQuickBar;
    private TextView mSpeedBtn;
    private TextView mAutoBtn;
    private TextView mEyeBtn;
    private int mSpeed = 1;
    private File mCmdFile;
    private File mShotsDir;
    private FutureTask<File> mTrust;
    private Dialog mExit;
    private Dialog mQuickMenu;
    private Look mLook;
    private String mTitle = "";

    /** Builds the intent that opens a game. */
    public static Intent intent(Context c, File game, String title, File saveDir, String engine,
                                String screen, File rtpRoot, boolean touch, String info, int[] colors)
    {
        return new Intent(c, GameActivity.class)
            .putExtra(EXTRA_GAME_PATH, game.getAbsolutePath())
            .putExtra(EXTRA_TITLE, title)
            .putExtra(EXTRA_SAVE_DIR, saveDir.getAbsolutePath())
            .putExtra(EXTRA_ENGINE, engine)
            .putExtra(EXTRA_SCREEN, screen)
            .putExtra(EXTRA_RTP_ROOT, rtpRoot == null ? "" : rtpRoot.getAbsolutePath())
            .putExtra(EXTRA_TOUCH, touch)
            .putExtra(EXTRA_INFO, info == null ? "" : info)
            .putExtra(EXTRA_COLORS, colors);
    }

    /** True when this APK carries the classic engine (Ruby 1.8). */
    public static boolean classicAvailable(Context c)
    {
        return new File(c.getApplicationInfo().nativeLibraryDir, "libmkxp-z-legacy.so").isFile();
    }

    /** Clears compiled script cache for [game] so the next launch rebuilds it cleanly. */
    public static boolean clearGameCache(Context c, File game)
    {
        if (c == null || game == null) return false;
        String hash = digest(game.getAbsolutePath());
        File scriptsRoot = new File(c.getCacheDir(), "scripts");
        boolean removed = false;
        File[] versions = scriptsRoot.listFiles();
        if (versions != null) {
            for (File v : versions) {
                File target = new File(v, hash);
                if (target.exists() && deleteRecursive(target)) removed = true;
            }
        }
        return removed;
    }

    private static boolean deleteRecursive(File f)
    {
        if (f.isDirectory()) {
            File[] children = f.listFiles();
            if (children != null) for (File ch : children) deleteRecursive(ch);
        }
        return f.delete();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        long loadingStarted = SystemClock.elapsedRealtime();
        Intent i = getIntent();
        String orient = i == null ? null : i.getStringExtra(EXTRA_ORIENTATION);
        mLook = new Look(this, i == null ? null : i.getIntArrayExtra(EXTRA_COLORS));
        String path = i == null ? null : i.getStringExtra(EXTRA_GAME_PATH);
        String givenTitle = i == null ? null : i.getStringExtra(EXTRA_TITLE);
        mTitle = givenTitle == null ? "" : givenTitle;
        boolean valid = path != null && new File(path).isDirectory();
        if (valid) GAME_PATH = path;
        mClassic = i != null && ENGINE_CLASSIC.equals(i.getStringExtra(EXTRA_ENGINE)) && classicAvailable(this);
        mTouch = i == null || i.getBooleanExtra(EXTRA_TOUCH, true);
        sMain = new Handler(Looper.getMainLooper());
        sVibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (valid) {
            mTrust = new FutureTask<>(() -> trustFile(getApplicationContext()));
            new Thread(mTrust, "GahvoriaTrust").start();
            prepareEnvironment(new File(path), i);
        }

        super.onCreate(savedInstanceState);
        if ("portrait".equals(orient)) {
            setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT);
        } else if ("auto".equals(orient)) {
            setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR);
        }
        if (!valid) {
            Log.e(TAG, "No game folder: " + path);
            finish();
            return;
        }
        if (mLayout == null) return;

        Gamepad.sHaptics = i == null || i.getBooleanExtra(EXTRA_HAPTICS, true);
        GamepadConfig config = new GamepadConfig();
        config.diagonalMovement = i != null && i.getBooleanExtra(EXTRA_DIAGONAL, false);
        mGamepad.init(config, !mTouch);
        mGamepad.setControllerSpec(i == null ? null : i.getStringExtra(EXTRA_CONTROLLER_MAP));
        mGamepad.setOnKeyDownListener(k -> SDLActivity.onNativeKeyDown(k));
        mGamepad.setOnKeyUpListener(k -> SDLActivity.onNativeKeyUp(k));
        mGamepad.setOnActionListener(this::handleControllerAction);
        mGamepad.setLayout(i == null ? null : i.getStringExtra(EXTRA_PAD));
        if (mTouch) mGamepad.attachTo(this, mLayout);
        mPadHidden = !mTouch;

        sFps = new TextView(this);
        sFps.setTextColor(Color.argb(180, 255, 255, 255));
        sFps.setTextSize(12);
        sFps.setPadding(24, 16, 0, 0);
        sFps.setVisibility(View.GONE);
        mLayout.addView(sFps, new RelativeLayout.LayoutParams(-2, -2));

        addQuickBar();

        sScreen = new LoadingScreen(this, mLook, mTitle, i.getStringExtra(EXTRA_INFO), i.getStringExtra(EXTRA_COVER), loadingStarted, new LoadingScreen.Host()
        {
            @Override
            public void exit()
            {
                finish();
            }

            @Override
            public void copyReport(long[] times, long totalMs)
            {
                copyText(buildReport(times, totalMs));
                notice("Informe copiado. Pégalo donde quieras enviarlo.", mLook.ok);
            }

            @Override
            public void loaded(long[] times, long totalMs)
            {
                saveLoadTimes(times, totalMs);
            }

            @Override
            public String diagStatus()
            {
                return buildDiagStatus();
            }
        });
        mLayout.addView(sScreen, new RelativeLayout.LayoutParams(-1, -1));
    }

    private com.hatkid.mkxpz.translate.TranslatorService mTranslator;

    /** When this game is set to be translated, tells the Ruby side where the translations live and starts the translator. */
    private void startTranslator(Intent i) throws Exception
    {
        String dir = i.getStringExtra(EXTRA_TR_DIR);
        if (dir == null || dir.isEmpty()) {
            setenv("ESSENTIA_TR_FILE", "");
            setenv("ESSENTIA_TR_REQ", "");
            return;
        }
        File folder = new File(dir);
        //noinspection ResultOfMethodCallIgnored
        folder.mkdirs();
        mTranslator = new com.hatkid.mkxpz.translate.TranslatorService(this, folder,
            i.getStringExtra(EXTRA_TR_PROVIDER), i.getStringExtra(EXTRA_TR_TARGET), i.getStringExtra(EXTRA_TR_KEY));
        setenv("ESSENTIA_TR_FILE", mTranslator.translationsFile().getAbsolutePath());
        setenv("ESSENTIA_TR_REQ", mTranslator.requestDir().getAbsolutePath());
        mTranslator.start();
        String p = i.getStringExtra(EXTRA_TR_PROVIDER);
        if ((p == null || "mlkit".equals(p)) && !com.hatkid.mkxpz.translate.TranslatorService.mlkitAvailable(this)) {
            // Handhelds without Google Play services: tell the player once the game is on screen.
            new Handler(Looper.getMainLooper()).postDelayed(() ->
                notice("El traductor del teléfono necesita servicios de Google, que este equipo no tiene. Usa DeepL en Ajustes → Traducción.", mLook.warn), 6000);
        }
    }

    /** Settings the engine and its compatibility scripts read from the environment. */
    private void prepareEnvironment(File game, Intent i)
    {
        try {
            String save = i.getStringExtra(EXTRA_SAVE_DIR);
            File saveDir = save == null || save.isEmpty() ? game : new File(save);
            //noinspection ResultOfMethodCallIgnored
            saveDir.mkdirs();
            setenv("ESSENTIA_DATA_DIR", saveDir.getAbsolutePath());
            String screen = i.getStringExtra(EXTRA_SCREEN);
            setenv("ESSENTIA_SCREEN_MODE", screen == null || screen.isEmpty() ? SCREEN_ORIGINAL : screen);
            String orient = i.getStringExtra(EXTRA_ORIENTATION);
            setenv("ESSENTIA_ORIENTATION", orient == null || orient.isEmpty() ? "landscape" : orient);
            setenv("ESSENTIA_WIDE_BATTLES", SCREEN_WIDE_FULL.equals(screen) ? "1" : "0");
            // The wide picture takes the shape of this screen (a 16:9 console, a 20:9 phone...)
            android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
            float aspect = Math.max(dm.widthPixels, dm.heightPixels) / (float) Math.max(1, Math.min(dm.widthPixels, dm.heightPixels));
            setenv("ESSENTIA_ASPECT", String.format(Locale.US, "%.4f", aspect));
            String filter = i.getStringExtra(EXTRA_FILTER);
            setenv("ESSENTIA_FILTER", filter == null ? "" : filter);
            setenv("ESSENTIA_TILT", String.valueOf(Math.max(0, Math.min(60, i.getIntExtra(EXTRA_TILT, 0)))));
            setenv("ESSENTIA_DIAGONAL", i.getBooleanExtra(EXTRA_DIAGONAL, false) ? "1" : "0");
            setenv("ESSENTIA_TOUCH_MOUSE", i.getBooleanExtra(EXTRA_TOUCH_MOUSE, true) ? "1" : "0");
            setenv("ESSENTIA_PATH_CACHE", i.getBooleanExtra(EXTRA_PATH_CACHE, true) ? "1" : "0");
            setenv("ESSENTIA_IDLE_GC", i.getBooleanExtra(EXTRA_IDLE_GC, true) ? "1" : "0");
            setenv("ESSENTIA_PURE_RMXP", i.getBooleanExtra(EXTRA_PURE_RMXP, false) ? "1" : "0");
            setenv("ESSENTIA_NO_TEXT_CACHE", i.getBooleanExtra(EXTRA_TEXT_PATCH, false) ? "1" : "0");
            setenv("ESSENTIA_SHOW_FPS", i.getBooleanExtra(EXTRA_SHOW_FPS, false) ? "1" : "0");
            if (i.getBooleanExtra(EXTRA_ADRENO_SAFE, false)) {
                setenv("ESSENTIA_SUBIMAGE_FIX", "1");
                setenv("ESSENTIA_ENABLE_BLITTING", "0");
            } else {
                setenv("ESSENTIA_SUBIMAGE_FIX", "");
                setenv("ESSENTIA_ENABLE_BLITTING", "");
            }
            // Live action channel (Turbo speed, screenshots) read by essentia_actions.rb
            File cmdDir = new File(getCacheDir(), "cmd");
            //noinspection ResultOfMethodCallIgnored
            cmdDir.mkdirs();
            mCmdFile = new File(cmdDir, "actions.cmd");
            //noinspection ResultOfMethodCallIgnored
            mCmdFile.delete();
            File ackFile = new File(cmdDir, "actions.ack");
            //noinspection ResultOfMethodCallIgnored
            ackFile.delete();
            mShotsDir = new File(saveDir, "Screenshots");
            //noinspection ResultOfMethodCallIgnored
            mShotsDir.mkdirs();
            setenv("ESSENTIA_CMD_FILE", mCmdFile.getAbsolutePath());
            setenv("ESSENTIA_ACK_FILE", ackFile.getAbsolutePath());
            setenv("ESSENTIA_SHOTS_DIR", mShotsDir.getAbsolutePath());
            startTranslator(i);
            setenv("ESSENTIA_LANG", Locale.getDefault().getLanguage());
            File errorFile = new File(getFilesDir(), "last_error.txt");
            //noinspection ResultOfMethodCallIgnored
            errorFile.delete();  // only an error of this session may be reported
            setenv("ESSENTIA_ERROR_FILE", errorFile.getAbsolutePath());
            File scripts = new File(getCacheDir(), "scripts/v" + versionCode() + "/" + digest(game.getAbsolutePath()));
            //noinspection ResultOfMethodCallIgnored
            scripts.mkdirs();
            setenv("ESSENTIA_ISEQ_DIR", scripts.getAbsolutePath());
            // Windows folders some games use (e.g. Dir.chdir(ENV["TEMP"]), ENV["USERPROFILE"], ENV["APPDATA"])
            File tmp = new File(getCacheDir(), "game-tmp");
            //noinspection ResultOfMethodCallIgnored
            tmp.mkdirs();
            for (String k : new String[]{"TEMP", "TMP", "TMPDIR"}) setenv(k, tmp.getAbsolutePath());
            for (String k : new String[]{"USERPROFILE", "APPDATA", "LOCALAPPDATA"}) setenv(k, saveDir.getAbsolutePath());
            setenv("USERNAME", "Player");
            String rtp = i.getStringExtra(EXTRA_RTP_ROOT);
            setenv("ESSENTIA_RTP", rtp == null || rtp.isEmpty() ? "" : findRtp(game, new File(rtp)));
            setenv("SDL_ACCELEROMETER_AS_JOYSTICK", "0");
            if (!mClassic) {
                // Fewer garbage-collection pauses in big Essentials games (modern engine only)
                setenv("RUBY_GC_HEAP_INIT_SLOTS", "600000");
                setenv("RUBY_GC_HEAP_FREE_SLOTS", "150000");
                setenv("RUBY_GC_HEAP_GROWTH_FACTOR", "1.4");
                setenv("RUBY_GC_MALLOC_LIMIT", "50331648");
                setenv("RUBY_GC_MALLOC_LIMIT_MAX", "201326592");
                setenv("RUBY_GC_OLDMALLOC_LIMIT", "50331648");
                setenv("RUBY_GC_OLDMALLOC_LIMIT_MAX", "201326592");
            }
        } catch (Exception e) {
            Log.w(TAG, "Could not prepare the game environment", e);
        }
    }

    private static void setenv(String k, String v) throws Exception
    {
        android.system.Os.setenv(k, v, true);
    }

    private int versionCode()
    {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    private static String digest(String s)
    {
        try {
            byte[] h = MessageDigest.getInstance("SHA-1").digest(s.getBytes("UTF-8"));
            StringBuilder b = new StringBuilder();
            for (int k = 0; k < 8; k++) b.append(String.format(Locale.ROOT, "%02x", h[k]));
            return b.toString();
        } catch (Exception e) {
            return Integer.toHexString(s.hashCode());
        }
    }

    /** RPG Maker RTP folders under the RTP root that match this game's RPG Maker version. */
    static String findRtp(File game, File root)
    {
        String kind = "XP";
        File data = null;
        String[] names = game.list();
        if (names != null) for (String n : names) {
            String l = n.toLowerCase(Locale.ROOT);
            if (l.equals("game.rgss3a")) kind = "VXAce";
            else if (l.equals("game.rgss2a") && !kind.equals("VXAce")) kind = "VX";
            else if (l.equals("data")) data = new File(game, n);
        }
        if (data != null && kind.equals("XP")) {
            String[] d = data.list();
            if (d != null) for (String n : d) {
                String l = n.toLowerCase(Locale.ROOT);
                if (l.endsWith(".rvdata2")) { kind = "VXAce"; break; }
                if (l.endsWith(".rvdata")) kind = "VX";
            }
        }
        String[] wanted = kind.equals("XP") ? new String[]{"XP", "RPGXP", "RMXP", "Standard"}
            : kind.equals("VX") ? new String[]{"VX", "RPGVX", "RMVX"}
            : new String[]{"VXAce", "VX Ace", "RPGVXAce", "RMVXAce", "VXA", "Ace"};
        String[] present = root.list();
        if (present == null) return "";
        StringBuilder out = new StringBuilder();
        for (String w : wanted) for (String p : present) {
            if (p.equalsIgnoreCase(w) && new File(root, p).isDirectory()) {
                if (out.length() > 0) out.append(':');
                out.append(new File(root, p).getAbsolutePath());
            }
        }
        return out.toString();
    }

    /** Android's trusted roots as a PEM file, so HTTPS inside games works with OpenSSL. */
    private static File trustFile(Context c) throws Exception
    {
        // Building the file means reading ~140 certificates; the engine waits for it to start. Android's roots
        // only change with the system or this app, so a file newer than both is reused.
        File cached = new File(c.getCacheDir(), "android-trust.pem");
        try {
            long installed = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).lastUpdateTime;
            if (cached.isFile() && cached.length() > 1000 && cached.lastModified() > installed
                && cached.lastModified() > System.currentTimeMillis() - 7L * 24 * 3600 * 1000) return cached;
        } catch (Exception ignored) { }
        TrustManagerFactory factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        factory.init((KeyStore) null);
        StringBuilder pem = new StringBuilder();
        for (TrustManager m : factory.getTrustManagers()) if (m instanceof X509TrustManager) {
            for (X509Certificate cert : ((X509TrustManager) m).getAcceptedIssuers()) {
                pem.append("-----BEGIN CERTIFICATE-----\n");
                String enc = Base64.encodeToString(cert.getEncoded(), Base64.NO_WRAP);
                for (int o = 0; o < enc.length(); o += 64) pem.append(enc, o, Math.min(o + 64, enc.length())).append('\n');
                pem.append("-----END CERTIFICATE-----\n");
            }
        }
        if (pem.length() == 0) throw new IOException("No trusted certificates");
        File dest = new File(c.getCacheDir(), "android-trust.pem");
        File temp = new File(c.getCacheDir(), "android-trust-" + java.util.UUID.randomUUID() + ".tmp");
        try {
            try (FileOutputStream out = new FileOutputStream(temp)) {
                out.write(pem.toString().getBytes("US-ASCII"));
                out.getFD().sync();
            }
            if (!temp.renameTo(dest)) throw new IOException("Could not write trusted roots");
            return dest;
        } finally {
            //noinspection ResultOfMethodCallIgnored
            temp.delete();
        }
    }

    /**
     * This engine's SDLActivity does not start the native thread on its own (on Android 7+ it waits for
     * the activity to ask). Without this call the game never starts and the loading screen stays forever.
     */
    @Override
    protected void onStart()
    {
        super.onStart();
        if (mHasMultiWindow) resumeNativeThread();
    }

    @Override
    protected void onResume()
    {
        super.onResume();
        if (mHasMultiWindow && !mBrokenLibraries && mSDLThread == null) resumeNativeThread();
    }

    @Override
    protected String[] getLibraries()
    {
        if (mClassic) return new String[]{"SDL2", "SDL2_image", "SDL2_ttf", "SDL2_sound", "openal", "mkxp-z-legacy"};
        return super.getLibraries();
    }

    @Override
    protected String[] getArguments()
    {
        try {
            String trust = mTrust.get().getAbsolutePath();
            setenv("ESSENTIA_CA_FILE", trust);
            setenv("SSL_CERT_FILE", trust);
        } catch (Exception e) {
            Log.w(TAG, "Could not prepare trusted roots for the game");
        }
        return new String[]{};
    }

    // ------------------------------------------------------------ input & quick bar

    private TextView quickChip(String label, String desc, View.OnClickListener click)
    {
        TextView b = new TextView(this);
        b.setText(label);
        b.setTextSize(12);
        b.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        b.setGravity(Gravity.CENTER);
        b.setTextColor(mLook.ink);
        b.setBackground(mLook.box(Look.withAlpha(mLook.bg2, 0xB8), 12, mLook.line));
        b.setPadding(mLook.dp(9), mLook.dp(7), mLook.dp(9), mLook.dp(7));
        b.setFocusable(false);
        b.setContentDescription(desc);
        b.setOnClickListener(click);
        return b;
    }

    /** Compact top-right quick bar: Turbo, Auto Fire, Hide/Show touch controls, Keyboard and Quick Menu. */
    private void addQuickBar()
    {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setAlpha(mTouch ? 0.78f : 0.45f);

        int gap = mLook.dp(6);
        mSpeedBtn = quickChip("⚡1x", "Velocidad Turbo", v -> cycleSpeed());
        mAutoBtn = quickChip("∞", "Auto Fire", v -> toggleAutoFire());
        TextView kbBtn = quickChip("⌨", "Teclado", v -> toggleKeyboard());
        TextView menuBtn = quickChip("≡", "Menú rápido", v -> openQuickMenu());

        LinearLayout.LayoutParams lpChip = new LinearLayout.LayoutParams(-2, -2);
        lpChip.leftMargin = gap;
        bar.addView(mSpeedBtn, new LinearLayout.LayoutParams(-2, -2));
        bar.addView(mAutoBtn, lpChip);
        if (mTouch) {
            mEyeBtn = quickChip("👁", "Ocultar o mostrar controles", v -> toggleTouchVisibility());
            bar.addView(mEyeBtn, lpChip);
        }
        bar.addView(kbBtn, lpChip);
        bar.addView(menuBtn, lpChip);

        RelativeLayout.LayoutParams lp = new RelativeLayout.LayoutParams(-2, -2);
        lp.addRule(RelativeLayout.ALIGN_PARENT_TOP);
        lp.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);
        lp.topMargin = mLook.dp(10);
        lp.rightMargin = mLook.dp(10);
        mLayout.addView(bar, lp);
        mQuickBar = bar;
        refreshQuickBar();
    }

    private void refreshQuickBar()
    {
        if (mSpeedBtn != null) {
            mSpeedBtn.setText("⚡" + mSpeed + "x");
            mSpeedBtn.setTextColor(mSpeed > 1 ? mLook.onAccent : mLook.ink);
            mSpeedBtn.setBackground(mSpeed > 1
                ? mLook.box(mLook.accent, 12, mLook.accent)
                : mLook.box(Look.withAlpha(mLook.bg2, 0xB8), 12, mLook.line));
        }
        if (mAutoBtn != null) {
            boolean af = mGamepad.isAutoFire();
            mAutoBtn.setTextColor(af ? mLook.onAccent : mLook.ink);
            mAutoBtn.setBackground(af
                ? mLook.box(mLook.accent, 12, mLook.accent)
                : mLook.box(Look.withAlpha(mLook.bg2, 0xB8), 12, mLook.line));
        }
        if (mEyeBtn != null) {
            mEyeBtn.setAlpha(mPadManuallyHidden ? 0.55f : 1f);
        }
    }

    private void sendEngineCommand(String cmd)
    {
        if (mCmdFile == null) return;
        new Thread(() -> {
            try (FileWriter w = new FileWriter(mCmdFile, true)) {
                w.write(cmd + "\n");
            } catch (Exception e) {
                Log.w(TAG, "Could not send engine command: " + cmd, e);
            }
        }, "GahvoriaCmd").start();
    }

    private void cycleSpeed()
    {
        mSpeed = (mSpeed >= 4) ? 1 : (mSpeed + 1);
        sendEngineCommand("speed " + mSpeed);
        refreshQuickBar();
        notice(mSpeed == 1 ? "Velocidad normal (1x)" : "Turbo " + mSpeed + "x", mSpeed > 1 ? mLook.accent : mLook.ok);
    }

    private void toggleAutoFire()
    {
        boolean next = !mGamepad.isAutoFire();
        mGamepad.setAutoFire(next);
        refreshQuickBar();
        notice(next ? "Auto Fire activado" : "Auto Fire apagado", next ? mLook.accent : mLook.muted);
    }

    private void toggleTouchVisibility()
    {
        if (!mTouch) return;
        mPadManuallyHidden = !mPadManuallyHidden;
        if (mPadManuallyHidden) {
            mGamepad.hideView();
            mPadHidden = true;
            notice("Controles táctiles ocultos", mLook.muted);
        } else {
            mGamepad.showView();
            mPadHidden = false;
            notice("Controles táctiles visibles", mLook.ok);
        }
        refreshQuickBar();
    }

    private void takeScreenshot()
    {
        sendEngineCommand("shot");
        notice("Captura guardada en Screenshots.", mLook.ok);
    }

    private void openQuickMenu()
    {
        if (mQuickMenu != null && mQuickMenu.isShowing()) return;
        mQuickMenu = new QuickMenuDialog(this, mLook, mTitle, new QuickMenuDialog.Host()
        {
            @Override public int speed() { return mSpeed; }
            @Override public boolean autoFire() { return mGamepad.isAutoFire(); }
            @Override public boolean touchEnabled() { return mTouch; }
            @Override public boolean touchVisible() { return !mPadHidden; }
            @Override public void cycleSpeed() { GameActivity.this.cycleSpeed(); }
            @Override public void toggleAutoFire() { GameActivity.this.toggleAutoFire(); }
            @Override public void toggleTouchVisibility() { GameActivity.this.toggleTouchVisibility(); }
            @Override public void openKeyboard() { toggleKeyboard(); }
            @Override public void screenshot() { takeScreenshot(); }
            @Override public void exitGame() { askExit(); }
        });
        mQuickMenu.show();
    }

    private void handleControllerAction(String action, boolean down)
    {
        if (!down || action == null) return;
        sMain.post(() -> {
            switch (action) {
                case "turbo": cycleSpeed(); break;
                case "autofire": toggleAutoFire(); break;
                case "keyboard": toggleKeyboard(); break;
                case "toggle_touch": toggleTouchVisibility(); break;
                case "quick_menu": openQuickMenu(); break;
                case "screenshot": takeScreenshot(); break;
                default: break;
            }
        });
    }

    private TypingView mTyping;
    private boolean mTypingOpen;

    /** Gahvoria native (eventthread.cpp): puts typed text into mkxp-z's text buffer, read by Input.gets. */
    private static native void enqueueKeyboardText(byte[] utf8);

    private void toggleKeyboard()
    {
        android.view.inputmethod.InputMethodManager imm =
            (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        try {
            if (mTyping == null) {
                mTyping = new TypingView(this, text -> {
                    try { enqueueKeyboardText(TypingView.utf8(text)); } catch (Throwable t) { Log.w(TAG, "Typed text not delivered", t); }
                });
                mTyping.onClosed = this::closeKeyboard;
                mLayout.addView(mTyping, new RelativeLayout.LayoutParams(1, 1));
            }
            if (mTypingOpen && imeVisible()) { closeKeyboard(); return; }
            mTyping.requestFocus();
            imm.showSoftInput(mTyping, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
            mTypingOpen = true;
        } catch (Throwable t) {
            Log.w(TAG, "Keyboard button failed", t);
            notice("No pude abrir el teclado.", mLook.warn);
        }
    }

    /** Whether the phone's keyboard is on screen (Android 11+ knows it; before, the button's own memory is used). */
    private boolean imeVisible()
    {
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            android.view.WindowInsets in = getWindow().getDecorView().getRootWindowInsets();
            if (in != null) return in.isVisible(android.view.WindowInsets.Type.ime());
        }
        return mTypingOpen;
    }

    private void closeKeyboard()
    {
        mTypingOpen = false;
        try {
            android.view.inputmethod.InputMethodManager imm =
                (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (mTyping != null) imm.hideSoftInputFromWindow(mTyping.getWindowToken(), 0);
            if (mSurface != null) mSurface.requestFocus();   // the controls go back to the game
        } catch (Throwable t) {
            Log.w(TAG, "Closing the keyboard failed", t);
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent evt)
    {
        int code = evt.getKeyCode();
        if (sScreen != null && sScreen.handleKey(evt)) return true;
        if (code == KeyEvent.KEYCODE_BACK) {
            if (evt.getAction() == KeyEvent.ACTION_UP) openQuickMenu();
            return true;
        }
        boolean volume = code == KeyEvent.KEYCODE_VOLUME_UP || code == KeyEvent.KEYCODE_VOLUME_DOWN
            || code == KeyEvent.KEYCODE_VOLUME_MUTE || code == KeyEvent.KEYCODE_HEADSETHOOK;
        if (!volume && !mPadHidden) {
            // A physical controller or keyboard is in use: hide the touch controls.
            mGamepad.hideView();
            mPadHidden = true;
            if (mQuickBar != null) mQuickBar.animate().alpha(0.18f).setDuration(500).start();
        }
        if (mGamepad.processGamepadEvent(evt)) return true;
        return super.dispatchKeyEvent(evt);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent evt)
    {
        if (mPadHidden && mTouch && !mPadManuallyHidden) {
            mGamepad.showView();
            mPadHidden = false;
            if (mQuickBar != null) mQuickBar.animate().alpha(0.78f).setDuration(250).start();
        } else if (mQuickBar != null && mQuickBar.getAlpha() < 0.7f) {
            mQuickBar.animate().alpha(0.78f).setDuration(250).start();
        }
        return super.dispatchTouchEvent(evt);
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent evt)
    {
        mGamepad.processDPadEvent(evt);
        mGamepad.processStickEvent(evt);
        return super.dispatchGenericMotionEvent(evt);
    }

    private void askExit()
    {
        if (mExit != null && mExit.isShowing()) return;
        mExit = new GameDialog(this, mLook, "¿Salir del juego?", "Lo que no hayas guardado dentro del juego se pierde.",
            "Seguir jugando", "Salir", this::finish);
        mExit.show();
    }

    // ------------------------------------------------------------ notices, report and load times

    /** A short notice in the app's style (palette colors), over the game. */
    private void notice(String text, int color)
    {
        if (mLayout == null || sMain == null) return;
        sMain.post(() -> {
            TextView t = new TextView(this);
            t.setText(text);
            t.setTextColor(mLook.ink);
            t.setTextSize(13);
            t.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            t.setPadding(mLook.dp(14), mLook.dp(11), mLook.dp(18), mLook.dp(11));
            t.setBackground(mLook.box(Look.withAlpha(mLook.bg2, 0xF0), 18, mLook.line));
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(color);
            dot.setSize(mLook.dp(10), mLook.dp(10));
            t.setCompoundDrawablesWithIntrinsicBounds(dot, null, null, null);
            t.setCompoundDrawablePadding(mLook.dp(10));
            RelativeLayout.LayoutParams lp = new RelativeLayout.LayoutParams(-2, -2);
            lp.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
            lp.addRule(RelativeLayout.CENTER_HORIZONTAL);
            lp.bottomMargin = mLook.dp(28);
            t.setAlpha(0f);
            mLayout.addView(t, lp);
            t.animate().alpha(1f).setDuration(200).start();
            sMain.postDelayed(() -> t.animate().alpha(0f).setDuration(300).withEndAction(() -> mLayout.removeView(t)).start(), 3500);
        });
    }

    private void copyText(String text)
    {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Informe de Gahvoria", text));
    }

    private String buildDiagStatus()
    {
        boolean surfReady = mSurface != null && mSurface.mIsSurfaceReady;
        boolean threadUp = mSDLThread != null;
        StringBuilder sb = new StringBuilder();
        sb.append("SDL=").append(threadUp ? "activo" : "esperando")
            .append(" · sup=").append(surfReady ? "ok" : "no")
            .append(" · foco=").append(mHasFocus ? "ok" : "no")
            .append(" · motor=").append(mClassic ? "1.8" : "3.1");
        File err = new File(getFilesDir(), "last_error.txt");
        if (err.isFile() && err.length() > 0) {
            try (java.io.FileInputStream in = new java.io.FileInputStream(err)) {
                byte[] buf = new byte[220];
                int n = in.read(buf);
                if (n > 0) sb.append("\n").append(new String(buf, 0, n, "UTF-8").trim());
            } catch (Exception ignored) { }
        }
        return sb.toString();
    }

    private String buildReport(long[] t, long totalMs)
    {
        StringBuilder b = new StringBuilder();
        try {
            android.content.pm.PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            b.append("Gahvoria ").append(info.versionName).append(" (código ").append(info.versionCode).append(")\n");
        } catch (Exception ignored) { }
        b.append("Juego: ").append(mTitle).append('\n');
        b.append("Ruta: ").append(GAME_PATH).append('\n');
        b.append("Motor: ").append(mClassic ? "clásico" : "moderno").append('\n');
        b.append("Estado: ").append(buildDiagStatus()).append('\n');
        b.append("Android ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append("), ")
            .append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n');
        b.append("Pasos: leyendo archivos ").append(LoadingScreen.sec(t[0])).append(", preparando scripts ")
            .append(LoadingScreen.sec(t[1])).append(", abriendo ").append(LoadingScreen.sec(t[2])).append('\n');
        b.append("Tiempo: ").append(LoadingScreen.sec(totalMs)).append('\n');
        File err = new File(getFilesDir(), "last_error.txt");
        if (err.isFile()) {
            try (java.io.FileInputStream in = new java.io.FileInputStream(err)) {
                byte[] buf = new byte[3000];
                int n = in.read(buf);
                if (n > 0) b.append("\nError del juego:\n").append(new String(buf, 0, n, "UTF-8"));
            } catch (Exception ignored) { }
        }
        return b.toString();
    }

    /** One line per load, kept on the device only: when, version, game, engine and the three steps. Last 200 are kept. */
    private void saveLoadTimes(long[] t, long totalMs)
    {
        new Thread(() -> {
            try {
                File f = new File(getFilesDir(), "load_times.tsv");
                java.util.List<String> keep = new java.util.ArrayList<>();
                if (f.isFile()) {
                    try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(new java.io.FileInputStream(f), "UTF-8"))) {
                        String line;
                        while ((line = r.readLine()) != null) keep.add(line);
                    }
                }
                keep.add(System.currentTimeMillis() + "\t" + versionCode() + "\t" + mTitle.replace('\t', ' ').replace('\n', ' ')
                    + "\t" + (mClassic ? ENGINE_CLASSIC : ENGINE_MODERN) + "\t" + t[0] + "\t" + t[1] + "\t" + t[2] + "\t" + totalMs);
                while (keep.size() > 200) keep.remove(0);
                try (FileWriter w = new FileWriter(f, false)) {
                    for (String line : keep) w.write(line + "\n");
                }
            } catch (Exception e) {
                Log.w(TAG, "Could not save load times", e);
            }
        }, "GahvoriaLoadTimes").start();
    }

    @Override
    protected void onDestroy()
    {
        if (mTrust != null) mTrust.cancel(true);
        super.onDestroy();
        // Ruby cannot start again in the same process: end it together with the game.
        System.exit(0);
    }

    // ------------------------------------------------------------ called by the native engine

    @SuppressWarnings("unused")
    private static void onLoadPhase(String phase)
    {
        if (sMain == null) return;
        sMain.post(() -> { if (sScreen != null) sScreen.setPhase(phase); });
    }

    @SuppressWarnings("unused")
    private static void onGameReady()
    {
        if (sMain == null) return;
        sMain.post(() -> {
            if (sScreen != null) sScreen.finishLoading();
            sScreen = null;
        });
    }

    @SuppressWarnings("unused")
    private static void updateFPSText(int num)
    {
        if (sMain != null) sMain.post(() -> { if (sFps != null) sFps.setText(num + " FPS"); });
    }

    @SuppressWarnings("unused")
    private static void setFPSVisibility(boolean visible)
    {
        if (sMain != null) sMain.post(() -> { if (sFps != null) sFps.setVisibility(visible ? View.VISIBLE : View.GONE); });
    }

    @SuppressWarnings("unused")
    private static String getSystemLanguage()
    {
        return Locale.getDefault().toString();
    }

    @SuppressWarnings("unused")
    private static boolean hasVibrator()
    {
        return sVibrator != null && sVibrator.hasVibrator();
    }

    @SuppressWarnings("unused")
    private static void vibrate(int duration)
    {
        if (sVibrator == null) return;
        duration = Math.min(duration, 10000);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            sVibrator.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE));
        else
            sVibrator.vibrate(duration);
    }

    @SuppressWarnings("unused")
    private static void vibrateStop()
    {
        if (sVibrator != null) sVibrator.cancel();
    }

    @SuppressWarnings("unused")
    private static boolean inMultiWindow(Activity activity)
    {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && activity.isInMultiWindowMode();
    }
}
