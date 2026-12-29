package com.saraandshmuel.anddaaven;

import android.app.Activity;
import android.os.Looper;
import android.util.Log;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.TextView.BufferType;

public class AndDaavenTefillaView extends AndDaavenBaseView
{

	private String TAG="AndDaavenTefillaView";
	private TextView daavenText;
	private ScrollView daavenScroll;

	public AndDaavenTefillaView(Activity activity) {
		super(activity);
	}

	public int getScrollPos() {
		return daavenScroll.getScrollY();
	}
	
	public void findLayoutObjects() {
		Log.v(TAG, "findLayoutObjects() beginning");
		daavenText = (TextView) activity.findViewById(R.id.DaavenText);
		daavenScroll = (ScrollView) activity.findViewById(R.id.DaavenScroll);
		Log.v(TAG, "findLayoutObjects() ending");
	}
	
	public void setDaavenText(final CharSequence text) {
		Log.v(TAG, "setDaavenText() beginning");
        if (Looper.myLooper() == Looper.getMainLooper()) {
            daavenText.setText(text);
            daavenText.requestLayout();
        } else {
            activity.runOnUiThread(new Runnable() {
                @Override public void run() {
                    daavenText.setText(text);
                    daavenText.requestLayout();
                }
            });
        }
		Log.v(TAG, "setDaavenText() ending");
	}
	
	public void setDaavenText(final CharSequence text, final BufferType type) {
		Log.v(TAG, "setDaavenText() beginning");
        if (Looper.myLooper() == Looper.getMainLooper()) {
            daavenText.setText(text, type);
            daavenText.requestLayout();
        } else {
            activity.runOnUiThread(new Runnable() {
                @Override public void run() {
                    daavenText.setText(text, type);
                    daavenText.requestLayout();
                }
            });
        }
		Log.v(TAG, "setDaavenText() ending");
	}
	
	public int getDaavenTextLength() {
		return daavenText.getText().length();
	}
}
