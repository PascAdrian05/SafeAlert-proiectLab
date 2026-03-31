package com.example.safealert_proiectlab;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

public class SafeAlertAccessibilityService extends AccessibilityService {

    private int powerPressCount = 0;
    private long lastPressTime = 0;
    private static final int REQUIRED_PRESSES = 3;
    private static final long TIME_WINDOW = 2000;

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {

    }

    @Override
    public void onInterrupt() {

    }
    @Override
    public boolean onKeyEvent(KeyEvent event) {
        if(event.getKeyCode()==KeyEvent.KEYCODE_POWER&&event.getAction()==KeyEvent.ACTION_DOWN){
            long currentTime = System.currentTimeMillis();
            if(currentTime - lastPressTime > TIME_WINDOW) { //depasire 2 sec
                powerPressCount = 0;
            }
            lastPressTime = currentTime;
            powerPressCount++;
            if(powerPressCount >= REQUIRED_PRESSES) {
                powerPressCount = 0;
                Intent intent = new Intent(this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                intent.putExtra("SOS_TRIGGER", true);
                startActivity(intent);
            }
        }
        return false;
    }
}
