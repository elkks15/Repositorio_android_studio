package com.example.sensoresynavdrawer;

import android.hardware.Sensor;

public class MagnetometroActivity extends SensorDemoActivity {

    @Override
    protected int getSensorType() {
        return Sensor.TYPE_MAGNETIC_FIELD;
    }

    @Override
    protected String getTitulo() {
        return getString(R.string.nav_magnetometro);
    }

    @Override
    protected String getDescripcion() {
        return "Mide el campo magnético. Sirve como brújula.";
    }

    @Override
    protected String getUnidad() {
        return getString(R.string.unidad_ut);
    }

    @Override
    protected String formatExtra(float[] values) {
        float azimut = (float) Math.toDegrees(Math.atan2(values[1], values[0]));
        if (azimut < 0) {
            azimut += 360f;
        }
        return getString(R.string.magnetometro_azimut, azimut)
                + "\n"
                + getString(R.string.magnetometro_direccion, rumbo(azimut));
    }

    private String rumbo(float grados) {
        String[] rumbos = {
                "Norte", "Noreste", "Este", "Sureste",
                "Sur", "Suroeste", "Oeste", "Noroeste"
        };
        int indice = (int) Math.round(grados / 45.0) % 8;
        return rumbos[indice];
    }
}
