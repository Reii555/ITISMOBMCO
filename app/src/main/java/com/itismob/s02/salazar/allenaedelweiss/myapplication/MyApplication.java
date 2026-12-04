package com.itismob.s02.salazar.allenaedelweiss.myapplication;

import android.app.Application;

public class MyApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        // Dynamic emulator detection is handled safely in MainActivity and RegistrationActivity
        // to avoid locking FirebaseAuth to local localhost when local emulator is offline.
    }
}
