package com.example.pawspal;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity implements OnMapReadyCallback {

    private GoogleMap googleMap;
    private LocationManager locationManager;

    private static final int LOCATION_PERMISSION_REQUEST = 100;

    // PHP API URL
    private static final String API_URL =
            "http://10.230.53.196/pawspal/get_reports.php";

    // Background thread for API connection
    private final ExecutorService executorService =
            Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // Refresh Map Button
        findViewById(R.id.btnRefreshMap).setOnClickListener(v -> {

            if (googleMap != null) {

                // Remove existing animal markers
                googleMap.clear();

                // Load the latest animal reports from MySQL
                loadAnimalReports();

                Toast.makeText(MainActivity.this,
                        "Refreshing animal reports...",
                        Toast.LENGTH_SHORT).show();

            } else {

                Toast.makeText(MainActivity.this,
                        "Map is not ready yet.",
                        Toast.LENGTH_SHORT).show();
            }
        });

        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);

        // Initialize Google Map
        SupportMapFragment mapFragment =
                (SupportMapFragment) getSupportFragmentManager()
                        .findFragmentById(R.id.map);

        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        // Report button
        findViewById(R.id.btnReport).setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ReportActivity.class);
            startActivity(intent);
        });

        // Bottom navigation Report
        findViewById(R.id.navReport).setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ReportActivity.class);
            startActivity(intent);
        });

        findViewById(R.id.navReports).setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ViewReportsActivity.class);
            startActivity(intent);
        });

        // Bottom navigation About
        findViewById(R.id.navAbout).setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AboutActivity.class);
            startActivity(intent);
        });

        // Window insets
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main), (v, insets) -> {

                    Insets systemBars =
                            insets.getInsets(WindowInsetsCompat.Type.systemBars());

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                }
        );
    }

    // Check and request location permission
    private void checkLocationPermission() {

        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {

            enableMyLocation();

        } else {

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    LOCATION_PERMISSION_REQUEST
            );
        }
    }

    // Handle user's permission decision
    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode, permissions, grantResults);

        if (requestCode == LOCATION_PERMISSION_REQUEST) {

            if (grantResults.length > 0 &&
                    (grantResults[0] == PackageManager.PERMISSION_GRANTED ||
                            (grantResults.length > 1 &&
                                    grantResults[1] == PackageManager.PERMISSION_GRANTED))) {

                enableMyLocation();

            } else {

                Toast.makeText(
                        this,
                        "Location permission is required to show your location.",
                        Toast.LENGTH_LONG
                ).show();
            }
        }
    }

    // Enable current location on Google Map
    private void enableMyLocation() {

        if (googleMap == null) {
            return;
        }

        if (ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {

            return;
        }

        try {
            googleMap.setMyLocationEnabled(true);
            getCurrentLocation();

        } catch (SecurityException e) {
            Log.e("PawsPal", "Location permission error", e);
        }
    }

    // Get current device location
    private void getCurrentLocation() {

        try {

            Location location = null;

            if (ActivityCompat.checkSelfPermission(
                    this, Manifest.permission.ACCESS_FINE_LOCATION)
                    != PackageManager.PERMISSION_GRANTED
                    && ActivityCompat.checkSelfPermission(
                    this, Manifest.permission.ACCESS_COARSE_LOCATION)
                    != PackageManager.PERMISSION_GRANTED) {

                return;
            }

            // Try GPS location first
            if (locationManager.isProviderEnabled(
                    LocationManager.GPS_PROVIDER)) {

                location = locationManager.getLastKnownLocation(
                        LocationManager.GPS_PROVIDER);
            }

            // Try network location if GPS is unavailable
            if (location == null &&
                    locationManager.isProviderEnabled(
                            LocationManager.NETWORK_PROVIDER)) {

                location = locationManager.getLastKnownLocation(
                        LocationManager.NETWORK_PROVIDER);
            }

            if (location != null) {

                LatLng currentLocation = new LatLng(
                        location.getLatitude(),
                        location.getLongitude()
                );

                googleMap.animateCamera(
                        CameraUpdateFactory.newLatLngZoom(
                                currentLocation, 15f)
                );

            } else {

                Toast.makeText(
                        this,
                        "Getting your location... Please wait.",
                        Toast.LENGTH_SHORT
                ).show();

                requestNewLocation();
            }

        } catch (SecurityException e) {
            Log.e("PawsPal", "Unable to get current location", e);
        }
    }

    // Request a fresh location if no previous location is available
    private void requestNewLocation() {

        if (ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {

            return;
        }

        try {

            LocationListener locationListener = new LocationListener() {

                @Override
                public void onLocationChanged(Location location) {

                    LatLng currentLocation = new LatLng(
                            location.getLatitude(),
                            location.getLongitude()
                    );

                    googleMap.animateCamera(
                            CameraUpdateFactory.newLatLngZoom(
                                    currentLocation, 15f)
                    );

                    locationManager.removeUpdates(this);
                }
            };

            if (locationManager.isProviderEnabled(
                    LocationManager.GPS_PROVIDER)) {

                locationManager.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER,
                        1000,
                        5,
                        locationListener
                );

            } else if (locationManager.isProviderEnabled(
                    LocationManager.NETWORK_PROVIDER)) {

                locationManager.requestLocationUpdates(
                        LocationManager.NETWORK_PROVIDER,
                        1000,
                        5,
                        locationListener
                );

            } else {

                Toast.makeText(
                        this,
                        "Please enable your device location.",
                        Toast.LENGTH_LONG
                ).show();
            }

        } catch (SecurityException e) {
            Log.e("PawsPal", "Unable to request new location", e);
        }
    }

    // Display Google Map
    @Override
    public void onMapReady(GoogleMap googleMap) {

        this.googleMap = googleMap;

        // Initial map position: Malaysia
        LatLng malaysia = new LatLng(4.2105, 101.9758);

        googleMap.moveCamera(
                CameraUpdateFactory.newLatLngZoom(malaysia, 6f)
        );

        // Load animal reports from PHP API
        loadAnimalReports();

        // Check location permission after map is ready
        checkLocationPermission();
    }

    // Fetch reports from MySQL through PHP API
    private void loadAnimalReports() {

        executorService.execute(() -> {

            HttpURLConnection connection = null;

            try {

                URL url = new URL(API_URL);

                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream())
                );

                StringBuilder response = new StringBuilder();
                String line;

                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }

                reader.close();

                JSONObject jsonObject =
                        new JSONObject(response.toString());

                if (jsonObject.getBoolean("success")) {

                    JSONArray reports =
                            jsonObject.getJSONArray("reports");

                    runOnUiThread(() -> displayAnimalMarkers(reports));

                } else {

                    runOnUiThread(() ->
                            Toast.makeText(
                                    MainActivity.this,
                                    "Unable to retrieve animal reports.",
                                    Toast.LENGTH_LONG
                            ).show()
                    );
                }

            } catch (Exception e) {

                Log.e("PawsPal", "Failed to load animal reports", e);

                runOnUiThread(() ->
                        Toast.makeText(
                                MainActivity.this,
                                "Failed to connect to server. Check your connection.",
                                Toast.LENGTH_LONG
                        ).show()
                );

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    // Display animal reports as Google Map markers
    private void displayAnimalMarkers(JSONArray reports) {

        if (googleMap == null) {
            return;
        }

        // Clear previous markers before refreshing
        googleMap.clear();

        int markerCount = 0;

        try {

            for (int i = 0; i < reports.length(); i++) {

                JSONObject report = reports.getJSONObject(i);

                String username = report.optString("username", "Unknown");
                String category = report.optString("category", "Unknown");
                String description = report.optString("description", "");
                String date = report.optString("created_at", "");

                double latitude = report.getDouble("latitude");
                double longitude = report.getDouble("longitude");

                // Skip invalid coordinates
                if (latitude < -90 || latitude > 90 ||
                        longitude < -180 || longitude > 180 ||
                        (latitude == 0 && longitude == 0)) {

                    continue;
                }

                LatLng reportLocation = new LatLng(latitude, longitude);

                float markerColor;

                // Different marker colours for each category
                switch (category) {

                    case "Needs Help":
                        markerColor = BitmapDescriptorFactory.HUE_RED;
                        break;

                    case "Feeding Spot":
                        markerColor = BitmapDescriptorFactory.HUE_YELLOW;
                        break;

                    case "Up for Adoption":
                        markerColor = BitmapDescriptorFactory.HUE_GREEN;
                        break;

                    default:
                        markerColor = BitmapDescriptorFactory.HUE_AZURE;
                        break;
                }

                String title = category + " - " + username;
                String snippet = description + "\nDate: " + date;

                googleMap.addMarker(
                        new MarkerOptions()
                                .position(reportLocation)
                                .title(title)
                                .snippet(snippet)
                                .icon(BitmapDescriptorFactory.defaultMarker(markerColor))
                );

                markerCount++;
            }

            Log.d("PawsPal", "Markers displayed: " + markerCount);

        } catch (Exception e) {
            Log.e("PawsPal", "Error displaying animal markers", e);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executorService.shutdown();
    }
}
