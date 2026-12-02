package cn.crossdesk.mobile;

/** Opt-in conversion of Huawei's UNKNOWN touchscreen wheel sequences.
 * Coordinates and the system scroll factor are Android view pixels, not dp.
 * No Android dependencies: the recorded event shapes can be tested on CI.
 */
final class HuaweiWheelGesture {
    static final int PASS = Integer.MIN_VALUE;
    static final int START = Integer.MIN_VALUE + 1;
    static final int REPLAY = Integer.MIN_VALUE + 2;
    private final float pixelsPerNotch;
    private boolean anchored, active, scrolled;
    private float anchorX, anchorY, startX, lastY, remainder;
    private int device, pointer;

    HuaweiWheelGesture(float pixelsPerNotch) {
        if (!Float.isFinite(pixelsPerNotch) || pixelsPerNotch <= 0)
            throw new IllegalArgumentException("Scroll factor must be positive");
        this.pixelsPerNotch = pixelsPerNotch;
    }

    void mousePosition(float x, float y, int buttons) {
        anchored = buttons == 0 && Float.isFinite(x) && Float.isFinite(y);
        anchorX = x;
        anchorY = y;
    }

    void reset() { anchored = active = scrolled = false; remainder = 0; }

    /** PASS forwards the original; START retains its down; REPLAY forwards that
     * retained down before the current event. Other results consume, with signed
     * vertical wheel ticks (zero means consume without sending anything).
     */
    int handle(int action, int deviceId, int pointerId, int count, boolean candidate,
               float x, float y) {
        if (active) {
            if (action == 3) { // ACTION_CANCEL never completes a click or notch.
                reset();
                return 0;
            }
            if (!candidate || count != 1 || deviceId != device || pointerId != pointer
                    || !Float.isFinite(x) || !Float.isFinite(y)
                    || action == 0) {
                boolean replay = !scrolled;
                reset();
                return replay ? REPLAY : PASS;
            }
            if (action == 1) { // ACTION_UP: don't invent ticks for a tap/short gesture.
                boolean wasScroll = scrolled;
                active = scrolled = false;
                remainder = 0;
                return wasScroll ? 0 : REPLAY;
            }
            if (action != 2) return 0; // ACTION_MOVE
            if (Math.abs(x - startX) > 1) {
                if (scrolled) {
                    // A recognized wheel must never replay its down as a drag.
                    lastY = y;
                    return 0;
                }
                reset();
                return REPLAY;
            }
            remainder += y - lastY;
            lastY = y;
            float notches = remainder / pixelsPerNotch;
            int ticks = (int) (notches + Math.signum(notches) * .000001f);
            remainder -= ticks * pixelsPerNotch;
            scrolled |= ticks != 0;
            return ticks;
        }
        if (action == 0) {
            if (candidate && count == 1 && anchored && Float.isFinite(x) && Float.isFinite(y)
                    && Math.abs(x - anchorX) <= 1 && Math.abs(y - anchorY) <= 1) {
                active = true;
                scrolled = false;
                device = deviceId;
                pointer = pointerId;
                startX = x;
                lastY = y;
                remainder = 0;
                return START;
            }
            anchored = false;
        }
        return PASS;
    }
}
