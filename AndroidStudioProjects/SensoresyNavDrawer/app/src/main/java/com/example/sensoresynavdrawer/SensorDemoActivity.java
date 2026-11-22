package com.example.sensoresynavdrawer;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

public abstract class SensorDemoActivity extends AppCompatActivity implements SensorEventListener {

    private SensorManager sensorManager;
    private Sensor sensor;
    private TextView tvEjeX;
    private TextView tvEjeY;
    private TextView tvEjeZ;
    private TextView tvExtra;
    private TextView tvPrecision;
    private TextView tvEstado;

    protected abstract int getSensorType();

    protected abstract String getTitulo();

    protected abstract String getDescripcion();

    protected abstract String getUnidad();

    @Nullable
    protected String formatExtra(float[] values) {
        return null;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sensor);

        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(getTitulo());
        toolbar.setNavigationOnClickListener(v -> finish());

        TextView tvDescripcion = findViewById(R.id.tv_descripcion);
        TextView tvUnidad = findViewById(R.id.tv_unidad);
        tvEjeX = findViewById(R.id.tv_eje_x);
        tvEjeY = findViewById(R.id.tv_eje_y);
        tvEjeZ = findViewById(R.id.tv_eje_z);
        tvExtra = findViewById(R.id.tv_extra);
        tvPrecision = findViewById(R.id.tv_precision);
        tvEstado = findViewById(R.id.tv_estado);

        tvDescripcion.setText(getDescripcion());
        tvUnidad.setText("Unidad: " + getUnidad());

        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        sensor = sensorManager.getDefaultSensor(getSensorType());

        if (sensor == null) {
            tvEstado.setVisibility(View.VISIBLE);
            tvEstado.setText(R.string.sensor_no_disponible);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sensor != null) {
            sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        sensorManager.unregisterListener(this);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        float x = event.values[0];
        float y = event.values[1];
        float z = event.values.length > 2 ? event.values[2] : 0f;

        tvEjeX.setText(getString(R.string.eje_x, x));
        tvEjeY.setText(getString(R.string.eje_y, y));
        tvEjeZ.setText(getString(R.string.eje_z, z));

        String extra = formatExtra(event.values);
        if (extra != null) {
            tvExtra.setVisibility(View.VISIBLE);
            tvExtra.setText(extra);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        String label;
        switch (accuracy) {
            case SensorManager.SENSOR_STATUS_ACCURACY_HIGH:
                label = "Alta";
                break;
            case SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM:
                label = "Media";
                break;
            case SensorManager.SENSOR_STATUS_ACCURACY_LOW:
                label = "Baja";
                break;
            default:
                label = "No confiable";
                break;
        }
        tvPrecision.setText(getString(R.string.precision, label));
    }
}
