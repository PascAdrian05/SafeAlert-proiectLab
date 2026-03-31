package com.example.safealert_proiectlab;

import android.app.Service;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.telephony.SmsManager;

import androidx.annotation.Nullable;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class MeteoService extends Service {

    private Handler handler = new Handler(Looper.getMainLooper()); //un executant de sarcinii pe thread ul prinicipal
    private String[] contacte = {"0756292647"};
    private static final String API_KEY = "d671886af9bbfd72a5b4876d90d40323";
    private static final String ORAS = "Targu Mures";



    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        handler.post(new Runnable() {
            @Override
            public void run() {
                verificaMeteo();
                handler.postDelayed(this, 1800000);
            }
        });
    }

    public void verificaMeteo() {
        OkHttpClient client = new OkHttpClient();
        String url = "https://api.openweathermap.org/data/2.5/weather?q=" + ORAS + "&appid=" + API_KEY + "&units=metric";

        Request request = new Request.Builder()
                .url(url)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {

            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String json = response.body().string();
                try {
                    JSONObject jsonObject = new JSONObject(json);
                    String conditie = jsonObject.getJSONArray("weather")
                            .getJSONObject(0)
                            .getString("main");

                    if(conditie.equals("Thunderstorm") ||
                            conditie.equals("Snow") ||
                            conditie.equals("Tornado")) {
                        trimiteAlertaMeteo(conditie);
                    }
                } catch (JSONException e) {
                    e.printStackTrace();
                }

            }
        });
    }
    public void trimiteAlertaMeteo(String conditie) {
        SmsManager smsManager = SmsManager.getDefault();
        for(int i = 0; i < contacte.length; i++) {
            smsManager.sendTextMessage(contacte[i], null,
                    "Atentie! Conditii meteo periculoase: " + conditie,
                    null, null);
        }
    }


}
