package com.example.sensoresynavdrawer;

import android.hardware.Sensor;

public class AcelerometroActivity extends SensorDemoActivity {

    @Override
    protected int getSensorType() {
        return Sensor.TYPE_ACCELEROMETER;
    }

    @Override
    protected String getTitulo() {
        return getString(R.string.nav_acelerometro);
    }

    @Override
    protected String getDescripcion() {
        return "Mide la aceleración del teléfono. En reposo el eje Z ronda 9.8.";
    }

    @Override
    protected String getUnidad() {
        return getString(R.string.unidad_m_s2);
    }
}
