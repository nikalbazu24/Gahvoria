package com.hatkid.mkxpz.gamepad;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.ViewGroup;
import android.view.LayoutInflater;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.animation.AlphaAnimation;
import android.widget.RelativeLayout;

import com.hatkid.mkxpz.R;
import com.hatkid.mkxpz.utils.ViewUtils;

public class Gamepad
{
    private GamepadConfig mGamepadConfig = null;
    private boolean mInvisible = false;

    private OnKeyDownListener mOnKeyDownListener = key -> {};
    private OnKeyUpListener mOnKeyUpListener = key -> {};

    public interface OnKeyDownListener
    {
        void onKeyDown(int key);
    }

    public interface OnKeyUpListener
    {
        void onKeyUp(int key);
    }

    public void setOnKeyDownListener(OnKeyDownListener onKeyDownListener)
    {
        mOnKeyDownListener = onKeyDownListener;
    }

    /** Essentia actions on controller buttons (turbo, Auto Fire, screenshot...). */
    public interface OnActionListener
    {
        void onAction(String action, boolean down);
    }

    private OnActionListener mOnActionListener = (a, d) -> {};

    /** Short vibration when touching the on-screen controls. */
    public static boolean sHaptics = true;

    public void setOnActionListener(OnActionListener l)
    {
        mOnActionListener = l;
    }

    public void setOnKeyUpListener(OnKeyUpListener onKeyUpListener)
    {
        mOnKeyUpListener = onKeyUpListener;
    }

    private RelativeLayout mGamepadLayout;
    private String mLayoutSpec = "";

    /** The player's arrangement ("piece,x,y,scale,hidden;..."): each piece moves by a fraction of the screen. */
    public void setLayout(String spec)
    {
        mLayoutSpec = spec == null ? "" : spec;
    }

    private void applyLayout()
    {
        if (mLayoutSpec.isEmpty() || mGamepadLayout == null) return;
        mGamepadLayout.post(() -> {
            float w = mGamepadLayout.getWidth();
            float h = mGamepadLayout.getHeight();
            if (w <= 0 || h <= 0) return;
            for (String part : mLayoutSpec.split(";")) {
                String[] f = part.split(",");
                if (f.length < 5) continue;
                int id;
                switch (f[0]) {
                    case "dpad": id = R.id.dpad; break;
                    case "l": id = R.id.buttons_misc_left_layout; break;
                    case "r": id = R.id.buttons_misc_right_layout; break;
                    case "act": id = R.id.buttons_action_layout; break;
                    case "bar": id = R.id.buttons_mod_layout; break;
                    default: continue;
                }
                android.view.View v = mGamepadLayout.findViewById(id);
                if (v == null) continue;
                try {
                    float x = Float.parseFloat(f[1]), y = Float.parseFloat(f[2]), sc = Float.parseFloat(f[3]);
                    if (Float.isNaN(x) || Float.isNaN(y) || Float.isNaN(sc)) continue;
                    v.setTranslationX(x * w);
                    v.setTranslationY(y * h);
                    v.setPivotX(v.getWidth() / 2f);
                    v.setPivotY(v.getHeight() / 2f);
                    v.setScaleX(sc);
                    v.setScaleY(sc);
                    v.setVisibility("1".equals(f[4]) ? android.view.View.GONE : android.view.View.VISIBLE);
                } catch (NumberFormatException ignored) { }
            }
        });
    }

    // Gamepad buttons
    private GamepadButton gpadBtnA;
    private GamepadButton gpadBtnB;
    private GamepadButton gpadBtnC;
    private GamepadButton gpadBtnX;
    private GamepadButton gpadBtnY;
    private GamepadButton gpadBtnZ;
    private GamepadButton gpadBtnL;
    private GamepadButton gpadBtnR;
    private GamepadButton gpadBtnCTRL;
    private GamepadButton gpadBtnALT;
    private GamepadButton gpadBtnSHIFT;

    public void init(GamepadConfig gpadConfig, boolean invisible)
    {
        mGamepadConfig = gpadConfig;
        mInvisible = invisible;
    }

    @SuppressLint("ClickableViewAccessibility")
    public void attachTo(Context context, ViewGroup viewGroup)
    {
        // Setup layout of in-screen gamepad
        LayoutInflater inflater = (LayoutInflater) context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        ViewGroup layout = (ViewGroup) inflater.inflate(R.layout.gamepad_layout, viewGroup);
        mGamepadLayout = layout.findViewById(R.id.gamepad_layout);

        if (mInvisible) {
            mGamepadLayout.setAlpha(0);
        }

        // Setup D-Pad and buttons
        GamepadDPad gpadDPad = layout.findViewById(R.id.dpad);
        gpadBtnA = layout.findViewById(R.id.button_A);
        gpadBtnB = layout.findViewById(R.id.button_B);
        gpadBtnC = layout.findViewById(R.id.button_C);
        gpadBtnX = layout.findViewById(R.id.button_X);
        gpadBtnY = layout.findViewById(R.id.button_Y);
        gpadBtnZ = layout.findViewById(R.id.button_Z);
        gpadBtnL = layout.findViewById(R.id.button_L);
        gpadBtnR = layout.findViewById(R.id.button_R);
        gpadBtnCTRL = layout.findViewById(R.id.button_CTRL);
        gpadBtnALT = layout.findViewById(R.id.button_ALT);
        gpadBtnSHIFT = layout.findViewById(R.id.button_SHIFT);

        // Setup in-screen gamepad listeners
        mGamepadLayout.setOnTouchListener((view, motionEvent) -> false);
        gpadDPad.setOnKeyDownListener(key -> mOnKeyDownListener.onKeyDown(key));
        gpadDPad.setOnKeyUpListener(key -> mOnKeyUpListener.onKeyUp(key));

        // Configure gamepad
        gpadDPad.isDiagonal = mGamepadConfig.diagonalMovement;

        // Setup buttons for gamepad
        initGamepadButtons();

        // Apply scale and opacity from gamepad config
        ViewUtils.resize(mGamepadLayout, mGamepadConfig.scale);
        ViewUtils.changeOpacity(mGamepadLayout, mGamepadConfig.opacity);
        applyLayout();
    }

    private final ControllerMapper mMapper = new ControllerMapper();
    private final android.os.Handler mAutoHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private boolean mAutoFire = false;
    private final java.util.Map<Integer, Runnable> mAutoTasks = new java.util.HashMap<>();
    private final ControllerMapper.Sink mSink = new ControllerMapper.Sink()
    {
        @Override public void onKeyDown(int keycode) { emitKeyDown(keycode); }
        @Override public void onKeyUp(int keycode) { emitKeyUp(keycode); }
        @Override public void onAction(String action, boolean down) { mOnActionListener.onAction(action, down); }
    };

    /** Loads a custom controller remapping + combo specification (from core/ControllerMap). */
    public void setControllerSpec(String spec)
    {
        mMapper.loadSpec(spec);
    }

    /** Enables or disables Auto Fire (rapidly repeats held action buttons). */
    public void setAutoFire(boolean on)
    {
        if (mAutoFire == on) return;
        mAutoFire = on;
        if (!on) stopAllAutoFire();
    }

    public boolean isAutoFire()
    {
        return mAutoFire;
    }

    private boolean isRepeatableKey(int keycode)
    {
        return keycode != KeyEvent.KEYCODE_DPAD_UP
            && keycode != KeyEvent.KEYCODE_DPAD_DOWN
            && keycode != KeyEvent.KEYCODE_DPAD_LEFT
            && keycode != KeyEvent.KEYCODE_DPAD_RIGHT;
    }

    private void emitKeyDown(int keycode)
    {
        mOnKeyDownListener.onKeyDown(keycode);
        if (mAutoFire && isRepeatableKey(keycode) && !mAutoTasks.containsKey(keycode)) {
            final boolean[] down = {true};
            Runnable pulse = new Runnable()
            {
                @Override
                public void run()
                {
                    if (!mAutoFire || !mAutoTasks.containsKey(keycode)) return;
                    if (down[0]) {
                        mOnKeyUpListener.onKeyUp(keycode);
                        down[0] = false;
                        mAutoHandler.postDelayed(this, 42);
                    } else {
                        mOnKeyDownListener.onKeyDown(keycode);
                        down[0] = true;
                        mAutoHandler.postDelayed(this, 42);
                    }
                }
            };
            mAutoTasks.put(keycode, pulse);
            mAutoHandler.postDelayed(pulse, 84);
        }
    }

    private void emitKeyUp(int keycode)
    {
        Runnable task = mAutoTasks.remove(keycode);
        if (task != null) mAutoHandler.removeCallbacks(task);
        mOnKeyUpListener.onKeyUp(keycode);
    }

    public void stopAllAutoFire()
    {
        for (Runnable r : mAutoTasks.values()) mAutoHandler.removeCallbacks(r);
        mAutoTasks.clear();
    }

    private void setGamepadButtonKey(GamepadButton gpadBtn, Integer keycode, String label)
    {
        if (gpadBtn == null) return;

        // Set gamepad button
        gpadBtn.setForegroundText(label);
        gpadBtn.setKey(keycode);
        gpadBtn.setOnKeyDownListener(this::emitKeyDown);
        gpadBtn.setOnKeyUpListener(this::emitKeyUp);
    }

    /** Essentia: remove the on-screen controls completely ("never" mode). */
    public void detach()
    {
        if (mGamepadLayout != null) {
            mGamepadLayout.clearAnimation();
            mGamepadLayout.setVisibility(android.view.View.GONE);
        }
    }

    public void showView()
    {
        if (mGamepadLayout != null) {
            mGamepadLayout.setVisibility(android.view.View.VISIBLE);
            if (mGamepadLayout.getAlpha() == 0)
                mGamepadLayout.setAlpha(1);

            AlphaAnimation anim = new AlphaAnimation(0.0f, 1.0f);
            anim.setDuration(250);
            anim.setFillAfter(true);
            mGamepadLayout.startAnimation(anim);
        }
    }

    public void hideView()
    {
        if (mGamepadLayout != null) {
            AlphaAnimation anim = new AlphaAnimation(1.0f, 0.0f);
            anim.setDuration(500);
            anim.setFillAfter(true);
            mGamepadLayout.startAnimation(anim);
        }
    }

    private void initGamepadButtons()
    {
        GamepadConfig c = mGamepadConfig;
        setGamepadButtonKey(gpadBtnA, c.keycodeA, c.labelA);
        setGamepadButtonKey(gpadBtnB, c.keycodeB, c.labelB);
        setGamepadButtonKey(gpadBtnC, c.keycodeC, c.labelC);
        setGamepadButtonKey(gpadBtnX, c.keycodeX, c.labelX);
        setGamepadButtonKey(gpadBtnY, c.keycodeY, c.labelY);
        setGamepadButtonKey(gpadBtnZ, c.keycodeZ, c.labelZ);
        setGamepadButtonKey(gpadBtnL, c.keycodeL, c.labelL);
        setGamepadButtonKey(gpadBtnR, c.keycodeR, c.labelR);
        setGamepadButtonKey(gpadBtnCTRL, c.keycodeCTRL, c.labelCTRL);
        setGamepadButtonKey(gpadBtnALT, c.keycodeALT, c.labelALT);
        setGamepadButtonKey(gpadBtnSHIFT, c.keycodeSHIFT, c.labelSHIFT);
    }

    /**
     * Physical controller buttons -> keyboard keys or Gahvoria actions (via ControllerMapper).
     * Default mapping kept compatible when no custom profile is loaded.
     */
    public static int mapControllerKey(int keycode)
    {
        switch (keycode) {
            case KeyEvent.KEYCODE_BUTTON_A:      return KeyEvent.KEYCODE_ENTER;
            case KeyEvent.KEYCODE_BUTTON_B:      return KeyEvent.KEYCODE_ESCAPE;
            case KeyEvent.KEYCODE_BUTTON_X:      return KeyEvent.KEYCODE_SHIFT_LEFT;
            case KeyEvent.KEYCODE_BUTTON_Y:      return KeyEvent.KEYCODE_A;
            case KeyEvent.KEYCODE_BUTTON_L1:     return KeyEvent.KEYCODE_Q;
            case KeyEvent.KEYCODE_BUTTON_R1:     return KeyEvent.KEYCODE_W;
            case KeyEvent.KEYCODE_BUTTON_L2:     return KeyEvent.KEYCODE_S;
            case KeyEvent.KEYCODE_BUTTON_R2:     return KeyEvent.KEYCODE_D;
            case KeyEvent.KEYCODE_BUTTON_THUMBL: return KeyEvent.KEYCODE_S;
            case KeyEvent.KEYCODE_BUTTON_THUMBR: return KeyEvent.KEYCODE_D;
            case KeyEvent.KEYCODE_BUTTON_START:  return KeyEvent.KEYCODE_ESCAPE;
            case KeyEvent.KEYCODE_BUTTON_SELECT: return -1;
            case KeyEvent.KEYCODE_BUTTON_MODE:   return -1;
            case KeyEvent.KEYCODE_BUTTON_C:      return KeyEvent.KEYCODE_C;
            case KeyEvent.KEYCODE_BUTTON_Z:      return KeyEvent.KEYCODE_D;
            default:                             return keycode;
        }
    }

    public boolean processGamepadEvent(KeyEvent evt)
    {
        InputDevice device = evt.getDevice();

        if (device == null)
            return false;

        int sources = device.getSources();

        if (
            ((sources & InputDevice.SOURCE_GAMEPAD) != InputDevice.SOURCE_GAMEPAD) &&
            ((sources & InputDevice.SOURCE_DPAD) != InputDevice.SOURCE_DPAD) &&
            !KeyEvent.isGamepadButton(evt.getKeyCode())
        )
            return false;

        int rawCode = evt.getKeyCode();
        if (mMapper.handlesButton(rawCode)) {
            if (evt.getRepeatCount() > 0) return true;
            if (evt.getAction() == KeyEvent.ACTION_DOWN) return mMapper.dispatch(rawCode, true, mSink);
            if (evt.getAction() == KeyEvent.ACTION_UP) return mMapper.dispatch(rawCode, false, mSink);
            return true;
        }

        if (evt.getRepeatCount() > 0)
            return true;

        switch (evt.getAction())
        {
            case KeyEvent.ACTION_DOWN:
                emitKeyDown(rawCode);
                break;

            case KeyEvent.ACTION_UP:
                emitKeyUp(rawCode);
                break;
        }

        return true;
    }

    // Analog stick -> arrow keys, and analog L2/R2 triggers -> mapped controller buttons (AYN Thor & Bluetooth pads)
    private static final float STICK_THRESHOLD = 0.5f;
    private static final float TRIGGER_THRESHOLD = 0.45f;
    private int mStickX = 0; // -1 left, 0 center, 1 right
    private int mStickY = 0; // -1 up, 0 center, 1 down
    private boolean mTrigL = false;
    private boolean mTrigR = false;

    private void updateStickAxis(int oldDir, int newDir, int negKey, int posKey)
    {
        if (oldDir == newDir) return;
        if (oldDir < 0) mOnKeyUpListener.onKeyUp(negKey);
        if (oldDir > 0) mOnKeyUpListener.onKeyUp(posKey);
        if (newDir < 0) mOnKeyDownListener.onKeyDown(negKey);
        if (newDir > 0) mOnKeyDownListener.onKeyDown(posKey);
    }

    public boolean processStickEvent(MotionEvent evt)
    {
        if ((evt.getSource() & InputDevice.SOURCE_JOYSTICK) != InputDevice.SOURCE_JOYSTICK
            || evt.getAction() != MotionEvent.ACTION_MOVE)
            return false;

        float x = evt.getAxisValue(MotionEvent.AXIS_X);
        float y = evt.getAxisValue(MotionEvent.AXIS_Y);

        int newX = x <= -STICK_THRESHOLD ? -1 : (x >= STICK_THRESHOLD ? 1 : 0);
        int newY = y <= -STICK_THRESHOLD ? -1 : (y >= STICK_THRESHOLD ? 1 : 0);

        updateStickAxis(mStickX, newX, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT);
        updateStickAxis(mStickY, newY, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN);
        mStickX = newX;
        mStickY = newY;

        float lTrig = Math.max(evt.getAxisValue(MotionEvent.AXIS_LTRIGGER), evt.getAxisValue(MotionEvent.AXIS_BRAKE));
        float rTrig = Math.max(evt.getAxisValue(MotionEvent.AXIS_RTRIGGER), evt.getAxisValue(MotionEvent.AXIS_GAS));
        boolean nextL = lTrig >= TRIGGER_THRESHOLD;
        boolean nextR = rTrig >= TRIGGER_THRESHOLD;
        if (nextL != mTrigL) {
            mTrigL = nextL;
            mMapper.dispatch(KeyEvent.KEYCODE_BUTTON_L2, nextL, mSink);
        }
        if (nextR != mTrigR) {
            mTrigR = nextR;
            mMapper.dispatch(KeyEvent.KEYCODE_BUTTON_R2, nextR, mSink);
        }

        return true;
    }

    // D-pad reported as hat axes (Essentia: track state, MOVE events carry the changes)
    private int mHatX = 0;
    private int mHatY = 0;

    public boolean processDPadEvent(MotionEvent evt)
    {
        InputDevice device = evt.getDevice();

        if (device == null)
            return false;

        int sources = device.getSources();

        if (((sources & InputDevice.SOURCE_DPAD) != InputDevice.SOURCE_DPAD)
            && ((sources & InputDevice.SOURCE_JOYSTICK) != InputDevice.SOURCE_JOYSTICK))
            return false;

        float xAxis = evt.getAxisValue(MotionEvent.AXIS_HAT_X);
        float yAxis = evt.getAxisValue(MotionEvent.AXIS_HAT_Y);

        int newX = xAxis <= -0.5f ? -1 : (xAxis >= 0.5f ? 1 : 0);
        int newY = yAxis <= -0.5f ? -1 : (yAxis >= 0.5f ? 1 : 0);

        if (newX == mHatX && newY == mHatY)
            return false;

        updateStickAxis(mHatX, newX, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT);
        updateStickAxis(mHatY, newY, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN);
        mHatX = newX;
        mHatY = newY;

        return true;
    }
}