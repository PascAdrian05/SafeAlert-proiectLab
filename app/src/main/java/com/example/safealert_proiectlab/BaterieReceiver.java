package com.example.safealert_proiectlab;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.BatteryManager;
import android.provider.Settings;
import android.telephony.SmsManager;

import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

public class BaterieReceiver extends BroadcastReceiver {



    @Override
    public void onReceive(Context context, Intent intent) {
        int nivel = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1); //nivelul bateriei
        int scala = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);//nivelul max (100%)
        float procent = (nivel / (float) scala) * 100;

        if(procent <= 10) {
            Intent batterySaverIntent = new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS);
            batterySaverIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); //deschide activity ul android baterie
            context.startActivity(batterySaverIntent);
            String[] contacte = {"0756292647"};
            SmsManager smsManager = SmsManager.getDefault();

            FusedLocationProviderClient fusedLocationClient =
                    LocationServices.getFusedLocationProviderClient(context);

            if(ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED) {
                fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
                    if(location != null) {
                        for(int i = 0; i < contacte.length; i++) {
                            smsManager.sendTextMessage(contacte[i], null,
                                    "Baterie scazuta! Ultima locatie: https://maps.google.com/?q="
                                            + location.getLatitude() + "," + location.getLongitude(),
                                    null, null);
                        }
                    }
                });
            }
        }

    }

}
