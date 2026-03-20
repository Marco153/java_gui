package com.example.java_gui;

import android.content.Context;
import android.opengl.GLES11Ext;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import android.opengl.GLES30;
import android.util.Log;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;


import android.graphics.SurfaceTexture;
import android.opengl.GLES30;
import android.opengl.GLES11Ext;
import android.view.KeyEvent;
import android.view.Surface;

import androidx.media3.exoplayer.ExoPlayer;

import com.google.android.exoplayer2.MediaItem;
import com.google.android.exoplayer2.PlaybackException;
import com.google.android.exoplayer2.Player;
import com.google.firebase.crashlytics.buildtools.reloc.org.apache.http.client.HttpClient;

import java.io.IOException;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.opengl.GLUtils;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;

import java.net.URI;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.Duration;
import java.util.Map;

import android.app.Activity;
public class MyGLRenderer implements GLSurfaceView.Renderer {
    public static Map<String, Object> globals = new HashMap<>();
    private int viewportX, viewportY, viewportWidth, viewportHeight;
    public boolean keyboard_showing;
    public boolean input_field_text_changed;
    public float input_field_cursor_time;
    public long prev_time;
    public float dt;
    private Vector4 drawableRegion = new Vector4();
    EditText keyboard;
    public int text_added;
    public int text_deleted;
    InputTextInfo dst_string;
    Vector4 WHITE = new Vector4(1.0f, 1.0f, 1.0f, 1.0f);
    Vector4 BLACK = new Vector4(0.0f, 0.0f, 0.0f, 0.0f);
    public VideoPlayerManager videoPlayer;
    public Context context;
    public static Quad videoQuad;
    public static Quad letterQuad;
    private GLSurfaceView glSurfaceView; // Add this field
    private LetterShader letterShader;
    private VideoShader videoShader;

    public GUIManager gui;

    public int white_tex;
    public int alphabet_tex;

    public int width;
    public int height;
    public  TouchTracker touch;
    private int videoTextureId; // Your external OES texture ID

    public static int loadTextureFromAssets(Context context, String assetPath) {
        int[] textureId = new int[1];

        try {
            String[] files = context.getAssets().list("");
            Log.d("ASSETS", "Files in assets root: " + Arrays.toString(files));

            Log.d("ASSETS", "absolute: " + context.getFilesDir().getAbsolutePath());
            // Also check if images folder exists
            String[] images = context.getAssets().list("images");
            if (images != null) {
                Log.d("ASSETS", "Files in images folder: " + Arrays.toString(images));
            } else {
                Log.d("ASSETS", "No 'images' folder found in assets");
            }
            // Generate texture ID
            GLES30.glGenTextures(1, textureId, 0);

            // Bind texture
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId[0]);

            // Set texture parameters
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR);
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR);
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE);
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE);

            // Open asset as input stream
            InputStream inputStream = context.getAssets().open(assetPath);

            // Decode bitmap
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inScaled = false;
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream, null, options);

            if (bitmap == null) {
                Log.e("Texture", "Failed to decode bitmap from assets: " + assetPath);
                return 0;
            }

            // Upload to OpenGL
            GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bitmap, 0);

            // Clean up
            bitmap.recycle();
            inputStream.close();

        } catch (IOException e) {
            Log.e("Texture", "Error loading texture from assets", e);
            return 0;
        }

        return textureId[0];
    }
    private int createVideoTexture() {
        int[] textureId = new int[1];

        // Generate texture
        GLES30.glGenTextures(1, textureId, 0);

        // Bind to EXTERNAL_OES target (not GL_TEXTURE_2D)
        GLES30.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureId[0]);

        // Set texture parameters
        GLES30.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
                GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR);
        GLES30.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
                GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR);
        GLES30.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
                GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE);
        GLES30.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
                GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE);

        // Unbind
        GLES30.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, 0);

        return textureId[0];
    }

    public MyGLRenderer(Context context, GLSurfaceView glSurfaceView, VideoPlayerManager player, TouchTracker t , EditText k) {
        this.context = context;
        this.glSurfaceView = glSurfaceView; // Store it
        this.videoPlayer = player;
        prev_time = System.nanoTime();
        touch = t;
        keyboard = k;
        keyboard.setSingleLine(true);
        keyboard.setOnEditorActionListener((v, actionId, event) -> {

            if (actionId == EditorInfo.IME_ACTION_DONE ||
                    actionId == EditorInfo.IME_ACTION_GO ||
                    actionId == EditorInfo.IME_ACTION_SEND ||
                    (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER &&
                            event.getAction() == KeyEvent.ACTION_DOWN)) {

                Log.i("KEYBOARD", "ENTER pressed");
                keyboard.setText("");
                closeKeyboard();
                return true;
            }

            return false;
        });
        keyboard.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if(before > count){
                    text_deleted = before - count;
                    Log.i("TEXT", "Deleted " + text_deleted + " characters");
                }

                if(count > before){
                    text_added = count - before;
                    Log.i("TEXT", "Inserted " + text_added + " characters");
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
                Log.i("KEYBOARD", "before text = "+s.toString() + " dst_string " +keyboard.getSelectionStart());
                if(!keyboard_showing || dst_string == null) return;

                dst_string.str = s.toString();
                Log.i("KEYBOARD", "after text = "+dst_string.str);

                input_field_text_changed = true;
                input_field_cursor_time = 0.0f;

                // send text to your GUI system
                //myGuiSystem.onTextInput(text);
            }
        });

    }

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        // Set the clear color to black
        GLES20.glClearColor(0.0f, 0.0f, 0.0f, 1.0f);
        letterQuad = new Quad(Quad.ShaderType.LETTER);
        videoQuad = new Quad(Quad.ShaderType.VIDEO);

        drawableRegion = getViewport();
        Log.i("REGION", "x: "+drawableRegion.x + "y: " + drawableRegion.y);

        try {
            gui = new GUIManager(this);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        gui.items = new HashMap<Integer, GUIItem>();


        white_tex    = loadTextureFromAssets(context, "images/white.png");
        alphabet_tex = loadTextureFromAssets(context, "images/custom.png");

        videoPlayer.createExternalTexture();
        videoPlayer.attachSurfaceToPlayer();
        // Load video (from raw resource, asset, or URL)
        android.net.Uri videoUri = android.net.Uri.parse("http://192.168.1.6:8888/live/teste/index.m3u8");

        videoPlayer.setVideoUri(videoUri);
        videoPlayer.play();

        letterShader = (LetterShader) letterQuad.getShader();
        videoShader = (VideoShader) videoQuad.getShader();
        // Set the renderer

    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
        GLES20.glViewport(0, 0, width, height);
        // Set up orthographic projection
        float left = -width / 2f;
        float right = width / 2f;
        float bottom = -height / 2f;
        float top = height / 2f;

        videoQuad.setOrthoProjection(left, right, bottom, top, -1, 1);
        letterQuad.setOrthoProjection(left, right, bottom, top, -1, 1);

        this.width  = width;
        this.height = height;
    }
    public static Vector4 getViewport() {
        int[] viewport = new int[4];
        GLES20.glGetIntegerv(GLES20.GL_VIEWPORT, viewport, 0);
        return new Vector4(viewport[0], viewport[1], viewport[2], viewport[3]);
    }
    public static String sendGet(String urlString) throws Exception {
        URL url = new URL(urlString);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("GET");

        int responseCode = connection.getResponseCode();

        BufferedReader reader = new BufferedReader(
                new InputStreamReader(connection.getInputStream()));
        StringBuilder response = new StringBuilder();
        String line;

        while ((line = reader.readLine()) != null) {
            response.append(line);
        }
        reader.close();

        return response.toString();
    }
    void closeKeyboard() {
        if(!keyboard_showing) return;;

        ((Activity)glSurfaceView.getContext()).runOnUiThread(() -> {
            //keyboard.setText("");
            glSurfaceView.clearFocus();
            keyboard_showing = false;

            keyboard.requestFocus();

            Log.i("KEYBOARD", "closing keyboard");

            InputMethodManager imm =
                    (InputMethodManager) glSurfaceView.getContext()
                            .getSystemService(Context.INPUT_METHOD_SERVICE);

            imm.hideSoftInputFromWindow(keyboard.getWindowToken(), 0);
            dst_string = null;

        });
    }
    public void showKeyboard(InputTextInfo out){
        if(keyboard_showing) return;
        dst_string = out;

        ((Activity)glSurfaceView.getContext()).runOnUiThread(() -> {
            glSurfaceView.clearFocus();

            keyboard.requestFocus();


            Log.i("KEYBOARD", "showing focused = " + keyboard.isFocused());

            InputMethodManager imm =
                    (InputMethodManager) glSurfaceView.getContext()
                            .getSystemService(Context.INPUT_METHOD_SERVICE);

            imm.showSoftInput(keyboard, InputMethodManager.SHOW_IMPLICIT);
            keyboard_showing = true;

        });
    }
    public void changeVideo(VideoPlayerManager player)
    {
        new Thread(() -> {
            try {
                String vid = sendGet("http://192.168.1.6:8000/video");
                JSONObject obj = new JSONObject(vid);

                String filename = obj.getString("filename");
                android.net.Uri videoUri =
                        android.net.Uri.parse("http://192.168.1.6:8000/video/" + filename);

                glSurfaceView.post(() -> {
                    player.setVideoUri(videoUri);
                });

            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();

    }
    public void mainScreen()
    {
        gui.input_field("field text");
        if(gui.button("click"))
        {
            //showKeyboard();
            Log.i("TEXT", keyboard.getText().toString());
        }
        gui.begin_area("area", new ModifierBuilder()
                //.setStartAbsPos(0.0f + gui.cur_parent.drag.x, 0.0f + gui.cur_parent.drag.y)
                .setDragFuncUp((GUIItem i, Vector4 drag_offset)-> {
                    if (i.freeze_drag_x_axis)
                    {
                        if(drag_offset.y > 200.0f)
                        {
                            Log.i("UP", "down");
                            changeVideo(videoPlayer);
                        }
                        if(drag_offset.y < -200.0f)
                        {
                            changeVideo(videoPlayer);
                            Log.i("UP", "up");
                        }
                    }
                    return true;
                })
                .setDragFunc((GUIItem i, Vector4 drag_offset)->{
                    if(i.freeze_drag_x_axis)
                    {
                        i.drag.y = drag_offset.y;
                    }
                    else if(i.freeze_drag_y_axis)
                    {
                        i.drag.x = drag_offset.x;
                    }
                    else {
                        float x = Math.abs(drag_offset.x);
                        float y = Math.abs(drag_offset.y);
                        //Log.i("VECTOR", "x :"+Float.toString(x));
                        //Log.i("VECTOR", "y :"+Float.toString(y));

                        if (x > 50.0f) {
                            //Log.i("VECTOR", "frooze y");
                            //i.freeze_drag_y_axis = true;
                        }
                        else if (y > 50.0f) {
                            //Log.i("VECTOR", "frooze x");
                            i.freeze_drag_x_axis = true;
                        }
                        return false;
                    }
                    return true;
                }));
        gui.text("aoeu", WHITE, 1.0f);
        gui.video("clici", new ModifierBuilder()
                //.setStartAbsPos(gui.root.size.x * 0.5f, gui.root.size.y * 0.5f)
        );
        gui.pop_area();
    }
    @Override
    public void onDrawFrame(GL10 gl) {
        // Clear the screen
        GLES20.glClearColor(0.0f, 0.0f, 0.0f, 1.0f);
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);
        gui.new_frame();
        // Bind the external texture
        //Log.i("INPUT", "state: "+ gui.touch.globalState);

        gui.nav("main", List.of(this::mainScreen, () ->{
            gui.begin_area("other_screen", new ModifierBuilder());
            gui.text("heres", WHITE, 1.0f);
            gui.cur_parent.cursorAdvanceH = true;
            gui.text("heres4324", WHITE, 1.0f);
                //Log.i("OTHER", "screen");
            gui.pop_area();
        }));
        gui.end_frame();;
        gui.drawItem(gui.root);

        gui.end_frame();


        long now = System.nanoTime();

        long diff = now - prev_time;
        dt = diff * 1e-9f;
        //Log.i("DT", Float.toString(dt));
        prev_time = now;

    }
}
