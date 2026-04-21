package com.example.java_gui;

import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.net.Uri;
import android.opengl.GLSurfaceView;
import android.os.Bundle;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import android.util.Log;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.google.android.material.snackbar.Snackbar;

import net.openid.appauth.AuthorizationException;
import net.openid.appauth.AuthorizationRequest;
import net.openid.appauth.AuthorizationResponse;
import net.openid.appauth.AuthorizationService;
import net.openid.appauth.AuthorizationServiceConfiguration;
import net.openid.appauth.ResponseTypeValues;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.ProtocolException;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public class MainActivity extends AppCompatActivity {
    private EditText inputField;
    private TextView outputText;
    private ActivityResultLauncher<Intent> authLauncher;
    private GLSurfaceView glSurfaceView;
    private TouchTracker touchTracker;
    private static final long LONG_PRESS_THRESHOLD = 500; // 500ms

    private VideoPlayerManager videoPlayer;
    private int[] location = new int[2];

    private OnBackPressedCallback backCallback;

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_A:
                Log.d("Keyboard", "A pressed");
                return true;
            case KeyEvent.KEYCODE_ENTER:
                Log.d("Keyboard", "Enter pressed");
                return true;
            default:
                Log.d("Keyboard", "Key: " + keyCode + " pressed");
                return super.onKeyDown(keyCode, event);
        }
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        Log.d("Keyboard", "Key released: " + keyCode);
        return super.onKeyUp(keyCode, event);
    }
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();

        MotionEvent copy = MotionEvent.obtain(event);
        glSurfaceView.queueEvent(() -> {
            touchTracker.updateTouch(copy);
            copy.recycle();
        });
        // Check touch states
        return true;
    }


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Create a GLSurfaceView
        glSurfaceView = new GLSurfaceView(this);

        // Set OpenGL ES version (2.0 in this example)
        glSurfaceView.setEGLContextClientVersion(2);

        touchTracker = new TouchTracker();


        // Initialize video player
        videoPlayer = new VideoPlayerManager(this);
        videoPlayer.setFrameListener(() -> {
            // Request render when new frame arrives (for RENDERMODE_WHEN_DIRTY)
            if (glSurfaceView != null) {
                glSurfaceView.requestRender();
            }
        });
        videoPlayer.createPlayerOnMainThread();



        inputField = new EditText(this);

        MyGLRenderer gl = new MyGLRenderer(this,  glSurfaceView, videoPlayer, touchTracker, inputField);
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                glSurfaceView.queueEvent(() -> {
                    gl.gui.pop_nav_screen(gl.gui.cur_nav);
                });

            }
        });
        glSurfaceView.setRenderer(gl);
       // Get the location of the view after layout
        glSurfaceView.post(() -> {
            glSurfaceView.getLocationOnScreen(location);
            int viewX = location[0];
            int viewY = location[1]; // This includes status bar and title bar
            int width = glSurfaceView.getWidth();
            int height = glSurfaceView.getHeight();

            // Account for status bar and action bar
            Rect visibleFrame = new Rect();
            glSurfaceView.getWindowVisibleDisplayFrame(visibleFrame);

            // The actual drawable area might be smaller due to status bar
            int drawableY = visibleFrame.top;
            int drawableHeight = visibleFrame.height();


            touchTracker.setViewBounds(
                    viewX,
                    drawableY,  // Use visible frame top instead of view top
                    width,
                    drawableHeight
            );
        });




        // Set the view as the content view
        setContentView(glSurfaceView);

        inputField.setAlpha(0f);
        inputField.setFocusable(true);
        inputField.setFocusableInTouchMode(true);
        /*
        inputField.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                String text = s.toString();

                Log.i("KEYBOARD", "text = " + text);

                // send text to your GUI system
                //myGuiSystem.onTextInput(text);
            }
        });
         */

        FrameLayout.LayoutParams params =
                new FrameLayout.LayoutParams(1, 1);
        inputField.setLayoutParams(params);

        FrameLayout root = findViewById(android.R.id.content);
        root.addView(inputField);
        inputField.post(() -> {
            Log.i("KEYBOARD", "attached: " + inputField.isAttachedToWindow());

            inputField.requestFocus();

            InputMethodManager imm =
                    (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);

            imm.showSoftInput(inputField, InputMethodManager.SHOW_IMPLICIT);
        });
        AtomicBoolean lastKeyboardVisible = new AtomicBoolean(false);

        root.getViewTreeObserver().addOnGlobalLayoutListener(() -> {

            Rect r = new Rect();
            root.getWindowVisibleDisplayFrame(r);

            int screenHeight = root.getRootView().getHeight();
            int keypadHeight = screenHeight - r.bottom;

            boolean keyboardVisible = keypadHeight > screenHeight * 0.15;

            Log.i("GLOBAL_LAYOUT", "visible = " + keyboardVisible + " keyboard_showing " + gl.keyboard_showing);
            if(lastKeyboardVisible.get() && !keyboardVisible && gl.keyboard_showing) {
                gl.closeKeyboard();
            }
            //gl.keyboard_showing = keyboardVisible;
            lastKeyboardVisible.set(keyboardVisible);

        });

                /*
        AuthorizationServiceConfiguration config =
                new AuthorizationServiceConfiguration(
                        Uri.parse("https://accounts.google.com/o/oauth2/v2/auth"),
                        Uri.parse("https://oauth2.googleapis.com/token")
                );
        AuthorizationRequest request =
                new AuthorizationRequest.Builder(
                        config,
                        "19351242733-4nlhap0q50j3ejadjb05gkhvjs0da4kc.apps.googleusercontent.com",
                        ResponseTypeValues.CODE,
                        Uri.parse("com.googleusercontent.apps.19351242733-4nlhap0q50j3ejadjb05gkhvjs0da4kc:/")
                )
                        .setScopes(
                                "openid",
                                "profile",
                                "email",
                                "https://www.googleapis.com/auth/gmail.readonly"
                        )
                        .build();

        authLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {

                    Intent data = result.getData();

                    if (data != null) {

                        AuthorizationResponse response =
                                AuthorizationResponse.fromIntent(data);

                        AuthorizationException ex =
                                AuthorizationException.fromIntent(data);

                        if (response != null) {

                            AuthorizationService authService =
                                    new AuthorizationService(this);

                            authService.performTokenRequest(
                                    response.createTokenExchangeRequest(),
                                    (tokenResponse, exception) -> {

                                        if (tokenResponse != null) {
                                            String accessToken = tokenResponse.accessToken;
                                            assert accessToken != null;
                                            Log.i("TOKEN", accessToken);

                                            ExecutorService executor = Executors.newSingleThreadExecutor();

                                            executor.execute(() -> {
                                                // network code here
                                                try {
                                                    URL url = new URL("https://gmail.googleapis.com/gmail/v1/users/me/messages/19ced40571d286ed");

                                                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();

                                                    conn.setRequestProperty("Authorization", "Bearer " + accessToken);
                                                    conn.setRequestMethod("GET");
                                                    int code = conn.getResponseCode();
                                                    Log.i("HTTP", "code = " + code);


                                                    BufferedReader reader = new BufferedReader(
                                                            new InputStreamReader(conn.getInputStream())
                                                    );

                                                    String line;
                                                    StringBuilder res = new StringBuilder();

                                                    while ((line = reader.readLine()) != null) {
                                                        res.append(line);
                                                    }

                                                    reader.close();

                                                    Log.i("GMAIL", res.toString());
                                                } catch (ProtocolException e) {
                                                    throw new RuntimeException(e);
                                                } catch (MalformedURLException e) {
                                                    throw new RuntimeException(e);
                                                } catch (IOException e) {
                                                    throw new RuntimeException(e);
                                                }
                                            });

                                        }
                                    }
                            );
                        }
                    }
                }
        );
        AuthorizationService authService = new AuthorizationService(this);

        Intent authIntent = authService.getAuthorizationRequestIntent(request);

        authLauncher.launch(authIntent);
                 */
    }

    @Override
    protected void onPause() {
        super.onPause();
        glSurfaceView.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        glSurfaceView.onResume();
    }
}

