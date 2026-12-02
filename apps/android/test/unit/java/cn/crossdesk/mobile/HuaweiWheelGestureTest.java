package cn.crossdesk.mobile;

import org.junit.Test;
import static org.junit.Assert.*;

public class HuaweiWheelGestureTest {
    private HuaweiWheelGesture anchored(float factor) {
        HuaweiWheelGesture wheel = new HuaweiWheelGesture(factor);
        wheel.mousePosition(400, 600, 0);
        return wheel;
    }
    private int event(HuaweiWheelGesture wheel, int action, float y) {
        return wheel.handle(action, 12, 0, 1, true, 400, y);
    }

    @Test public void recordedHalfStepsBecomeOneNotchInBothDirectionsAtDifferentDensities() {
        for (float density : new float[] {1, 2, 2.25f, 3.5f}) {
            for (int direction : new int[] {-1, 1}) {
                float factor = 64 * density;
                HuaweiWheelGesture wheel = anchored(factor);
                assertEquals(HuaweiWheelGesture.START, event(wheel, 0, 600));
                assertEquals(0, event(wheel, 2, 600 + factor / 2 * direction));
                assertEquals(direction, event(wheel, 2, 600 + factor * direction));
                assertEquals(0, event(wheel, 2, 600 + factor * direction));
                assertEquals(3 * direction, event(wheel, 2, 600 + 4 * factor * direction));
                assertEquals(0, event(wheel, 1, 600 + 4 * factor * direction));
                // A stationary mouse anchor remains valid across successive notches.
                assertEquals(HuaweiWheelGesture.START, event(wheel, 0, 600));
            }
        }
    }

    @Test public void fingerAndRealMouseEventsPassThroughEvenAtTheMouseAnchor() {
        for (boolean candidate : new boolean[] {false, true}) {
            HuaweiWheelGesture wheel = anchored(144);
            int result = wheel.handle(0, 12, 0, 1, candidate, 400, 600);
            assertEquals(candidate ? HuaweiWheelGesture.START : HuaweiWheelGesture.PASS, result);
        }
        HuaweiWheelGesture wheel = new HuaweiWheelGesture(144);
        assertEquals(HuaweiWheelGesture.PASS, event(wheel, 0, 600));
        wheel.mousePosition(400, 600, 1);
        assertEquals(HuaweiWheelGesture.PASS, event(wheel, 0, 600));
        wheel.mousePosition(400, 600, 0);
        assertEquals(HuaweiWheelGesture.PASS, event(wheel, 0, 620));
    }

    @Test public void tentativeTapAndRejectedHorizontalGestureReplayTheirOriginalDown() {
        HuaweiWheelGesture wheel = anchored(144);
        assertEquals(HuaweiWheelGesture.START, event(wheel, 0, 600));
        assertEquals(HuaweiWheelGesture.REPLAY, event(wheel, 1, 600));
        wheel.mousePosition(400, 600, 0);
        assertEquals(HuaweiWheelGesture.START, event(wheel, 0, 600));
        assertEquals(0, event(wheel, 2, 610));
        assertEquals(HuaweiWheelGesture.REPLAY, wheel.handle(2, 12, 0, 1, true, 420, 620));
        assertEquals(HuaweiWheelGesture.PASS, event(wheel, 1, 620));
    }

    @Test public void multitouchAndDeviceChangesRejectThePendingWheel() {
        HuaweiWheelGesture wheel = anchored(144);
        event(wheel, 0, 600);
        assertEquals(HuaweiWheelGesture.REPLAY, wheel.handle(5, 12, 0, 2, true, 400, 600));
        wheel.mousePosition(400, 600, 0);
        event(wheel, 0, 600);
        assertEquals(HuaweiWheelGesture.REPLAY, wheel.handle(2, 13, 0, 1, true, 400, 744));
        wheel.mousePosition(400, 600, 0);
        event(wheel, 0, 600);
        assertEquals(HuaweiWheelGesture.REPLAY, wheel.handle(2, 12, 1, 1, true, 400, 744));
    }

    @Test public void cancellationAndResetNeverInventAClickOrAnExtraNotch() {
        HuaweiWheelGesture wheel = anchored(144);
        event(wheel, 0, 600);
        assertEquals(0, event(wheel, 2, 672));
        assertEquals(0, event(wheel, 3, 672));
        assertEquals(HuaweiWheelGesture.PASS, event(wheel, 2, 744));
        wheel.mousePosition(400, 600, 0);
        event(wheel, 0, 600);
        wheel.reset();
        assertEquals(HuaweiWheelGesture.PASS, event(wheel, 0, 600));
    }

    @Test public void aRecognizedScrollNeverReplaysAsADragWhenItsShapeChanges() {
        HuaweiWheelGesture wheel = anchored(144);
        event(wheel, 0, 600);
        assertEquals(1, event(wheel, 2, 744));
        assertEquals(0, wheel.handle(2, 12, 0, 1, true, 430, 744));
        assertEquals(0, event(wheel, 1, 744));
        wheel.mousePosition(400, 600, 0);
        event(wheel, 0, 600);
        assertEquals(1, event(wheel, 2, 744));
        assertEquals(HuaweiWheelGesture.PASS, wheel.handle(0, 15, 0, 1, false, 300, 300));
    }
}
