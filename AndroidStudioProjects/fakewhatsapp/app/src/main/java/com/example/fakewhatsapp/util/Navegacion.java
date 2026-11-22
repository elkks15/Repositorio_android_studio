package com.example.fakewhatsapp.util;

import android.app.Activity;
import android.content.Intent;

import com.example.fakewhatsapp.MainActivity;
import com.example.fakewhatsapp.data.Perfil;
import com.example.fakewhatsapp.ui.EditProfileActivity;
import com.example.fakewhatsapp.ui.LoginActivity;

public final class Navegacion {
    private Navegacion() {
    }

    public static void home(Activity activity, Perfil perfil) {
        Intent intent;
        if (perfil.nombre.trim().isEmpty()) {
            intent = new Intent(activity, EditProfileActivity.class);
            intent.putExtra(EditProfileActivity.EXTRA_PRIMERO, true);
        } else {
            intent = new Intent(activity, MainActivity.class);
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
        activity.finish();
    }

    public static void main(Activity activity) {
        Intent intent = new Intent(activity, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
        activity.finish();
    }

    public static void login(Activity activity) {
        Intent intent = new Intent(activity, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
        activity.finish();
    }
}
