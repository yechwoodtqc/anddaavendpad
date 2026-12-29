package com.saraandshmuel.anddaaven;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.text.format.Time;
import android.util.Log;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.KeyEvent;
import android.view.View;
import android.view.View.OnClickListener;
import android.widget.AdapterView;
import android.widget.AdapterView.OnItemSelectedListener;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.ScrollView;


/**
 * Main activity of the AndSiddur application
 * @author shmuelp
 *
 */
public class AndDaavenSplash extends Activity implements OnClickListener, OnItemSelectedListener {

	static final String TAG = "AndDaavenSplash";
	private AndDaavenChangelogController changelogController;

	private AndDaavenBaseFactory factory;

	public AndDaavenSplash() {
		Log.v(TAG, "AndDaavenSplash()");
	}
	
	/** Called when the activity is first created. */
    @Override
    public void onCreate(Bundle savedInstanceState) {
		Log.v(TAG, "onCreate() beginning");
		// set preferences defaults from XML
		PreferenceManager.setDefaultValues(this, R.xml.settings, false);

		factory=new AndDaavenBaseFactory(this);
		factory.createMvc();
		model=factory.getModel();
		view=factory.getView();
		controller=factory.getController();
		changelogController = new AndDaavenChangelogController(this);

		Log.v(TAG, "onCreate() 01 view=" + view);
		view.setNightModeTheme();
		Log.v(TAG, "onCreate() 02");
		
    	// layout view from resource XML file
        super.onCreate(savedInstanceState);
        setContentView(R.layout.main);

		Log.v(TAG, "onCreate() 03");
        Typeface face = view.getDefaultHebrewTypeface();
		Log.v(TAG, "onCreate() 04");
		
        // get references to buttons
        nusachSpinner = (Spinner) findViewById(R.id.NusachSpinner);
    	shacharitButton = (Button) findViewById(R.id.ShacharitButton);
    	minchaButton = (Button) findViewById(R.id.MinchaButton);
    	minchaFastDayButton = (Button) findViewById(R.id.MinchaFastDayButton);
    	maarivButton = (Button) findViewById(R.id.MaarivButton);
    	berachotButton = (Button) findViewById(R.id.BerachotButton);
    	kiddushLevanaButton = (Button) findViewById(R.id.KiddushLevanaButton);
    	chanukkaButton = (Button) findViewById(R.id.ChanukkaButton);
    	estherButton = (Button) findViewById(R.id.EstherButton);
    	
		Log.v(TAG, "onCreate() 05");
		
		// set defaults
		SharedPreferences prefs=PreferenceManager.getDefaultSharedPreferences(this);
    	int nusachPosition=prefs.getInt("LastNusach", -1);
    	nusachSpinner.setSelection(nusachPosition);
		if (prefs.getBoolean("test.extraNusach", false)) {
			nusachSpinner.setVisibility(View.VISIBLE);
		}
    	
    	// register to receive clicks on the buttons
    	shacharitButton.setOnClickListener(this);
    	minchaButton.setOnClickListener(this);
    	minchaFastDayButton.setOnClickListener(this);
    	maarivButton.setOnClickListener(this);
    	berachotButton.setOnClickListener(this);
    	kiddushLevanaButton.setOnClickListener(this);
    	chanukkaButton.setOnClickListener(this);
    	estherButton.setOnClickListener(this);
    	nusachSpinner.setOnItemSelectedListener(this);
    	
    	// set the typeface so Hebrew labels can be displayed correctly
    	shacharitButton.setTypeface(face);
    	minchaButton.setTypeface(face);
    	minchaFastDayButton.setTypeface(face);
    	maarivButton.setTypeface(face);
    	berachotButton.setTypeface(face);
    	kiddushLevanaButton.setTypeface(face);
    	chanukkaButton.setTypeface(face);
    	estherButton.setTypeface(face);
    	
		Log.v(TAG, "onCreate() 06");

    	// Keep the prayer list at its true top and start D-pad focus on its first row.
    	Time time = new Time();
    	time.setToNow();
    	HebrewDate h = new HebrewDate(time);
    	if (model.isFastDay(h, time)) {
    		minchaFastDayButton.setVisibility(View.VISIBLE);
    	}
        mainScrollView = (ScrollView) findViewById(R.id.MainScreenScrollView);
        mainScrollView.setFocusable(false);
        mainScrollView.setFocusableInTouchMode(false);
        mainScrollView.setSmoothScrollingEnabled(false);
        configurePrayerFocusOrder();
        // Action-bar menu items can claim initial focus after onCreate. Reassert
        // the first prayer only after the decor and toolbar have finished attaching.
        getWindow().getDecorView().postDelayed(new Runnable() {
            @Override public void run() {
                mainScrollView.scrollTo(0, 0);
                shacharitButton.setFocusable(true);
                shacharitButton.setFocusableInTouchMode(true);
                shacharitButton.requestFocus();
            }
        }, 300);

	// Add the version number to the title bar
		setTitle(getTitle() + " " + AndDaavenBaseModel.getVersion(this));
		
		Log.v(TAG, "onCreate() ending");
    }


    private void configurePrayerFocusOrder() {
        Button[] buttons = new Button[] { shacharitButton, minchaButton,
            minchaFastDayButton, maarivButton, berachotButton,
            kiddushLevanaButton, chanukkaButton, estherButton };
        Button previous = null;
        for (Button button : buttons) {
            if (button.getVisibility() != View.VISIBLE) continue;
            if (previous != null) {
                previous.setNextFocusDownId(button.getId());
                button.setNextFocusUpId(previous.getId());
            } else {
                button.setNextFocusUpId(button.getId());
            }
            previous = button;
        }
        if (previous != null) previous.setNextFocusDownId(previous.getId());
    }

    private boolean focusTopActionBarButton() {
        int[] actionIds = { R.id.Settings, R.id.About, R.id.NightModeButton,
                R.id.FeedbackButton, R.id.ChangelogButton, android.R.id.home };
        for (int id : actionIds) {
            View candidate = findViewById(id);
            if (candidate != null && candidate.getVisibility() == View.VISIBLE
                    && candidate.isShown()) {
                candidate.setFocusable(true);
                candidate.setFocusableInTouchMode(true);
                if (candidate.requestFocus()) return true;
            }
        }
        return false;
    }

    private boolean isTopActionBarFocused() {
        View focused = getCurrentFocus();
        if (focused == null) return false;
        int id = focused.getId();
        return id == R.id.Settings || id == R.id.About || id == R.id.NightModeButton
                || id == R.id.FeedbackButton || id == R.id.ChangelogButton
                || id == android.R.id.home;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int key = event.getKeyCode();
        if (key != KeyEvent.KEYCODE_DPAD_UP && key != KeyEvent.KEYCODE_DPAD_DOWN) {
            return super.dispatchKeyEvent(event);
        }
        if (event.getAction() == KeyEvent.ACTION_UP) return true;
        if (event.getAction() != KeyEvent.ACTION_DOWN) return true;

        Button[] buttons = new Button[] { shacharitButton, minchaButton,
            minchaFastDayButton, maarivButton, berachotButton,
            kiddushLevanaButton, chanukkaButton, estherButton };
        Button[] visible = new Button[buttons.length];
        int count = 0;
        int focused = -1;
        for (Button button : buttons) {
            if (button.getVisibility() != View.VISIBLE) continue;
            if (button.hasFocus()) focused = count;
            visible[count++] = button;
        }
        View header = findViewById(R.id.MainHeader);
        if (count == 0) return true;

        // The toolbar is the first navigation row. Down returns to the prayer list.
        if (isTopActionBarFocused()) {
            if (key == KeyEvent.KEYCODE_DPAD_DOWN) {
                visible[0].requestFocus();
                mainScrollView.scrollTo(0, 0);
            }
            return true;
        }
        if (header != null && header.hasFocus()) {
            if (key == KeyEvent.KEYCODE_DPAD_UP) {
                if (!focusTopActionBarButton()) openOptionsMenu();
                return true;
            }
            if (key == KeyEvent.KEYCODE_DPAD_DOWN) {
                visible[0].requestFocus();
                mainScrollView.scrollTo(0, 0);
            }
            return true;
        }
        if (focused < 0) {
            visible[0].requestFocus();
            mainScrollView.scrollTo(0, 0);
            return true;
        }
        if (key == KeyEvent.KEYCODE_DPAD_UP && focused == 0) {
            // Prefer a visible toolbar action. If all actions are collapsed,
            // use the header as a stable focus stop; another Up opens overflow.
            if (!focusTopActionBarButton() && header != null) header.requestFocus();
            mainScrollView.scrollTo(0, 0);
            return true;
        }

        int targetIndex = key == KeyEvent.KEYCODE_DPAD_UP
                ? Math.max(0, focused - 1) : Math.min(count - 1, focused + 1);
        Button target = visible[targetIndex];
        target.requestFocus();
        if (targetIndex == 0) {
            mainScrollView.scrollTo(0, 0);
        } else {
            View content = mainScrollView.getChildAt(0);
            int top = content.getTop() + target.getTop();
            int bottom = top + target.getHeight();
            int scrollY = mainScrollView.getScrollY();
            int viewportBottom = scrollY + mainScrollView.getHeight();
            if (top < scrollY) mainScrollView.scrollTo(0, top);
            else if (bottom > viewportBottom) {
                mainScrollView.scrollTo(0, bottom - mainScrollView.getHeight());
            }
        }
        return true;
    }

	@Override
	protected void onResume() {
		changelogController.showIfNewVersion();

		super.onResume();
	}

    /** 
     * Create menu to display when requested
     */
    @Override
	public boolean onCreateOptionsMenu(Menu menu) {
		Log.v(TAG, "onCreateOptions() beginning");
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.mainmenu, menu);
//        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
//        if (prefs.getBoolean("test.extraActions", false)) {
//        	menu.findItem(R.id.ChangelogButton).setVisible(true);
//        }
		Log.v(TAG, "onCreateOptions() returning true");
        return true;
	}
    
    /**
	 * Initial menu item handler - still being implemented
	 */
	@Override
	public boolean onOptionsItemSelected(MenuItem item) {
		return controller.onOptionsItemSelected(item);
	}

	@Override
	protected void onPrepareDialog(int id, Dialog dialog) {
		// TODO Auto-generated method stub
		Log.v(TAG, "onPrepareDialog() calling superclass");
		super.onPrepareDialog(id, dialog);
	}

	@Override
	protected Dialog onCreateDialog(int id) {
		Log.v(TAG, "onCreateDialog(" + id + ") beginning");
		switch (id) {
			case R.id.About:
				AndDaavenAboutDialogController aboutController = new AndDaavenAboutDialogController(this);
				return aboutController.create();
			case R.id.ChangelogButton:
				return changelogController.create();
		}
		Log.v(TAG, "onCreateDialog() about to return");
		return super.onCreateDialog(id);
	}
	
    /** 
     * Handle button clicks
     */
    public void onClick(View v) {
		Log.v(TAG, "onClick() beginning");
    	long index=-1;
    	if ( v==shacharitButton ) { index = 0; }
    	else if ( v==minchaButton ) { index = 1; }
    	else if ( v==minchaFastDayButton ) { index = 2; }
    	else if ( v==maarivButton ) { index = 3; }
    	else if ( v==berachotButton ) { index = 4; }
    	else if ( v==kiddushLevanaButton ) { index = 5; }
    	else if ( v==chanukkaButton ) { index = 6; }
    	else if ( v==estherButton ) { index = 7; }
    	
    	// retrieve appropriate filename from resources
    	if ( index != -1 ) {
    		Intent intent = AndDaavenBaseFactory.getTefillaIntent(this);
    		intent.setData(Uri.fromParts("content", 
										 "com.saraandshmuel.anddaaven/" + 
										 Long.toString(index),
										 ""));
    		intent.putExtra("nusach", nusachSpinner.getSelectedItemPosition());
    		Log.i(TAG, "About to launch tefilla with Intent " + intent.toURI());
    		// call AndDaavenTefilla Activity
    		startActivity(intent);
    	} else {
    		Log.e(TAG, "Received click from unknown view; id=" + v.getId());
    	}
		Log.v(TAG, "onClick() ending");
    }

    private ScrollView mainScrollView;
    private Spinner nusachSpinner;
    private Button shacharitButton;
    private Button minchaButton;
    private Button minchaFastDayButton;
    private Button maarivButton;
    private Button berachotButton;
    private Button kiddushLevanaButton;
    private Button chanukkaButton;
    private Button estherButton;
	private AndDaavenBaseModel model;
	AndDaavenBaseView view;
	private AndDaavenBaseController controller;

	public void onItemSelected(AdapterView<?> parent, View view, int position,
			long id) {
		SharedPreferences prefs=PreferenceManager.getDefaultSharedPreferences(this);
		if (parent==nusachSpinner) {
			if (prefs.getInt("LastNusach", -1) != position) {
				prefs.edit().putInt("LastNusach", position).commit();
			}
		}
	}

	public void onNothingSelected(AdapterView<?> arg0) {
		// Ignore: should never happen, and if it does, there is no harm to leave the pref
	}
}
