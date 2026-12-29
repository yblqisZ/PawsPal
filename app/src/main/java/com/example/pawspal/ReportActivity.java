package com.example.pawspal;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;



public class ReportActivity extends AppCompatActivity {

    private static final String TAG = "PAWSPAL";

    // PHP API URL
    private static final String API_URL =
            "http://10.230.53.196/pawspal/submit_report.php";

    // Location permission
    private static final int LOCATION_PERMISSION_REQUEST = 100;

    // Form components
    private EditText etUsername;
    private EditText etDescription;
    private RadioGroup rgCategory;
    private Button btnSubmitReport;

    // Location components
    private Button btnGetLocation;
    private TextView tvLocation;
    private LocationManager locationManager;

    // Coordinates
    private double currentLatitude = 0.0;
    private double currentLongitude = 0.0;

    // Background network thread
    private final ExecutorService networkExecutor =
            Executors.newSingleThreadExecutor();


    // ==========================================
    // ON CREATE
    // ==========================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_report);

        ImageButton btnBack = findViewById(R.id.btnBack);

        btnBack.setOnClickListener(v -> finish());

        // Connect XML components
        etUsername = findViewById(R.id.etUsername);
        etDescription = findViewById(R.id.etDescription);
        rgCategory = findViewById(R.id.rgCategory);
        btnSubmitReport = findViewById(R.id.btnSubmitReport);

        btnGetLocation = findViewById(R.id.btnGetLocation);
        tvLocation = findViewById(R.id.tvLocation);

        // Initialize location manager
        locationManager =
                (LocationManager) getSystemService(LOCATION_SERVICE);

        // Get location button
        btnGetLocation.setOnClickListener(v ->
                checkLocationPermission()
        );

        // Submit report button
        btnSubmitReport.setOnClickListener(v ->
                submitReport()
        );

        // Window insets
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main), (v, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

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


    // ==========================================
    // LOCATION PERMISSION
    // ==========================================

    private void checkLocationPermission() {

        boolean finePermission =
                ActivityCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        boolean coarsePermission =
                ActivityCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        if (finePermission || coarsePermission) {

            getCurrentLocation();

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


    // ==========================================
    // PERMISSION RESULT
    // ==========================================

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults
    ) {

        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        if (requestCode == LOCATION_PERMISSION_REQUEST) {

            boolean granted = false;

            for (int result : grantResults) {

                if (result == PackageManager.PERMISSION_GRANTED) {
                    granted = true;
                    break;
                }
            }

            if (granted) {

                getCurrentLocation();

            } else {

                Toast.makeText(
                        this,
                        "Location permission denied.",
                        Toast.LENGTH_SHORT
                ).show();
            }
        }
    }


    // ==========================================
    // GET CURRENT LOCATION
    // ==========================================

    private void getCurrentLocation() {

        try {

            boolean finePermission =
                    ActivityCompat.checkSelfPermission(
                            this,
                            Manifest.permission.ACCESS_FINE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED;

            String provider = finePermission
                    ? LocationManager.GPS_PROVIDER
                    : LocationManager.NETWORK_PROVIDER;

            if (!locationManager.isProviderEnabled(provider)) {

                Toast.makeText(
                        this,
                        "Please enable your device location.",
                        Toast.LENGTH_LONG
                ).show();

                return;
            }

            Location location =
                    locationManager.getLastKnownLocation(provider);

            if (location != null) {

                currentLatitude = location.getLatitude();
                currentLongitude = location.getLongitude();

                tvLocation.setText(
                        "Latitude: " + currentLatitude +
                                "\nLongitude: " + currentLongitude
                );

                Log.d(TAG, "Latitude: " + currentLatitude);
                Log.d(TAG, "Longitude: " + currentLongitude);

                Toast.makeText(
                        this,
                        "Location detected successfully!",
                        Toast.LENGTH_SHORT
                ).show();

            } else {

                tvLocation.setText(
                        "No recent location available. Please try again."
                );

                Toast.makeText(
                        this,
                        "Unable to retrieve location.",
                        Toast.LENGTH_SHORT
                ).show();
            }

        } catch (SecurityException e) {

            Log.e(TAG, "Location permission error", e);

            Toast.makeText(
                    this,
                    "Location permission is required.",
                    Toast.LENGTH_SHORT
            ).show();

        } catch (Exception e) {

            Log.e(TAG, "Location error", e);

            Toast.makeText(
                    this,
                    "Unable to get current location.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }


    // ==========================================
    // VALIDATE AND SUBMIT REPORT
    // ==========================================

    private void submitReport() {

        String username =
                etUsername.getText().toString().trim();

        String description =
                etDescription.getText().toString().trim();

        int selectedCategoryId =
                rgCategory.getCheckedRadioButtonId();


        // Validate username
        if (username.isEmpty()) {

            etUsername.setError("Please enter your name.");
            etUsername.requestFocus();

            return;
        }


        // Validate category
        if (selectedCategoryId == -1) {

            Toast.makeText(
                    this,
                    "Please select a category.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }


        RadioButton selectedRadioButton =
                findViewById(selectedCategoryId);

        if (selectedRadioButton == null) {

            Toast.makeText(
                    this,
                    "Invalid category selection.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }


        String selectedText =
                selectedRadioButton.getText().toString();

        final String category;

        if (selectedText.contains("Needs Help")) {

            category = "Needs Help";

        } else if (selectedText.contains("Feeding Spot")) {

            category = "Feeding Spot";

        } else if (selectedText.contains("Up for Adoption")) {

            category = "Up for Adoption";

        } else {

            Toast.makeText(
                    this,
                    "Invalid report category.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }


        // Validate description
        if (description.isEmpty()) {

            etDescription.setError(
                    "Please describe the animal."
            );

            etDescription.requestFocus();

            return;
        }


        // Validate location
        if (currentLatitude == 0.0 &&
                currentLongitude == 0.0) {

            Toast.makeText(
                    this,
                    "Please get your current location first.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }


        // Disable button during submission
        btnSubmitReport.setEnabled(false);

        Toast.makeText(
                this,
                "Submitting your animal report...",
                Toast.LENGTH_SHORT
        ).show();


        // Send report to PHP
        sendReportToServer(
                username,
                category,
                description,
                currentLatitude,
                currentLongitude
        );
    }


    // ==========================================
    // SEND REPORT TO PHP AND MYSQL
    // ==========================================

    private void sendReportToServer(
            String username,
            String category,
            String description,
            double latitude,
            double longitude
    ) {

        networkExecutor.execute(() -> {

            HttpURLConnection connection = null;

            try {

                Log.d(TAG, "Connecting to: " + API_URL);

                // Create URL
                URL url = new URL(API_URL);

                // Open connection
                connection =
                        (HttpURLConnection) url.openConnection();


                // ==================================
                // REQUEST CONFIGURATION
                // ==================================

                connection.setRequestMethod("POST");

                connection.setConnectTimeout(20000);
                connection.setReadTimeout(20000);

                connection.setDoInput(true);
                connection.setDoOutput(true);
                connection.setUseCaches(false);

                connection.setRequestProperty(
                        "Content-Type",
                        "application/json; charset=UTF-8"
                );

                connection.setRequestProperty(
                        "Accept",
                        "application/json"
                );


                // ==================================
                // PREPARE JSON DATA
                // ==================================

                JSONObject jsonData = new JSONObject();

                jsonData.put("username", username);
                jsonData.put("category", category);
                jsonData.put("description", description);
                jsonData.put("latitude", latitude);
                jsonData.put("longitude", longitude);

                byte[] requestBody =
                        jsonData.toString().getBytes(
                                StandardCharsets.UTF_8
                        );

                Log.d(TAG, "Sending JSON: " + jsonData);


                // Set request body length
                connection.setFixedLengthStreamingMode(
                        requestBody.length
                );


                // ==================================
                // SEND JSON TO PHP
                // ==================================

                // getOutputStream() establishes connection
                try (OutputStream outputStream =
                             connection.getOutputStream()) {

                    Log.d(TAG, "Connection established!");

                    outputStream.write(requestBody);
                    outputStream.flush();

                    Log.d(TAG, "JSON successfully sent!");
                }


                // ==================================
                // GET HTTP RESPONSE
                // ==================================

                int responseCode =
                        connection.getResponseCode();

                Log.d(
                        TAG,
                        "HTTP Response Code: " + responseCode
                );


                InputStream inputStream;

                if (responseCode >= 200 &&
                        responseCode < 300) {

                    inputStream = connection.getInputStream();

                } else {

                    inputStream = connection.getErrorStream();
                }


                if (inputStream == null) {

                    throw new Exception(
                            "Empty server response. HTTP " +
                                    responseCode
                    );
                }


                // ==================================
                // READ PHP RESPONSE
                // ==================================

                StringBuilder response =
                        new StringBuilder();

                try (BufferedReader reader =
                             new BufferedReader(
                                     new InputStreamReader(
                                             inputStream,
                                             StandardCharsets.UTF_8
                                     )
                             )) {

                    String line;

                    while ((line = reader.readLine()) != null) {

                        response.append(line);
                    }
                }


                Log.d(
                        TAG,
                        "Server Response: " + response
                );


                // ==================================
                // CONVERT RESPONSE TO JSON
                // ==================================

                JSONObject responseJson =
                        new JSONObject(response.toString());

                boolean success =
                        responseJson.optBoolean("success", false);

                String message =
                        responseJson.optString(
                                "message",
                                "Unknown server response."
                        );

                int reportId =
                        responseJson.optInt("report_id", -1);


                Log.d(TAG, "Submission success: " + success);
                Log.d(TAG, "Report ID: " + reportId);


                // ==================================
                // UPDATE USER INTERFACE
                // ==================================

                runOnUiThread(() -> {

                    btnSubmitReport.setEnabled(true);

                    Toast.makeText(
                            ReportActivity.this,
                            message,
                            Toast.LENGTH_LONG
                    ).show();


                    if (success) {

                        Log.d(
                                TAG,
                                "Animal report saved successfully!"
                        );

                        // Clear username
                        etUsername.setText("");

                        // Clear description
                        etDescription.setText("");

                        // Clear selected category
                        rgCategory.clearCheck();

                        // Reset coordinates
                        currentLatitude = 0.0;
                        currentLongitude = 0.0;

                        // Reset location text
                        tvLocation.setText(
                                "Location not detected yet"
                        );
                    }
                });


            } catch (Exception e) {

                Log.e(
                        TAG,
                        "Report submission failed!",
                        e
                );

                String errorMessage =
                        e.getMessage() != null
                                ? e.getMessage()
                                : "Unknown connection error.";


                runOnUiThread(() -> {

                    btnSubmitReport.setEnabled(true);

                    Toast.makeText(
                            ReportActivity.this,
                            "Submission failed: " + errorMessage,
                            Toast.LENGTH_LONG
                    ).show();
                });


            } finally {

                if (connection != null) {

                    connection.disconnect();

                    Log.d(TAG, "Connection closed.");
                }
            }
        });
    }


    // ==========================================
    // CLOSE BACKGROUND THREAD
    // ==========================================

    @Override
    protected void onDestroy() {

        super.onDestroy();

        networkExecutor.shutdown();

        Log.d(TAG, "Network executor shutdown.");
    }
}
