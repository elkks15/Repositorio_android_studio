package com.example.fakewhatsapp.data;

public interface Callback<T> {
    void onSuccess(T value);

    void onError(String message);
}
