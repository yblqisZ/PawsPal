package com.example.pawspal;

import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.Intent;
import android.net.Uri;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import android.location.Address;
import android.location.Geocoder;

public class ViewReportsActivity extends AppCompatActivity {

    private static final String API_URL =
            "http://10.230.53.196/pawspal/get_reports.php";

    private TextView tvTotalReports;
    private TextView tvEmptyReports;

    private EditText etSearchReports;

    private LinearLayout reportContainer;
    private LinearLayout filterContainer;

    private final ExecutorService executorService =
            Executors.newSingleThreadExecutor();

    private final List<JSONObject> reportList = new ArrayList<>();

    private String selectedCategory = "All";

    private final String[] categories = {
            "All",
            "Needs Help",
            "Feeding Spot",
            "Up for Adoption"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_reports);

        // Back button
        ImageButton btnBack = findViewById(R.id.btnBack);

        btnBack.setOnClickListener(v -> finish());

        // Connect XML components
        tvTotalReports = findViewById(R.id.tvTotalReports);
        tvEmptyReports = findViewById(R.id.tvEmptyReports);
        etSearchReports = findViewById(R.id.etSearchReports);

        reportContainer = findViewById(R.id.reportContainer);
        filterContainer = findViewById(R.id.filterContainer);

        // Create category filters
        createCategoryFilters();

        // Search functionality
        etSearchReports.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s,
                    int start,
                    int count,
                    int after
            ) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s,
                    int start,
                    int before,
                    int count
            ) {
                filterReports();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        // Load reports from server
        loadReports();
    }

    // Retrieve reports from PHP server
    private void loadReports() {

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

                if (jsonObject.optBoolean("success", false)) {

                    int total = jsonObject.optInt("total_reports", 0);

                    JSONArray reports =
                            jsonObject.optJSONArray("reports");

                    if (reports == null) {
                        reports = new JSONArray();
                    }

                    JSONArray finalReports = reports;

                    runOnUiThread(() -> {

                        if (!isFinishing() && !isDestroyed()) {

                            tvTotalReports.setText(
                                    String.valueOf(total)
                            );

                            reportList.clear();

                            for (int i = 0; i < finalReports.length(); i++) {

                                JSONObject report =
                                        finalReports.optJSONObject(i);

                                if (report != null) {
                                    reportList.add(report);
                                }
                            }

                            updateCategoryFilters();
                            filterReports();
                        }
                    });

                } else {

                    runOnUiThread(() ->
                            Toast.makeText(
                                    this,
                                    "Unable to retrieve reports.",
                                    Toast.LENGTH_LONG
                            ).show()
                    );
                }

            } catch (Exception e) {

                android.util.Log.e(
                        "PAWSPAL_REPORTS",
                        "Failed to load reports",
                        e
                );

                runOnUiThread(() -> {

                    if (!isFinishing() && !isDestroyed()) {

                        Toast.makeText(
                                this,
                                "Failed to connect to server.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    // Create category filter buttons
    private void createCategoryFilters() {

        filterContainer.removeAllViews();

        for (String category : categories) {

            TextView filterButton = new TextView(this);

            filterButton.setText(getCategoryLabel(category));
            filterButton.setTextSize(12);
            filterButton.setTypeface(null, Typeface.BOLD);
            filterButton.setGravity(Gravity.CENTER);
            filterButton.setPadding(
                    dp(15), dp(10), dp(15), dp(10)
            );

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            dp(40)
                    );

            params.setMargins(0, 0, dp(8), 0);

            filterButton.setLayoutParams(params);

            filterButton.setOnClickListener(v -> {

                selectedCategory = category;

                updateCategoryFilters();
                filterReports();
            });

            filterContainer.addView(filterButton);
        }

        updateCategoryFilters();
    }

    // Update filter button appearance and counts
    private void updateCategoryFilters() {

        for (int i = 0; i < filterContainer.getChildCount(); i++) {

            TextView button =
                    (TextView) filterContainer.getChildAt(i);

            String category = categories[i];

            int count = 0;

            if (category.equals("All")) {

                count = reportList.size();

            } else {

                for (JSONObject report : reportList) {

                    if (report.optString("category", "")
                            .equalsIgnoreCase(category)) {

                        count++;
                    }
                }
            }

            String label = getCategoryIcon(category)
                    + " " + getCategoryLabel(category)
                    + " (" + count + ")";

            button.setText(label);

            GradientDrawable background = new GradientDrawable();

            background.setCornerRadius(dp(25));

            if (selectedCategory.equals(category)) {

                background.setColor(
                        Color.rgb(189, 113, 141)
                );

                button.setTextColor(Color.WHITE);

            } else {

                background.setColor(
                        Color.rgb(245, 233, 235)
                );

                button.setTextColor(
                        Color.rgb(73, 59, 56)
                );
            }

            button.setBackground(background);
        }
    }

    // Filter reports by category and search text
    private void filterReports() {

        reportContainer.removeAllViews();

        String searchText = etSearchReports.getText()
                .toString()
                .trim()
                .toLowerCase(Locale.ROOT);

        int visibleCount = 0;

        for (JSONObject report : reportList) {

            String username =
                    report.optString("username", "Unknown");

            String category =
                    report.optString("category", "Unknown");

            String description =
                    report.optString("description", "");

            String reportId =
                    report.optString("report_id", "");

            boolean matchesCategory =
                    selectedCategory.equals("All") ||
                            category.equalsIgnoreCase(selectedCategory);

            boolean matchesSearch =
                    username.toLowerCase(Locale.ROOT)
                            .contains(searchText) ||

                            description.toLowerCase(Locale.ROOT)
                                    .contains(searchText) ||

                            reportId.toLowerCase(Locale.ROOT)
                                    .contains(searchText);

            if (matchesCategory && matchesSearch) {

                displayReportCard(report);
                visibleCount++;
            }
        }

        if (visibleCount == 0) {

            tvEmptyReports.setVisibility(View.VISIBLE);

            if (reportList.isEmpty()) {

                tvEmptyReports.setText(
                        "No animal reports available yet. 🐾"
                );

            } else {

                tvEmptyReports.setText(
                        "No matching reports found. Try another search. 🐾"
                );
            }

        } else {

            tvEmptyReports.setVisibility(View.GONE);
        }
    }

    // Display individual report card
    private void displayReportCard(JSONObject report) {

        String username =
                report.optString("username", "Unknown");

        String category =
                report.optString("category", "Unknown");

        String description =
                report.optString("description", "");

        String date =
                report.optString("created_at", "");

        String latitude =
                report.optString("latitude", "");

        String longitude =
                report.optString("longitude", "");

        // Main card
        LinearLayout card = new LinearLayout(this);

        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(
                dp(17), dp(17), dp(17), dp(17)
        );

        GradientDrawable cardBackground = new GradientDrawable();

        cardBackground.setColor(Color.WHITE);
        cardBackground.setCornerRadius(dp(16));

        cardBackground.setStroke(
                dp(1),
                Color.rgb(238, 226, 227)
        );

        card.setBackground(cardBackground);
        card.setElevation(dp(2));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.setMargins(0, 0, 0, dp(15));

        card.setLayoutParams(cardParams);

        // Category badge
        TextView categoryView = createTextView(
                getCategoryIcon(category) + "  " + category,
                15,
                true
        );

        categoryView.setTextColor(
                getCategoryColor(category)
        );

        GradientDrawable badgeBackground =
                new GradientDrawable();

        badgeBackground.setColor(
                getCategoryLightColor(category)
        );

        badgeBackground.setCornerRadius(dp(20));

        categoryView.setBackground(badgeBackground);

        categoryView.setPadding(
                dp(12), dp(8), dp(12), dp(8)
        );

        // Username
        TextView usernameView = createTextView(
                "👤  Reported by: " + username,
                14,
                true
        );

        // Description heading
        TextView descriptionHeading = createTextView(
                "Description",
                12,
                true
        );

        descriptionHeading.setTextColor(
                Color.rgb(150, 131, 131)
        );

        // Description content
        TextView descriptionView = createTextView(
                description.isEmpty() ? "No description provided." : description,
                14,
                false
        );

        // Date
        TextView dateView = createTextView(
                "📅  " + date,
                12,
                false
        );

        dateView.setTextColor(
                Color.rgb(117, 105, 102)
        );

        // Location
        TextView locationView = createTextView(
                "📍  Getting location...",
                13,
                true
        );

        locationView.setTextColor(
                Color.rgb(189, 113, 141)
        );

        // Check valid coordinates
        boolean validCoordinates = false;

        try {

            double lat = Double.parseDouble(latitude);
            double lon = Double.parseDouble(longitude);

            validCoordinates =
                    lat >= -90 && lat <= 90 &&
                            lon >= -180 && lon <= 180 &&
                            !(lat == 0 && lon == 0);

        } catch (Exception e) {
            validCoordinates = false;
        }

        final boolean hasValidCoordinates = validCoordinates;

        if (!hasValidCoordinates) {

            locationView.setText(
                    "📍  Location unavailable"
            );

            locationView.setTextColor(
                    Color.rgb(150, 131, 131)
            );

        } else {

            // Open Google Maps when clicked
            locationView.setOnClickListener(v -> {

                String mapUrl =
                        "https://www.google.com/maps/search/?api=1&query="
                                + latitude + "," + longitude;

                Intent mapIntent = new Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse(mapUrl)
                );

                startActivity(mapIntent);
            });

            // Get location name in background
            executorService.execute(() -> {

                String locationName =
                        getLocationName(latitude, longitude);

                runOnUiThread(() -> {

                    if (!isFinishing() && !isDestroyed()) {

                        locationView.setText(
                                "📍  " + locationName
                        );
                    }
                });
            });
        }

        // Spacing
        usernameView.setPadding(
                0, dp(15), 0, dp(10)
        );

        descriptionHeading.setPadding(
                0, dp(5), 0, dp(5)
        );

        descriptionView.setPadding(
                0, 0, 0, dp(12)
        );

        dateView.setPadding(
                0, dp(5), 0, dp(7)
        );

        locationView.setPadding(
                0, dp(5), 0, 0
        );

        // Add views to card
        card.addView(categoryView);
        card.addView(usernameView);
        card.addView(descriptionHeading);
        card.addView(descriptionView);
        card.addView(dateView);
        card.addView(locationView);

        // Add card to report list
        reportContainer.addView(card);
    }

    // Create TextView
    private TextView createTextView(
            String text,
            int size,
            boolean bold
    ) {

        TextView textView = new TextView(this);

        textView.setText(text);
        textView.setTextSize(size);

        textView.setTextColor(
                Color.rgb(73, 59, 56)
        );

        textView.setGravity(Gravity.START);
        textView.setLineSpacing(dp(3), 1.0f);

        if (bold) {
            textView.setTypeface(null, Typeface.BOLD);
        }

        return textView;
    }

    // Reverse geocoding
    private String getLocationName(
            String latitude,
            String longitude
    ) {

        try {

            double lat = Double.parseDouble(latitude);
            double lon = Double.parseDouble(longitude);

            Geocoder geocoder = new Geocoder(
                    getApplicationContext(),
                    Locale.ENGLISH
            );

            if (!Geocoder.isPresent()) {
                return "Geocoder unavailable";
            }

            List<Address> addresses =
                    geocoder.getFromLocation(lat, lon, 1);

            if (addresses != null && !addresses.isEmpty()) {

                Address address = addresses.get(0);

                String area = address.getSubLocality();

                if (area == null || area.isEmpty()) {
                    area = address.getLocality();
                }

                if (area == null || area.isEmpty()) {
                    area = address.getSubAdminArea();
                }

                String state = address.getAdminArea();
                String country = address.getCountryName();

                StringBuilder result = new StringBuilder();

                if (area != null && !area.isEmpty()) {
                    result.append(area);
                }

                if (state != null && !state.isEmpty()
                        && !state.equals(area)) {

                    if (result.length() > 0) {
                        result.append(", ");
                    }

                    result.append(state);
                }

                if (country != null && !country.isEmpty()) {

                    if (result.length() > 0) {
                        result.append(", ");
                    }

                    result.append(country);
                }

                if (result.length() > 0) {
                    return result.toString();
                }
            }

        } catch (Exception e) {

            android.util.Log.e(
                    "PAWSPAL_GEOCODER",
                    "Reverse geocoding failed",
                    e
            );
        }

        return "Address unavailable";
    }

    // Category label
    private String getCategoryLabel(String category) {

        if (category.equals("All")) {
            return "All Reports";
        }

        return category;
    }

    // Category icons
    private String getCategoryIcon(String category) {

        switch (category.toLowerCase(Locale.ROOT)) {

            case "needs help":
                return "❤️";

            case "feeding spot":
                return "🍚";

            case "up for adoption":
                return "🏠";

            default:
                return "🐾";
        }
    }

    // Category text colours
    private int getCategoryColor(String category) {

        switch (category.toLowerCase(Locale.ROOT)) {

            case "needs help":
                return Color.rgb(190, 78, 100);

            case "feeding spot":
                return Color.rgb(145, 112, 42);

            case "up for adoption":
                return Color.rgb(82, 120, 77);

            default:
                return Color.rgb(73, 59, 56);
        }
    }

    // Category background colours
    private int getCategoryLightColor(String category) {

        switch (category.toLowerCase(Locale.ROOT)) {

            case "needs help":
                return Color.rgb(249, 224, 227);

            case "feeding spot":
                return Color.rgb(248, 237, 207);

            case "up for adoption":
                return Color.rgb(227, 239, 223);

            default:
                return Color.rgb(243, 220, 229);
        }
    }

    // Convert dp to pixels
    private int dp(int value) {

        return (int) (
                value * getResources()
                        .getDisplayMetrics().density + 0.5f
        );
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executorService.shutdown();
    }
}
