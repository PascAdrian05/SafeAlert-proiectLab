package com.example.safealert_proiectlab;

import android.Manifest;
import android.app.Service;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.telephony.SmsManager;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresPermission;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

import java.util.Timer;
import java.util.TimerTask;

public class SenzorMonitorService extends Service {


    private SensorManager sensorManager;
    private long lastMovementTime;
    private static final long INACTIVITATE_LIMITA = 10 * 60 * 1000;  //10 min

    private Handler handler = new Handler(Looper.getMainLooper());

    private String[] contacte = {"0756292647"};
    private FusedLocationProviderClient fusedLocationClient;


    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }



    private SensorEventListener senzorListener = new SensorEventListener() {
        @Override
        public void onSensorChanged(SensorEvent event) {
            float x = event.values[0];
            float y = event.values[1];
            float z = event.values[2];
            float miscare = (float) Math.sqrt(x*x + y*y + z*z); //formula vectorială — calculezi magnitudinea totală a mișcării pe toate 3 axe combinate. E ca Pitagora dar în 3D!
            if(miscare > 1.5f) {
                lastMovementTime = System.currentTimeMillis();
            }
        }
        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {}
    };


    @Override
    public void onCreate() {
        super.onCreate();
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        Sensor accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        sensorManager.registerListener(senzorListener, accelerometer, SensorManager.SENSOR_DELAY_NORMAL);
        lastMovementTime = System.currentTimeMillis();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        handler.post(new Runnable() {
            @RequiresPermission(allOf = {Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION})
            @Override
            public void run() {
                long currentTime = System.currentTimeMillis();
                if(currentTime - lastMovementTime > INACTIVITATE_LIMITA) {
                    fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
                        if(location != null) {
                            SmsManager smsManager = SmsManager.getDefault();
                            for(int i = 0; i < contacte.length; i++) {
                                smsManager.sendTextMessage(contacte[i], null,
                                        "Nu am fost activ 10 minute! Locatia mea: https://maps.google.com/?q="
                                                + location.getLatitude() + "," + location.getLongitude(), null, null);
                            }
                        }
                    });
                }
                handler.postDelayed(this, 60000);
            }
        });
    }


}
