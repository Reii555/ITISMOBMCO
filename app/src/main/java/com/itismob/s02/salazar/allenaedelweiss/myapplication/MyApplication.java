package com.itismob.s02.salazar.allenaedelweiss.myapplication;

import android.app.Application;
import android.util.Log;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.EmulatorDataSeeder;

public class MyApplication extends Application {

    private static final String TAG = "MyApplication";

    @Override
    public void onCreate() {
        super.onCreate();

        if (BuildConfig.DEBUG) {
            String host = BuildConfig.EMULATOR_HOST;

            // Configure Auth Emulator
            try {
                FirebaseAuth.getInstance().useEmulator(host, 9099);
                Log.i(TAG, "Auth Emulator configured on " + host + ":9099");
            } catch (Exception e) {
                Log.w(TAG, "Auth Emulator config error: " + e.getLocalizedMessage());
            }

            // Configure Firestore Emulator
            try {
                FirebaseFirestore firestore = FirebaseFirestore.getInstance();
                firestore.useEmulator(host, 8080);
                Log.i(TAG, "Firestore Emulator configured on " + host + ":8080");
            } catch (Exception e) {
                Log.w(TAG, "Firestore Emulator config error: " + e.getLocalizedMessage());
            }

            // Seed mock testing data
            try {
                EmulatorDataSeeder.seedIfEmulatorActive(this, (success, message) -> {
                    Log.i(TAG, "Seeder result: " + success + " - " + message);
                });
            } catch (Exception e) {
                Log.e(TAG, "Seeder invocation error: " + e.getLocalizedMessage(), e);
            }
        }
    }
}
