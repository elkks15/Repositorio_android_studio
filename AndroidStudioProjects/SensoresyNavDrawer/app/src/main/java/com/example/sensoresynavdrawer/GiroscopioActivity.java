package com.example.sensoresynavdrawer;

import android.hardware.Sensor;

public class GiroscopioActivity extends SensorDemoActivity {

    @Override
    protected int getSensorType() {
        return Sensor.TYPE_GYROSCOPE;
    }

    @Override
    protected String getTitulo() {
        return getString(R.string.nav_giroscopio);
    }

    @Override
    protected String getDescripcion() {
        return "Mide la velocidad angular del teléfono. Muévelo para ver los valores.";
    }

    @Override
    protected String getUnidad() {
        return getString(R.string.unidad_rad_s);
    }
}
