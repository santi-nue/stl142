package com.example.rhinojs;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import org.mozilla.javascript.Context;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS = "rhino_prefs";
    private static final String KEY_URI = "last_js_uri";

    private JsCanvasView canvas;
    private TextView status;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final ActivityResultLauncher<String[]> pickJs =
            registerForActivityResult(
                    new ActivityResultContracts.OpenDocument(),
                    uri -> {
                        if (uri == null) return;

                        try {
                            getContentResolver().takePersistableUriPermission(
                                    uri,
                                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                            );
                        } catch (SecurityException ignored) {
                            // Some providers do not support persistable permissions.
                        }

                        getSharedPreferences(PREFS, MODE_PRIVATE)
                                .edit()
                                .putString(KEY_URI, uri.toString())
                                .apply();

                        loadAndRun(uri);
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        canvas = findViewById(R.id.canvas);
        status = findViewById(R.id.status);
        Button pickButton = findViewById(R.id.pickButton);

        pickButton.setOnClickListener(v ->
                pickJs.launch(new String[]{
                        "text/javascript",
                        "application/javascript",
                        "text/plain",
                        "*/*"
                })
        );

        String savedUri = getSharedPreferences(PREFS, MODE_PRIVATE)
                .getString(KEY_URI, null);

        if (savedUri != null) {
            loadAndRun(Uri.parse(savedUri));
        }
    }

    private void loadAndRun(Uri uri) {
        status.setText("Loading " + uri.getLastPathSegment() + " ...");

        executor.execute(() -> {
            try {
                String source = readText(uri);
                runRhino(source, uri.toString());

                runOnUiThread(() ->
                        status.setText("Running: " + uri.getLastPathSegment()));
            } catch (Exception e) {
                runOnUiThread(() -> {
                    status.setText("Error: " + e.getMessage());
                    Toast.makeText(
                            this,
                            e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
            }
        });
    }

    private String readText(Uri uri) throws Exception {
        StringBuilder sb = new StringBuilder();

        try (InputStream in = getContentResolver().openInputStream(uri);
             BufferedReader reader = new BufferedReader(
                     new InputStreamReader(in, StandardCharsets.UTF_8))) {

            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
        }

        return sb.toString();
    }

    private void runRhino(String source, String fileName) {
        Context rhino = Context.enter();

        // Do not generate JVM bytecode on Android.
        rhino.setOptimizationLevel(-1);

        try {
            Scriptable scope = rhino.initStandardObjects();

            // Expose the Android View as the JS object "gfx".
            ScriptableObject.putProperty(
                    scope,
                    "gfx",
                    Context.javaToJS(canvas, scope)
            );

            rhino.evaluateString(scope, source, fileName, 1, null);
        } finally {
            Context.exit();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
