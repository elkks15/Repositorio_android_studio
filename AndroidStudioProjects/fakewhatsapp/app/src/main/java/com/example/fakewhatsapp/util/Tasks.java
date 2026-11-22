package com.example.fakewhatsapp.util;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class Tasks {
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private Tasks() {
    }

    public static void io(Runnable work) {
        IO.execute(work);
    }

    public static void ui(Runnable work) {
        MAIN.post(work);
    }

    public static void uiDelayed(Runnable work, long delayMs) {
        MAIN.postDelayed(work, delayMs);
    }
}
