package com.example.safealert_proiectlab;

import static android.speech.SpeechRecognizer.createSpeechRecognizer;

import android.Manifest;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.location.Location;

import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingClient;
import com.google.android.gms.location.GeofencingRequest;
import com.google.android.gms.location.LocationRequest;

import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Looper;
import android.provider.Settings;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.telephony.SmsManager;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    private Button button;
    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private Location lastLocation;
    private LocationRequest locationRequest;
    private SpeechRecognizer speechRecognizer;
    private CountDownTimer countDownTimer;
    private GeofencingClient geofencingClient;
    private Button btnAnulare;
    private String[] contacte = {"0756292647"};
    private MediaRecorder mediaRecorder;
    private BaterieReceiver baterieReceiver;

    private Button btnProgramare;
    private EditText etMinute;
    private EditText etMesaj;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        
        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        button = findViewById(R.id.button);
        btnAnulare = findViewById(R.id.button2);
        btnProgramare = findViewById(R.id.btnProgrameaza);
        etMinute = findViewById(R.id.etMinute);
        etMesaj = findViewById(R.id.etMesaj);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                lastLocation = locationResult.getLastLocation();
            }
        };

        locationRequest = new LocationRequest.Builder(5000)
                .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                .build();

        if (getIntent().getBooleanExtra("SOS_TRIGGER", false)) {
            obtineLocatia();
        }

        speechRecognizer = createSpeechRecognizer(this);

        if (btnAnulare != null) {
            btnAnulare.setVisibility(View.GONE);
            btnAnulare.setOnClickListener(v -> {
                if (countDownTimer != null) countDownTimer.cancel();
                btnAnulare.setVisibility(View.GONE);
                opresteInregistrare();
                Toast.makeText(this, "Alertă anulată!", Toast.LENGTH_SHORT).show();
            });
        }

        startService(new Intent(this, SenzorMonitorService.class));
        startService(new Intent(this, MeteoService.class));
        geofencingClient = LocationServices.getGeofencingClient(this);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            cerePermisiuni();
        } else {
            cerePermisiuniVechi();
        }

        apasareButton();
        startLocationUpdates();
        verificaAccessibilityService();

        baterieReceiver = new BaterieReceiver();
        IntentFilter filter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        registerReceiver(baterieReceiver, filter);

        if (btnProgramare != null) {
            btnProgramare.setOnClickListener(v -> programeazaMesaj());
        }

        Button btnPermisiuni = findViewById(R.id.btnPermisiuni);
        if (btnPermisiuni != null) {
            btnPermisiuni.setOnClickListener(v -> {
                Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                Uri uri = Uri.fromParts("package", getPackageName(), null);
                intent.setData(uri);
                startActivity(intent);
            });
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (fusedLocationClient != null && locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }
        if (baterieReceiver != null) {
            try { unregisterReceiver(baterieReceiver); } catch (Exception e) {}
        }
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
        }
        opresteInregistrare();
    }

    public void apasareButton() {
        if (button == null) return;
        button.setOnClickListener(v -> {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Permisiune Microfon lipsă!", Toast.LENGTH_LONG).show();
                return;
            }

            if (btnAnulare != null) btnAnulare.setVisibility(View.VISIBLE);
            pornesteInregistrare();

            countDownTimer = new CountDownTimer(10000, 1000) {
                @Override
                public void onTick(long millisUntilFinished) {
                    if (btnAnulare != null) btnAnulare.setText("Anulare (" + millisUntilFinished / 1000 + ")");
                }

                @Override
                public void onFinish() {
                    if (btnAnulare != null) btnAnulare.setVisibility(View.GONE);
                    opresteInregistrare();
                    obtineLocatia();

                    if (ActivityCompat.checkSelfPermission(MainActivity.this, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
                        Intent callIntent = new Intent(Intent.ACTION_CALL);
                        callIntent.setData(Uri.parse("tel:" + contacte[0]));
                        startActivity(callIntent);
                    }
                }
            }.start();
        });
    }

    @RequiresApi(api = Build.VERSION_CODES.Q)
    public void cerePermisiuni() {
        String[] permissions = {
                Manifest.permission.SEND_SMS,
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.CALL_PHONE,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION,
                Manifest.permission.CAMERA,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
        };
        ActivityCompat.requestPermissions(this, permissions, 1);
    }

    public void cerePermisiuniVechi() {
        String[] permissions = {
                Manifest.permission.SEND_SMS,
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.CALL_PHONE,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.CAMERA,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
        };
        ActivityCompat.requestPermissions(this, permissions, 1);
    }

    public void obtineLocatia() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        if (lastLocation != null) {
            SmsManager smsManager;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                smsManager = this.getSystemService(SmsManager.class);
            } else {
                smsManager = SmsManager.getDefault();
            }
            
            if (smsManager != null) {
                for (String contact : contacte) {
                    smsManager.sendTextMessage(contact, null,
                            "SOS! Locatia mea: https://maps.google.com/?q=" + lastLocation.getLatitude() + "," + lastLocation.getLongitude(),
                            null, null);
                }
            }
        }
    }

    public void startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
    }

    private boolean isAccessibilityServiceEnabled() {
        String serviceName = getPackageName() + "/" + SafeAlertAccessibilityService.class.getName();
        String enabledServices = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return enabledServices != null && enabledServices.contains(serviceName);
    }

    public void verificaAccessibilityService() {
        if (!isAccessibilityServiceEnabled()) {
            new AlertDialog.Builder(this)
                    .setTitle("Activare necesară")
                    .setMessage("Activează SafeAlert în Accesibilitate pentru shortcut Power ×3")
                    .setPositiveButton("Mergi la Setări", (d, w) -> {
                        startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
                    })
                    .setNegativeButton("Anulează", null)
                    .show();
        }
    }

    public void pornesteComandaVocala() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ro-RO");

        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle params) {}
            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float rmsdB) {}
            @Override public void onBufferReceived(byte[] buffer) {}
            @Override public void onEndOfSpeech() {}
            @Override public void onError(int error) {
                try { speechRecognizer.startListening(intent); } catch (Exception e) {}
            }
            @Override public void onEvent(int eventType, Bundle params) {}
            @Override public void onPartialResults(Bundle partialResults) {}
            @Override
            public void onResults(Bundle results) {
                ArrayList<String> cuvinte = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (cuvinte != null && (cuvinte.contains("SOS") || cuvinte.contains("ajutor"))) {
                    obtineLocatia();
                }
                try { speechRecognizer.startListening(intent); } catch (Exception e) {}
            }
        });
        try { speechRecognizer.startListening(intent); } catch (Exception e) {}
    }

    public void pornesteInregistrare() {
        opresteInregistrare();
        try {
            File outputFile = new File(getExternalFilesDir(null), "sos_audio.3gp");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                mediaRecorder = new MediaRecorder(this);
            } else {
                mediaRecorder = new MediaRecorder();
            }
            
            mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP);
            mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB);
            mediaRecorder.setOutputFile(outputFile.getAbsolutePath());
            mediaRecorder.prepare();
            mediaRecorder.start();
        } catch (Exception e) {
            e.printStackTrace();
            opresteInregistrare();
        }
    }

    public void opresteInregistrare() {
        if (mediaRecorder != null) {
            try {
                mediaRecorder.stop();
            } catch (Exception e) {}
            mediaRecorder.release();
            mediaRecorder = null;
        }
    }

    public void programeazaMesaj() {
        if (etMesaj == null || etMinute == null) return;
        String mesaj = etMesaj.getText().toString();
        String minuteStr = etMinute.getText().toString();

        if (mesaj.isEmpty() || minuteStr.isEmpty()) {
            Toast.makeText(this, "Completează mesajul și minutele!", Toast.LENGTH_SHORT).show();
            return;
        }

        int minute = Integer.parseInt(minuteStr);
        Toast.makeText(this, "Mesaj programat pentru " + minute + " minute!", Toast.LENGTH_SHORT).show();

        new CountDownTimer(minute * 60000L, 1000) {
            @Override public void onTick(long millisUntilFinished) {}
            @Override
            public void onFinish() {
                SmsManager smsManager;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    smsManager = MainActivity.this.getSystemService(SmsManager.class);
                } else {
                    smsManager = SmsManager.getDefault();
                }
                
                if (smsManager != null) {
                    for (String contact : contacte) {
                        smsManager.sendTextMessage(contact, null, mesaj, null, null);
                    }
                }
            }
        }.start();
    }
}