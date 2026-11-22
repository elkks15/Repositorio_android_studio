package com.example.sensoresynavdrawer;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

public class GpsActivity extends AppCompatActivity {

    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private TextView tvLatitud;
    private TextView tvLongitud;
    private TextView tvAltitud;
    private TextView tvPrecision;
    private TextView tvProveedor;
    private TextView tvEstado;
    private Button btnPermiso;

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                boolean fine = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION));
                boolean coarse = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION));
                if (fine || coarse) {
                    btnPermiso.setVisibility(View.GONE);
                    tvEstado.setText(R.string.gps_esperando);
                    iniciarUbicacion();
                } else {
                    tvEstado.setText(R.string.gps_sin_permiso);
                    btnPermiso.setVisibility(View.VISIBLE);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gps);

        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvLatitud = findViewById(R.id.tv_latitud);
        tvLongitud = findViewById(R.id.tv_longitud);
        tvAltitud = findViewById(R.id.tv_altitud);
        tvPrecision = findViewById(R.id.tv_precision_gps);
        tvProveedor = findViewById(R.id.tv_proveedor);
        tvEstado = findViewById(R.id.tv_estado);
        btnPermiso = findViewById(R.id.btn_permiso);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                Location location = locationResult.getLastLocation();
                if (location != null) {
                    mostrarUbicacion(location);
                }
            }
        };

        btnPermiso.setOnClickListener(v -> solicitarPermisos());

        if (tienePermiso()) {
            tvEstado.setText(R.string.gps_esperando);
            iniciarUbicacion();
        } else {
            tvEstado.setText(R.string.gps_sin_permiso);
            btnPermiso.setVisibility(View.VISIBLE);
            solicitarPermisos();
        }
    }

    private boolean tienePermiso() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void solicitarPermisos() {
        permissionLauncher.launch(new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
        });
    }

    @SuppressWarnings("MissingPermission")
    private void iniciarUbicacion() {
        if (!tienePermiso()) {
            return;
        }

        LocationRequest request = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000L)
                .setMinUpdateIntervalMillis(1000L)
                .build();

        fusedLocationClient.requestLocationUpdates(request, locationCallback, getMainLooper());

        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        mostrarUbicacion(location);
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error al obtener ubicación", Toast.LENGTH_SHORT).show());
    }

    private void mostrarUbicacion(Location location) {
        tvLatitud.setText(getString(R.string.gps_latitud, location.getLatitude()));
        tvLongitud.setText(getString(R.string.gps_longitud, location.getLongitude()));
        tvAltitud.setText(getString(R.string.gps_altitud, location.getAltitude()));
        tvPrecision.setText(getString(R.string.gps_precision, location.getAccuracy()));
        String proveedor = location.getProvider() != null ? location.getProvider() : "fused";
        tvProveedor.setText(getString(R.string.gps_proveedor, proveedor));
        tvEstado.setText("Ubicación actualizada");
    }

    @Override
    protected void onPause() {
        super.onPause();
        fusedLocationClient.removeLocationUpdates(locationCallback);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (tienePermiso()) {
            iniciarUbicacion();
        }
    }
}
