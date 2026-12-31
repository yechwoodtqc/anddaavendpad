package com.saraandshmuel.anddaaven;

import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.preference.PreferenceManager;
import android.app.Instrumentation;
import android.view.KeyEvent;
import android.view.InputDevice;
import android.view.View;
import android.app.UiAutomation;
import android.os.SystemClock;
import android.widget.ScrollView;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.rule.ActivityTestRule;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Hardware-key regression coverage for the LG Exalt's non-touch D-pad flow. */
@RunWith(AndroidJUnit4.class)
public class MainMenuDpadTest {
    @Rule
    public ActivityTestRule<AndDaavenSplash> activityRule =
            new ActivityTestRule<AndDaavenSplash>(AndDaavenSplash.class, false, true) {
                @Override
                protected void beforeActivityLaunched() {
                    Context target = InstrumentationRegistry.getInstrumentation().getTargetContext();
                    try {
                        PackageInfo info = target.getPackageManager()
                                .getPackageInfo(target.getPackageName(), 0);
                        // Keep the first-run changelog from covering the navigation fixture.
                        PreferenceManager.getDefaultSharedPreferences(target).edit()
                                .putInt("LastRunVersion", info.versionCode).commit();
                    } catch (Exception e) {
                        throw new AssertionError("Unable to prepare the D-pad test fixture", e);
                    }
                    super.beforeActivityLaunched();
                }
            };

    private AndDaavenSplash activity() {
        return activityRule.getActivity();
    }

    private void pressDpad(final int keyCode) {
        Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        UiAutomation automation = instrumentation.getUiAutomation();
        long downTime = SystemClock.uptimeMillis();
        KeyEvent down = new KeyEvent(downTime, downTime,
                KeyEvent.ACTION_DOWN, keyCode, 0);
        KeyEvent up = new KeyEvent(downTime, SystemClock.uptimeMillis(),
                KeyEvent.ACTION_UP, keyCode, 0);
        // Model the physical LG Exalt D-pad, not an un-sourced virtual key.
        down.setSource(InputDevice.SOURCE_DPAD);
        up.setSource(InputDevice.SOURCE_DPAD);
        assertTrue("Instrumentation must inject the D-pad down event",
                automation.injectInputEvent(down, true));
        assertTrue("Instrumentation must inject the D-pad up event",
                automation.injectInputEvent(up, true));
        instrumentation.waitForIdleSync();
    }

 
    private void waitForPrayerFocus(int viewId) throws Exception {
        long deadline = SystemClock.uptimeMillis() + 3000;
        while (SystemClock.uptimeMillis() < deadline) {
            final boolean[] focused = new boolean[1];
            InstrumentationRegistry.getInstrumentation().runOnMainSync(new Runnable() {
                @Override public void run() {
                    View target = activity().findViewById(viewId);
                    focused[0] = target != null && target.hasFocus();
                }
            });
            if (focused[0]) return;
            Thread.sleep(50);
        }
        assertFocused(viewId);
    }

    private void assertTopMenuFocused() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(new Runnable() {
            @Override public void run() {
                View focused = activity().getCurrentFocus();
                assertNotNull("Up from the first prayer must reach a top control", focused);
                int id = focused.getId();
                boolean top = id == R.id.MainHeader || id == R.id.Settings
                        || id == R.id.About || id == R.id.NightModeButton
                        || id == R.id.FeedbackButton || id == R.id.ChangelogButton
                        || id == android.R.id.home;
                assertTrue("Expected toolbar/header focus, got view id " + id, top);
            }
        });
    }

    private void assertFocused(final int viewId) {
        final boolean[] focused = new boolean[1];
        InstrumentationRegistry.getInstrumentation().runOnMainSync(new Runnable() {
            @Override public void run() {
                View view = activity().findViewById(viewId);
                assertNotNull("Expected navigation target to exist", view);
                focused[0] = view.hasFocus();
            }
        });
        final int[] actual = new int[1];
        InstrumentationRegistry.getInstrumentation().runOnMainSync(new Runnable() {
            @Override public void run() {
                View current = activity().getCurrentFocus();
                actual[0] = current == null ? View.NO_ID : current.getId();
            }
        });
        assertTrue("Expected view id " + viewId + " to own D-pad focus; actual="
                + actual[0], focused[0]);
    }

    @Test
    public void upFromFirstPrayerMovesToHeaderAndDownReturnsToFirstPrayer() throws Exception {
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        waitForPrayerFocus(R.id.ShacharitButton);
        assertFocused(R.id.ShacharitButton);

        pressDpad(KeyEvent.KEYCODE_DPAD_UP);
        assertTopMenuFocused();

        pressDpad(KeyEvent.KEYCODE_DPAD_DOWN);
        assertFocused(R.id.ShacharitButton);
    }

    @Test
    public void downVisitsEveryVisibleMainMenuPrayerWithoutFocusDeadEnds() throws Exception {
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        waitForPrayerFocus(R.id.ShacharitButton);
        int[] visiblePrayerIds = {
            R.id.ShacharitButton,
            R.id.MinchaButton,
            R.id.MaarivButton,
            R.id.BerachotButton,
            R.id.KiddushLevanaButton,
            R.id.ChanukkaButton,
            R.id.EstherButton
        };

        for (int i = 0; i < visiblePrayerIds.length; i++) {
            assertFocused(visiblePrayerIds[i]);
            if (i + 1 < visiblePrayerIds.length) {
                pressDpad(KeyEvent.KEYCODE_DPAD_DOWN);
            }
        }

        // Down at the final row must remain on a valid row, not lose focus.
        pressDpad(KeyEvent.KEYCODE_DPAD_DOWN);
        assertFocused(R.id.EstherButton);

        // Up must walk back through the menu to the first prayer.
        for (int i = visiblePrayerIds.length - 2; i >= 0; i--) {
            pressDpad(KeyEvent.KEYCODE_DPAD_UP);
            assertFocused(visiblePrayerIds[i]);
        }
    }

    @Test
    public void hiddenFastDayPrayerNeverBecomesTheFocusedTarget() throws Exception {
        waitForPrayerFocus(R.id.ShacharitButton);
        InstrumentationRegistry.getInstrumentation().runOnMainSync(new Runnable() {
            @Override public void run() {
                View fastDay = activity().findViewById(R.id.MinchaFastDayButton);
                assertNotNull(fastDay);
                assertEquals(View.GONE, fastDay.getVisibility());
            }
        });

        pressDpad(KeyEvent.KEYCODE_DPAD_DOWN);
        assertFocused(R.id.MinchaButton);
        pressDpad(KeyEvent.KEYCODE_DPAD_DOWN);
        assertFocused(R.id.MaarivButton);
    }

    @Test
    public void dpadNavigationKeepsPrayerListScrollViewAvailable() throws Exception {
        waitForPrayerFocus(R.id.ShacharitButton);
        final ScrollView[] scroll = new ScrollView[1];
        InstrumentationRegistry.getInstrumentation().runOnMainSync(new Runnable() {
            @Override public void run() {
                scroll[0] = (ScrollView) activity().findViewById(R.id.MainScreenScrollView);
                assertNotNull(scroll[0]);
                assertTrue(scroll[0].isEnabled());
            }
        });

        int[] visiblePrayerIds = {
            R.id.ShacharitButton, R.id.MinchaButton, R.id.MaarivButton,
            R.id.BerachotButton, R.id.KiddushLevanaButton,
            R.id.ChanukkaButton, R.id.EstherButton
        };
        for (int i = 1; i < visiblePrayerIds.length; i++) {
            pressDpad(KeyEvent.KEYCODE_DPAD_DOWN);
            assertFocused(visiblePrayerIds[i]);
        }
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(new Runnable() {
            @Override public void run() {
                assertTrue("The last menu row should be within the scrollable content",
                        scroll[0].getChildAt(0).getHeight() >= scroll[0].getHeight()
                                || scroll[0].getScrollY() > 0);
            }
        });
    }

    @Test
    public void prayerScreenDpadPagesDownAndReturnsExactlyToTop() throws Exception {
        final Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        final Instrumentation.ActivityMonitor monitor =
                instrumentation.addMonitor(AndDaavenTefillaIcs.class.getName(), null, false);

        instrumentation.runOnMainSync(new Runnable() {
            @Override public void run() {
                View firstPrayer = activity().findViewById(R.id.ShacharitButton);
                assertNotNull(firstPrayer);
                firstPrayer.performClick();
            }
        });

        final Activity launched = instrumentation.waitForMonitorWithTimeout(monitor, 10000);
        assertNotNull("Opening Shacharis must launch the prayer reader", launched);
        instrumentation.waitForIdleSync();
        Thread.sleep(500); // allow the reader's short loading handoff to finish
        instrumentation.waitForIdleSync();

        final ScrollView[] readerScroll = new ScrollView[1];
        instrumentation.runOnMainSync(new Runnable() {
            @Override public void run() {
                readerScroll[0] = (ScrollView) launched.findViewById(R.id.DaavenScroll);
                assertNotNull("Prayer reader must expose its scroll container", readerScroll[0]);
            }
        });

        // Wait for the delayed prayer loader and TextView layout, not an arbitrary sleep.
        final int[] scrollRange = new int[1];
        long layoutDeadline = SystemClock.uptimeMillis() + 10000;
        do {
            instrumentation.runOnMainSync(new Runnable() {
                @Override public void run() {
                    View text = readerScroll[0].getChildAt(0);
                    scrollRange[0] = text == null ? 0
                            : text.getHeight() - readerScroll[0].getHeight();
                }
            });
            if (scrollRange[0] > 0) break;
            Thread.sleep(100);
        } while (SystemClock.uptimeMillis() < layoutDeadline);
        assertTrue("Prayer text must finish loading into a scrollable layout; range="
                + scrollRange[0], scrollRange[0] > 0);

        for (int i = 0; i < 5; i++) pressDpad(KeyEvent.KEYCODE_DPAD_DOWN);
        instrumentation.runOnMainSync(new Runnable() {
            @Override public void run() {
                assertTrue("D-pad Down must advance through the prayer text; range="
                                + scrollRange[0] + ", y=" + readerScroll[0].getScrollY(),
                        readerScroll[0].getScrollY() > 0);
            }
        });

        for (int i = 0; i < 10; i++) pressDpad(KeyEvent.KEYCODE_DPAD_UP);
        instrumentation.runOnMainSync(new Runnable() {
            @Override public void run() {
                assertEquals("Repeated D-pad Up must reliably reach the first line",
                        0, readerScroll[0].getScrollY());
            }
        });
        instrumentation.removeMonitor(monitor);
    }

    @Test
    public void mainMenuPrayerLabelsAreHebrewOnlyAndHaveNoIcons() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(new Runnable() {
            @Override public void run() {
                int[] ids = { R.id.ShacharitButton, R.id.MinchaButton, R.id.MaarivButton,
                        R.id.BerachotButton, R.id.KiddushLevanaButton,
                        R.id.ChanukkaButton, R.id.EstherButton };
                for (int id : ids) {
                    android.widget.Button button = (android.widget.Button) activity().findViewById(id);
                    assertNotNull(button);
                    assertTrue("Prayer menu must show Hebrew only",
                            button.getText().toString().matches("[\\u0590-\\u05FF\\s]+"));
                    assertTrue("Prayer menu must not show decorative icons",
                            button.getCompoundDrawables()[0] == null
                                    && button.getCompoundDrawables()[1] == null
                                    && button.getCompoundDrawables()[2] == null
                                    && button.getCompoundDrawables()[3] == null);
                }
            }
        });
    }


    @Test
    public void horizontalDpadJumpsSectionsOnlyWhenPrayerTextHasFocus() throws Exception {
        final Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        final Instrumentation.ActivityMonitor monitor =
                instrumentation.addMonitor(AndDaavenTefillaIcs.class.getName(), null, false);
        instrumentation.runOnMainSync(new Runnable() {
            @Override public void run() {
                activity().findViewById(R.id.ShacharitButton).performClick();
            }
        });
        final Activity launched = instrumentation.waitForMonitorWithTimeout(monitor, 10000);
        assertNotNull("Prayer reader must launch", launched);
        final AndDaavenTefilla reader = (AndDaavenTefilla) launched;
        final View prayerText = reader.findViewById(R.id.DaavenText);
        long deadline = SystemClock.uptimeMillis() + 10000;
        final boolean[] readerReady = new boolean[1];
        while (SystemClock.uptimeMillis() < deadline && !readerReady[0]) {
            instrumentation.runOnMainSync(new Runnable() {
                @Override public void run() {
                    readerReady[0] = prayerText.getHeight()
                            > reader.findViewById(R.id.DaavenScroll).getHeight()
                            && ((android.widget.TextView) prayerText).getLayout() != null;
                    prayerText.requestFocus();
                }
            });
            if (!readerReady[0]) Thread.sleep(100);
        }
        assertTrue("Prayer text must be laid out before testing section keys", readerReady[0]);
        final int[] initialY = new int[1];
        instrumentation.runOnMainSync(new Runnable() {
            @Override public void run() {
                prayerText.setFocusable(true);
                prayerText.setFocusableInTouchMode(true);
                assertTrue("Prayer TextView must accept focus", prayerText.requestFocus());
                assertTrue("Section navigation must only activate with prayer text focused",
                        prayerText.hasFocus());
                initialY[0] = reader.findViewById(R.id.DaavenScroll).getScrollY();
            }
        });
        pressDpad(KeyEvent.KEYCODE_DPAD_RIGHT);
        final int[] nextY = new int[1];
        instrumentation.runOnMainSync(new Runnable() {
            @Override public void run() {
                nextY[0] = reader.findViewById(R.id.DaavenScroll).getScrollY();
                assertTrue("Right while prayer text is focused must jump to the next section",
                        nextY[0] > initialY[0]);
            }
        });
        pressDpad(KeyEvent.KEYCODE_DPAD_LEFT);
        instrumentation.runOnMainSync(new Runnable() {
            @Override public void run() {
                assertEquals("Left from the next section must return to the previous section",
                        initialY[0], reader.findViewById(R.id.DaavenScroll).getScrollY());
            }
        });
        instrumentation.removeMonitor(monitor);
    }

    @Test
    public void selectingPrayerIndexEntryJumpsToThatSection() throws Exception {
        final Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        final Instrumentation.ActivityMonitor monitor =
                instrumentation.addMonitor(AndDaavenTefillaIcs.class.getName(), null, false);
        instrumentation.runOnMainSync(new Runnable() {
            @Override public void run() {
                activity().findViewById(R.id.ShacharitButton).performClick();
            }
        });
        final Activity launched = instrumentation.waitForMonitorWithTimeout(monitor, 10000);
        assertNotNull("Prayer reader must launch", launched);
        final AndDaavenTefilla reader = (AndDaavenTefilla) launched;
        final boolean[] readerReady = new boolean[1];
        long layoutDeadline = SystemClock.uptimeMillis() + 10000;
        while (SystemClock.uptimeMillis() < layoutDeadline && !readerReady[0]) {
            instrumentation.runOnMainSync(new Runnable() {
                @Override public void run() {
                    View text = reader.findViewById(R.id.DaavenText);
                    ScrollView scroll = (ScrollView) reader.findViewById(R.id.DaavenScroll);
                    readerReady[0] = text.getHeight() > scroll.getHeight();
                }
            });
            if (!readerReady[0]) Thread.sleep(100);
        }
        assertTrue("Prayer text must load before opening its index", readerReady[0]);
        final android.app.AlertDialog[] dialog = new android.app.AlertDialog[1];
        instrumentation.runOnMainSync(new Runnable() {
            @Override public void run() {
                dialog[0] = (android.app.AlertDialog) reader.onCreateDialog(R.id.Index);
                dialog[0].show();
            }
        });
        instrumentation.waitForIdleSync();
        instrumentation.runOnMainSync(new Runnable() {
            @Override public void run() {
                android.widget.ListView list = dialog[0].getListView();
                assertTrue("Index must contain multiple sections", list.getCount() > 1);
                list.performItemClick(list.getChildAt(1), 1, list.getAdapter().getItemId(1));
            }
        });
        instrumentation.waitForIdleSync();
        instrumentation.runOnMainSync(new Runnable() {
            @Override public void run() {
                ScrollView scroll = (ScrollView) reader.findViewById(R.id.DaavenScroll);
                android.widget.TextView text =
                        (android.widget.TextView) reader.findViewById(R.id.DaavenText);
                android.text.Layout layout = text.getLayout();
                int offset = reader.model.getSectionOffsets().get(1);
                int line = layout.getLineForOffset(offset);
                int expectedLineTop = text.getTop() + text.getCompoundPaddingTop()
                        + layout.getLineTop(line) - scroll.getPaddingTop();
                assertTrue("Selecting index row 2 must move the reader to that section",
                        scroll.getScrollY() > 0);
                int visibleTextY = scroll.getScrollY() + scroll.getPaddingTop()
                        - text.getTop() - text.getCompoundPaddingTop();
                int visibleLine = layout.getLineForVertical(Math.max(0, visibleTextY));
                assertTrue("The selected section heading must be at the top of the reader; "
                                + "expected line=" + line + ", visible line=" + visibleLine,
                        Math.abs(visibleLine - line) <= 1);
                assertTrue("Scroll position must be aligned to the selected heading",
                        Math.abs(scroll.getScrollY() - expectedLineTop) <= 1);
                assertTrue("Focus must return to the prayer text after an index jump",
                        text.hasFocus());
            }
        });
        instrumentation.removeMonitor(monitor);
    }

}
