package com.example.java_gui;

import android.content.Context;
import android.net.Uri;
import android.opengl.GLES11Ext;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Base64;
import android.util.Log;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

import java.io.InputStream;

import android.opengl.GLES30;

import org.json.JSONObject;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;


import android.view.KeyEvent;

import java.io.IOException;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.opengl.GLUtils;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;

import android.app.Activity;

import com.google.android.material.snackbar.Snackbar;
import com.google.gson.Gson;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

class HttpClient {

    private final OkHttpClient client;
    private final Gson gson;
    private final String baseUrl;

    public HttpClient(String baseUrl) {
        this.client = new OkHttpClient();
        this.gson = new Gson();
        this.baseUrl = baseUrl;
    }

    // 🔹 Generic GET request
    public String get(String path) {
        Request request = new Request.Builder()
                .url(baseUrl + path)
                .build();

        try (Response response = client.newCall(request).execute()) {

            if (!response.isSuccessful()) {
                throw new RuntimeException("HTTP error: " + response.code());
            }
            return response.body().string();

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
    public <T> String patch(String path, Object bodyObj, Class<T> clazz) {
        MediaType JSON = MediaType.get("application/json");

        String jsonBody = gson.toJson(bodyObj);
        RequestBody body = RequestBody.create(jsonBody, JSON);

        Request request = new Request.Builder()
                .url(baseUrl + path)
                .patch(body)
                .build();

        try (Response response = client.newCall(request).execute()) {

            if (!response.isSuccessful()) {
                throw new RuntimeException("HTTP error: " + response.code());
            }
            return response.body().string();

        } catch (Exception e) {
           throw new RuntimeException(e);
        }
    }
    public <T> T post(String path, Object bodyObj, Class<T> clazz) {
        MediaType JSON = MediaType.get("application/json");

        String jsonBody = gson.toJson(bodyObj);
        RequestBody body = RequestBody.create(jsonBody, JSON);

        Request request = new Request.Builder()
                .url(baseUrl + path)
                .post(body)
                .build();

        try (Response response = client.newCall(request).execute()) {

            if (!response.isSuccessful()) {
                throw new RuntimeException("HTTP error: " + response.code());
            }

            String json = response.body().string();
            return gson.fromJson(json, clazz);

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
    public <T> T get(String path, Class<T> clazz) {
        Request request = new Request.Builder()
                .url(baseUrl + path)
                .get()
                .build();

        try (Response response = client.newCall(request).execute()) {

            if (!response.isSuccessful()) {
                throw new RuntimeException("HTTP error: " + response.code());
            }

            String json = response.body().string();
            return gson.fromJson(json, clazz);

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
public class MyGLRenderer implements GLSurfaceView.Renderer {
    static class VideoTagReq
    {
        String action;
        String tag;
    }
    static class UserInfoReq
    {
        String name;
        String icon;
    }
    static class VideoInfoReq
    {
        List<String> tags;
        UserInfoReq user;
    }
    static class PatchTime
    {
        public long watch_time;
        public long views;
        public String user;
    }
    class UserInfo
    {
        String name;
        GUITexture icon;

    }
    class VideoInfo
    {
        VideoInfo prev;
        VideoInfo next;
        String url;
        UserInfo user;
    }
    enum SearchEnum
    {
        RANDOM,
        SEARCH
    }
    class UserScreenInfo
    {
        String user_name_field = new String();
    }
    class VideoScreenInfo
    {
        String add_tag_field = new String();
    }
    class MainScreenInfo
    {
        SearchEnum search;
        VideoInfo start_vid;
        VideoInfo cur_vid;
        long video_started_at_time;
        String search_str = new String();
        public List<String> cur_vid_tags = new ArrayList<>();
    }
    public  String IP = "192.168.15.5";
    public  String FULLIP = "http://"+IP;
    OkHttpClient client = new OkHttpClient();
    public static Map<String, Object> globals = new HashMap<>();
    public static Map<String, UserInfo> loadedUsers = new HashMap<>();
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
    public static Quad texQuad;
    public GLSurfaceView glSurfaceView; // Add this field
    private TextureShader texShader;
    private LetterShader letterShader;
    private VideoShader videoShader;

    public GUIManager gui;

    public int white_tex;
    public int alphabet_tex;
    public GUITexture alphabet_tex2;

    public int width;
    public int height;
    public  TouchTracker touch;
    public HttpClient httpClient = new HttpClient(FULLIP);
    private int videoTextureId; // Your external OES texture ID
    //public  MainActivity acti

    public <T>T addGlobal(String label, Supplier<T> sup)
    {
        Object val = globals.get(label);
        if(val == null){
            val = sup.get();
            globals.put(label, val);
        }
        return (T)val;
    }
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
    public int loadTextureFromBase64Async(String base64) throws ExecutionException, InterruptedException {

        CompletableFuture<Integer> future = new CompletableFuture<>();

        glSurfaceView.queueEvent(() -> {
            int tex = loadTextureFromBase64(base64);
            future.complete(tex);
        });

        return future.get(); // waits

    }
    public static int loadTextureFromBase64(String base64) {

        // 1. Decode base64
        byte[] imageBytes = Base64.decode(base64, Base64.DEFAULT);

        // 2. Decode image
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inPreferredConfig = Bitmap.Config.ARGB_8888;

        Bitmap bitmap = BitmapFactory.decodeByteArray(
                imageBytes,
                0,
                imageBytes.length,
                opts
        );

        int width = bitmap.getWidth();
        int height = bitmap.getHeight();

        // 3. Allocate RGBA buffer
        ByteBuffer buffer = ByteBuffer.allocateDirect(width * height * 4);
        buffer.order(ByteOrder.nativeOrder());

        // 4. Copy bitmap pixels into buffer
        bitmap.copyPixelsToBuffer(buffer);
        buffer.position(0);

        // Bitmap no longer needed
        bitmap.recycle();

        // 5. Generate texture
        Log.d("GL", "GL version = " + GLES20.glGetString(GLES20.GL_VERSION));
        int[] tex = new int[1];
        GLES20.glGenTextures(1, tex, 0);

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex[0]);

        // Texture parameters
        GLES20.glTexParameteri(
                GLES20.GL_TEXTURE_2D,
                GLES20.GL_TEXTURE_MIN_FILTER,
                GLES20.GL_LINEAR
        );

        GLES20.glTexParameteri(
                GLES20.GL_TEXTURE_2D,
                GLES20.GL_TEXTURE_MAG_FILTER,
                GLES20.GL_LINEAR
        );

        GLES20.glTexParameteri(
                GLES20.GL_TEXTURE_2D,
                GLES20.GL_TEXTURE_WRAP_S,
                GLES20.GL_CLAMP_TO_EDGE
        );

        GLES20.glTexParameteri(
                GLES20.GL_TEXTURE_2D,
                GLES20.GL_TEXTURE_WRAP_T,
                GLES20.GL_CLAMP_TO_EDGE
        );

        // 6. Upload to GPU
        GLES20.glTexImage2D(
                GLES20.GL_TEXTURE_2D,
                0,
                GLES20.GL_RGBA,
                width,
                height,
                0,
                GLES20.GL_RGBA,
                GLES20.GL_UNSIGNED_BYTE,
                buffer
        );

        return tex[0];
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
                Log.i("KEYBOARD", "after text = "+dst_string.str + " straddr " + dst_string);

                input_field_text_changed = true;
                input_field_cursor_time = 0.0f;

                // send text to your GUI system
                //myGuiSystem.onTextInput(text);
            }
        });

    }
    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        OkHttpClient client = new OkHttpClient();
        // Set the clear color to black
        GLES20.glClearColor(0.0f, 0.0f, 0.0f, 1.0f);
        letterQuad = new Quad(Quad.ShaderType.LETTER);
        videoQuad = new Quad(Quad.ShaderType.VIDEO);
        texQuad = new Quad(Quad.ShaderType.TEXTURE);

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
        alphabet_tex2 = new GUITexture(alphabet_tex);

        videoPlayer.createExternalTexture();
        videoPlayer.attachSurfaceToPlayer();
        // Load video (from raw resource, asset, or URL)
        videoPlayer.play();

        texShader = (TextureShader) texQuad.getShader();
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
        texQuad.setOrthoProjection(left, right, bottom, top, -1, 1);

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
    public UserInfo createUser(String name, String iconBase64)
    {
        int tex = 0;
        try {
            tex = loadTextureFromBase64Async(iconBase64);
        }
        catch (ExecutionException e) {
            throw new RuntimeException(e);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        UserInfo u = new UserInfo();
        u.name = name;
        u.icon = new GUITexture(tex);
        loadedUsers.put(name, u);
        return u;
    }
    public UserInfo getUser(String name)
    {
        return loadedUsers.get(name);
    }
    public void changeVideo(VideoPlayerManager player, MainScreenInfo minfo, int offset)
    {
        new Thread(() -> {
            try {
                String vid = "";
                if(minfo.cur_vid != null)
                {
                    VideoInfo v = minfo.cur_vid;
                    PatchTime t = new PatchTime();
                    t.watch_time = System.currentTimeMillis() - minfo.video_started_at_time;
                    t.views = 1;
                    // Add this debug line right before the patch call:

                    JSONObject obj = new JSONObject(v.url);
                    String filename = obj.getString("filename");

                    httpClient.patch("/api/video/"+filename, t, PatchTime.class);
                }
                if(offset > 0)
                {
                    String url = FULLIP;
                    if(minfo.search == SearchEnum.SEARCH)
                    {
                        url += "/api/search?q="+ minfo.search_str;
                    }
                    else
                    {
                        url += "/api/video";
                    }
                    if(minfo.cur_vid == null)
                    {
                        vid = sendGet(url);
                        minfo.cur_vid = new VideoInfo();
                        minfo.start_vid = minfo.cur_vid;
                        minfo.cur_vid.url = vid;
                    }
                    else if(minfo.cur_vid.next == null)
                    {
                        vid = sendGet(url);
                        minfo.cur_vid.next = new VideoInfo();
                        minfo.cur_vid.next.url = vid;
                        minfo.cur_vid.next.prev = minfo.cur_vid;
                        minfo.cur_vid = minfo.cur_vid.next;
                    }
                    else
                    {
                        minfo.cur_vid = minfo.cur_vid.next;
                        vid = minfo.cur_vid.url;
                    }
                }
                if(offset < 0)
                {
                    if(minfo.cur_vid.prev != null)
                    {
                        vid = minfo.cur_vid.prev.url;
                        minfo.cur_vid =minfo.cur_vid.prev;
                    }
                }
                minfo.video_started_at_time = System.currentTimeMillis();
                JSONObject obj = new JSONObject(vid);


                String filename = obj.getString("filename");
                //minfo.cur_vid.url = filename;
                Uri videoUri =
                        Uri.parse(FULLIP+"/videos/" + filename);

                VideoInfoReq vreq = httpClient.get("/api/video/"+filename+"/info", VideoInfoReq.class);
                if(!vreq.user.name.isEmpty())
                {
                    UserInfoReq uinfo = httpClient.get("/api/user/"+vreq.user.name, UserInfoReq.class);
                    uinfo.icon = uinfo.icon.substring(uinfo.icon.indexOf(",") + 1);

                    VideoInfo v = minfo.cur_vid;
                    UserInfo u = getUser(uinfo.name);
                    v.user = u;
                    if(u == null)
                    {
                        v.user = createUser(uinfo.name, uinfo.icon);
                    }
                }
                glSurfaceView.post(() -> {
                    player.setVideoUri(videoUri);
                });
                minfo.video_started_at_time = System.currentTimeMillis();

            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();

    }
    public void mainScreen()
    {
        MainScreenInfo main_info = addGlobal("main_info", ()->{
            return new MainScreenInfo();
        });

        gui.begin_area("area", new ModifierBuilder()
                //.setStartAbsPos(0.0f + gui.cur_parent.drag.x, 0.0f + gui.cur_parent.drag.y)
                .setDragFuncUp((GUIItem i, Vector4 drag_offset)-> {
                    if (i.freeze_drag_x_axis)
                    {
                        if(drag_offset.y > 200.0f)
                        {
                            Log.i("UP", "down");
                            changeVideo(videoPlayer, main_info, -1);
                        }
                        if(drag_offset.y < -200.0f)
                        {
                            changeVideo(videoPlayer, main_info, 1);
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
        if(main_info.cur_vid != null && main_info.cur_vid.user != null)
            gui.texture("user_icon", main_info.cur_vid.user.icon, null);
        gui.video("clici", new ModifierBuilder());
        gui.pop_area();
    }

    public void showMessage(String msg) {
        MainActivity ac = (MainActivity)context;
        ac.runOnUiThread(() -> {
            Snackbar s = Snackbar.make(
                    ac.findViewById(android.R.id.content),
                    msg,
                    Snackbar.LENGTH_SHORT
            );
            s.show();
        });
    }
    void userScreen()
    {
        MainScreenInfo main_info = addGlobal("main_info", ()->{
            return new MainScreenInfo();
        });
        UserScreenInfo user_info = addGlobal("user_info", ()->{
            return new UserScreenInfo();
        });
        if(gui.screen_frames == 0 && main_info.cur_vid != null && main_info.cur_vid.user != null)
        {
            user_info.user_name_field = main_info.cur_vid.user.name;
        }

        VideoInfo v = main_info.cur_vid;
        if(v != null && main_info.cur_vid.user != null)
        {
            UserInfo u = v.user;
            gui.begin_area("user_icon1234", new ModifierBuilder()
                    .align(Align.CENTER_TOP)
                    .setSize(500.0f, 500.0f));
            float tex_sz = 400.0f;
            gui.cur_parent.cursorAdvanceH = false;
            gui.texture(u.name+"_tex", u.icon,
                    new ModifierBuilder()
                            .align(Align.CENTER_TOP)
                            .setBorderRadius(200.f)
                            .setBorderThickness(10.0f)
                            .setBorderColor(0.1f, 0.8f, 0.2f, 1.0f)
                            .setSize(tex_sz, tex_sz));
            gui.cur_parent.cursor.x = 0.0f;
            gui.cur_parent.cursorAdvanceH = true;
            gui.input_field("user_screen_name", user_info.user_name_field, (String s)->{user_info.user_name_field = s;},
                    null);
            boolean prev = gui.cur_parent.cursorAdvanceH;
            if(gui.button("update", new ModifierBuilder()))
            {
                //showMessage("test");
            }
            gui.cur_parent.cursorAdvanceH = prev;
            //gui.cur_parent.cursor.x += tex_sz * 0.5f;
            //GUIManager.TextInfo info = gui.text(u.name, WHITE, 1.0f);
            //info.t().pos.x -= info.line_width() * 0.5f;
            gui.pop_area();
        }

    }
    void videoInfoScreen() {
        VideoScreenInfo vid_info = addGlobal("vid_info", () -> {
            return new VideoScreenInfo();
        });
        MainScreenInfo main_info = addGlobal("main_info", () -> {
            return new MainScreenInfo();
        });
        if(gui.screen_frames == 0 && main_info.cur_vid != null)
        {
            main_info.cur_vid_tags.clear();
            try {
                JSONObject obj = new JSONObject(main_info.cur_vid.url);
                VideoInfoReq v = httpClient.get("/api/video/"+obj.getString("filename")+"/info", VideoInfoReq.class);
                main_info.cur_vid_tags = v.tags;
            }
            catch(Exception e)
            {
                e.printStackTrace();
            }
        }
        for(String t : main_info.cur_vid_tags)
        {
            if(gui.button(t, new ModifierBuilder()))
            {

            }
        }
        gui.cur_parent = gui.cur_parent;
        gui.input_field("video_update", vid_info.add_tag_field, (String s)->{vid_info.add_tag_field = s;}, null);
        boolean prev  = gui.cur_parent.cursorAdvanceH;
        gui.cur_parent.cursorAdvanceH = true;
        if(gui.button("update", new ModifierBuilder()))
        {
            try {
                JSONObject v = new JSONObject(main_info.cur_vid.url);
                VideoTagReq r = new VideoTagReq();
                r.action = "add";
                r.tag    = vid_info.add_tag_field;
                String res = httpClient.patch("/api/video/"+v.getString("filename")+"/tag", r, VideoTagReq.class);
                gui.screen_frames = -1;
                showMessage(res);

            }
            catch(Exception e)
            {
                e.printStackTrace();
            }
        }
        if(gui.button("create tag", new ModifierBuilder()))
        {
            try {
                JSONObject v = new JSONObject(main_info.cur_vid.url);
                String res = httpClient.get("/api/create_tag?tag="+vid_info.add_tag_field);
                showMessage(res);

            }
            catch(Exception e)
            {
                e.printStackTrace();
            }
        }
        gui.cur_parent.cursorAdvanceH = prev;
        if(gui.button("optimize mp4", new ModifierBuilder()))
        {
            try {
                JSONObject v = new JSONObject(main_info.cur_vid.url);
                String res = httpClient.get("/api/optimize_mp4?video="+v.getString("filename"));
                showMessage(res);

            }
            catch(Exception e)
            {
                e.printStackTrace();
            }
        }
    }
    void menuScreen()
    {
        MainScreenInfo main_info = addGlobal("main_info", ()->{
            return new MainScreenInfo();
        });

        gui.begin_area("other_screen", new ModifierBuilder());
        gui.cur_parent.cursorAdvanceH = false;
        gui.input_field("search_field", main_info.search_str, (String s) ->{main_info.search_str = s;},new ModifierBuilder());
        if(gui.button("search", new ModifierBuilder()))
        {
            main_info.search = SearchEnum.SEARCH;
        }
        gui.cur_parent.cursorAdvanceH = false;
        if(gui.button("user", new ModifierBuilder()
                                    .fillWidth()
                                    .align(Align.LEFT)))
        {
            Log.i("user", "new");
            gui.push_nav_screen(gui.cur_nav, "user");
        }

        if(gui.button("video", new ModifierBuilder()
                .fillWidth()
                .align(Align.LEFT)))
        {
            Log.i("user", "new");
            gui.push_nav_screen(gui.cur_nav, "video_info");
        }

        if(gui.button("info", new ModifierBuilder()
                .fillWidth()
                .align(Align.LEFT)))
        {
        }
        //Log.i("OTHER", "screen");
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
        class test
        {
            public int a;
        }

        gui.nav("main", List.of(
                new ScreenInfo("video_feed", this::mainScreen, new String[]{"", "menu"}),
                new ScreenInfo("menu", this::menuScreen, new String[]{"video_feed", ""}),
                new ScreenInfo("video_info", this::videoInfoScreen, new String[]{"menu", ""}),
                new ScreenInfo("user", this::userScreen, new String[]{"menu", ""})));
        gui.drawItem(gui.root);

        gui.end_frame();


        long now = System.nanoTime();

        long diff = now - prev_time;
        dt = diff * 1e-9f;
        //Log.i("DT", Float.toString(dt));
        prev_time = now;

    }
}
