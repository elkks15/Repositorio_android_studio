package com.example.fakewhatsapp;

import android.app.Application;
import android.content.Context;

import com.example.fakewhatsapp.data.AppRepository;

public class App extends Application {
    private AppRepository repository;

    @Override
    public void onCreate() {
        super.onCreate();
        repository = new AppRepository(this);
    }

    public static AppRepository repo(Context context) {
        return ((App) context.getApplicationContext()).repository;
    }
}
