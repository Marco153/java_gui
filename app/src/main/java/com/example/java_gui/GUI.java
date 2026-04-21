package com.example.java_gui;

import android.app.Activity;
import android.util.Log;

import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import android.opengl.GLES30;
import android.opengl.GLES11Ext;
import android.view.MotionEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.Stack;
import java.util.function.Consumer;
import java.util.function.Supplier;

class GUITexture {
    private int textureId;
    public int width;
    public int height;

    public GUITexture(int id) {
        this.textureId = id;
    }

    public void setTextureId(int t) {
        textureId = t;
    }
    public int getTextureId() {
        return textureId;
    }
}
class InputTextInfo
{
    public String str;
    InputTextInfo()
    {
        str = "";
    }
}
class LetterDraw {
    public int posX, posY;
    public int szX, szY;
    public int uvPosX, uvPosY;
    public int uvSzX, uvSzY;
    public char r, g, b, a;
}
// Abstract base class
abstract class GUIItem implements Visitable {
    // Common properties for all items
    public int id;
    public boolean inUse;
    public boolean wasUsed;
    public boolean useOnce;
    public boolean isRoot;
    public boolean first_frame;
    public static float BUTTON_TIME_START = 1.0f;

    // Transform (common to all items)
    public Vector4 drag = new Vector4();
    public Vector4 pos = new Vector4();
    public Vector4 size = new Vector4();
    public Vector4 rot = new Vector4(0, 0, 0, 1);
    public Vector4 cur_window_offset = new Vector4(0, 0, 0, 1);
    public Vector4 color = new Vector4(1, 1, 1, 1);

    // Texture mapping (common to RECT and TEXTURE)
    public Vector4 uvSize = new Vector4(1, 1, 0, 0);
    public Vector4 uvOffset = new Vector4(0, 0, 0, 0);
    public float edgeSmooth;
    public int cur_cursor_character;

    // UI state (common to interactive items)
    public int framesNotUsed;
    public float clickedTime;
    public float clickedPosX;
    public float clickedPosY;

    // Cursor for layout (only for container items)
    public Vector4 cursor = new Vector4();
    public boolean cursorAdvanceH = false;
    public Vector4 border_color = new Vector4(1.0f, 1.0f, 1.0f, 1.0f);
    public float border_thickness = 0.0f;

    // Children (only for container items)
    public List<GUIItem> children = new ArrayList<>();
    //public Map<String, Object> objs = new HashMap<>();
    public boolean freeze_drag_x_axis;
    public boolean freeze_drag_y_axis;
    public Quad getQuad()
    {
        return MyGLRenderer.letterQuad;
    }

    public void reset() {
        pos = new Vector4();
        size = new Vector4();
        rot = new Vector4(0, 0, 0, 1);
        color = new Vector4(1, 1, 1, 1);
        uvSize = new Vector4(1, 1, 0, 0);
        uvOffset = new Vector4(0, 0, 0, 0);
        edgeSmooth = 0;
        framesNotUsed = 0;
        clickedTime = 0;
        clickedPosX = 0;
        clickedPosY = 0;
        cursor = new Vector4();
        cursorAdvanceH = true;
        children.clear();
    }
}

class InputTextItem extends GUIItem {
    public static final int TYPE = 0;

    @Override
    public void accept(Visitor v) {
        v.visit(this);
    }

    // No extra fields needed - uses base class color
}
class ScreenInfo
{
    public Runnable func;
    public String name;
    public String[] other_screens = new String[2];
    public ScreenInfo(String n, Runnable f, String[] screens)
    {
        func = f;
        name = n;
        other_screens = screens;
    }
}
class NavItem extends GUIItem {
    Stack<String> screens_stack = new Stack<>();
    public String screen_idx;
    @Override
    public void accept(Visitor v) {

    }
}
// Rect item (simplest - just a colored rectangle)
class RectItem extends GUIItem {
    public static final int TYPE = 0;
    public boolean no_draw;

    @Override
    public void accept(Visitor v) {
        v.visit(this);
    }

    // No extra fields needed - uses base class color
}

// Texture item (displays a texture)
class TextureItem extends GUIItem implements  Visitable {
    public static final int TYPE = 1;

    public GUITexture image;
    public Quad q;
    @Override
    public void accept(Visitor v)
    {
        v.visit(this);
    }

}

// Video item (plays video)
class VideoItem extends GUIItem implements Visitable {
    public VideoPlayerManager player;

    @Override
    public void accept(Visitor v) {
        v.visit(this);
    }
    @Override
    public Quad getQuad()
    {
        return MyGLRenderer.videoQuad;
    }
}

// Text item (contains multiple letter draws)
class TextItem extends GUIItem implements Visitable {

    public int letters_idx;
    public int totalLetters;
    @Override
    public void accept(Visitor v)
    {
        v.visit(this);
    }

}
interface Visitor
{
    public void visit(InputTextItem t);
    public void visit(TextItem t);
    public void visit(RectItem r);
    public void visit(VideoItem v);
    public void visit(TextureItem v);
}
interface Visitable
{
    public void accept(Visitor v);
}

class DrawVisitor implements Visitor
{
    public static final int UINT16_MAX = 65535;
    TextureItem letter_item = new TextureItem();
    MyGLRenderer gl;
    GUIManager gui;
    void setGuiItem(GUIItem g, Quad q)
    {
        q.getShader().activate();

        float szX = ((g.size.x + g.border_thickness * 2.0f) / gl.width) * 2.0f;
        float szY = ((g.size.y + g.border_thickness * 2.0f) / gl.height) * 2.0f;

        float posX = g.pos.x / gl.width;
        float posY = g.pos.y / gl.height;


        posX = (posX * 2.0f) - 1.0f;
        posY = (posY * 2.0f) - 1.0f;
        posY = -posY;

        q.setColor(g.color.x, g.color.y, g.color.z, g.color.w);
        q.setBorderColor(g.border_color.x, g.border_color.y, g.border_color.z, g.border_color.w);
        q.setPosition(posX, posY, 0);
        q.setRectSize(g.size.x + g.border_thickness * 2.0f, g.size.y + g.border_thickness * 2.0f);
        q.scale(szX, szY, 0.f);
        q.setUvSizeOffset(g.uvSize.x, g.uvSize.y, g.uvOffset.x, g.uvOffset.y);
        float edge = Math.clamp(g.edgeSmooth, 0.0f, Math.min(g.size.x, g.size.y) / 2.0f);
        q.setRadius(edge);
        q.setBorderThickness(g.border_thickness);
    }
    public DrawVisitor(MyGLRenderer gl, GUIManager gui)
    {
        this.gl = gl;
        this.gui = gui;
    }
    public void visit(InputTextItem i) {

    }
    @Override
    public void visit(TextItem t) {
        for(int i = 0; i < t.totalLetters;i ++)
        {
            LetterDraw cur = gui.letters[i + t.letters_idx];
            letter_item.q = MyGLRenderer.letterQuad;
            letter_item.image = gl.alphabet_tex2;
            letter_item.edgeSmooth = 0.0f;
            letter_item.clickedTime = 0.0f;
            letter_item.pos.x = cur.posX + t.pos.x;
            letter_item.pos.y = cur.posY + t.pos.y;
            letter_item.size.x = cur.szX;
            letter_item.size.y = cur.szY;
            letter_item.uvOffset.x = (float)cur.uvPosX / (float)(int)UINT16_MAX;
            letter_item.uvOffset.y = (float)cur.uvPosY / (float)(int)UINT16_MAX;
            letter_item.uvSize.x = (float)cur.uvSzX / (float)(int)UINT16_MAX;
            letter_item.uvSize.y = (float)cur.uvSzY / (float)(int)UINT16_MAX;
            letter_item.color.x = (float)cur.r / 255.0f;
            letter_item.color.y = (float)cur.g / 255.0f;
            letter_item.color.z = (float)cur.b / 255.0f;
            letter_item.color.w = (float)cur.a / 255.0f;
            letter_item.accept(this);
        }
    }

    @Override
    public void visit(RectItem r) {
        if(r.no_draw) return;
        Quad q = MyGLRenderer.letterQuad;
        if(r.pos.x < -10.0f)
        {
            int a = 0;
        }
        setGuiItem(r, q);
        //((LetterShader)q.getShader()).setBorderColor(r.border_color.x, r.border_color.y, r.border_color.z, r.border_color.w);
        //((LetterShader)q.getShader()).setBorderThickness(r.border_thickness);
        q.setTexture(gl.white_tex);
        q.draw();
    }

    @Override
    public void visit(VideoItem v) {

        Quad videoQuad = MyGLRenderer.videoQuad;

        v.player.updateTexture();

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0);
        GLES30.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, v.player.getTextureId());

        setGuiItem(v, videoQuad);

// FULLSCREEN VIDEO - Option 1: Cover entire screen (may crop to maintain aspect ratio)
        float screenWidth = gl.width;
        float screenHeight = gl.height;
        float videoAspect = v.player.getVideoAspectRatio();
        float screenAspect = screenWidth / screenHeight;

        float scaleX, scaleY;

        float posX = v.pos.x / gl.width;
        float posY = v.pos.y / gl.height;

        posX = (posX * 2.0f) - 1.0f;
        posY = (posY * 2.0f) - 1.0f;
        posY = -posY;

        if (videoAspect > screenAspect) {
            // Video is wider than screen - fit to width (crop top/bottom)
            scaleX = 2.0f; // Full width in normalized coordinates (-1 to 1)
            scaleY = 2.0f / videoAspect * screenAspect; // Adjust height to maintain aspect
        } else {
            // Video is taller than screen - fit to height (crop sides)
            scaleY = 2.0f; // Full height
            scaleX = 2.0f * videoAspect / screenAspect; // Adjust width to maintain aspect
        }


// Position at center (0,0) in normalized coordinates
        videoQuad.setPosition(posX, posY, 0);
        videoQuad.scale(scaleX, scaleY, 1.0f);
        videoQuad.draw();
    }

    @Override
    public void visit(TextureItem v) {
        //Log.i("POS", "x: "+Float.toString(v.pos.x));
        setGuiItem(v, v.q);
        v.q.setTexture(v.image.getTextureId());
        v.q.draw();
    }
}

class Vector4 {
    public float x, y, z, w;

    // Constructors
    public Vector4() {
        this(0, 0, 0, 0);
    }

    public Vector4(float x, float y, float z, float w) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.w = w;
    }

    public Vector4(float x, float y) {
        this(x, y, 0, 0);
    }

    public Vector4(Vector4 other) {
        this(other.x, other.y, other.z, other.w);
    }

    // Copy
    public void copyFrom(Vector4 other) {
        this.x = other.x;
        this.y = other.y;
        this.z = other.z;
        this.w = other.w;
    }

    public Vector4 copy() {
        return new Vector4(this);
    }

    // Basic arithmetic (return new vector)
    public Vector4 add(Vector4 other) {
        return new Vector4(
                this.x + other.x,
                this.y + other.y,
                this.z + other.z,
                this.w + other.w
        );
    }

    public Vector4 subtract(Vector4 other) {
        return new Vector4(
                this.x - other.x,
                this.y - other.y,
                this.z - other.z,
                this.w - other.w
        );
    }

    public Vector4 multiply(float scalar) {
        return new Vector4(
                this.x * scalar,
                this.y * scalar,
                this.z * scalar,
                this.w * scalar
        );
    }

    public Vector4 multiply(Vector4 other) {
        return new Vector4(
                this.x * other.x,
                this.y * other.y,
                this.z * other.z,
                this.w * other.w
        );
    }

    public Vector4 divide(float scalar) {
        if (scalar == 0) {
            throw new ArithmeticException("Division by zero");
        }
        float inv = 1.0f / scalar;
        return new Vector4(
                this.x * inv,
                this.y * inv,
                this.z * inv,
                this.w * inv
        );
    }

    // In-place operations (modify this vector)
    public void addInPlace(Vector4 other) {
        this.x += other.x;
        this.y += other.y;
        this.z += other.z;
        this.w += other.w;
    }

    public void subtractInPlace(Vector4 other) {
        this.x -= other.x;
        this.y -= other.y;
        this.z -= other.z;
        this.w -= other.w;
    }

    public void multiplyInPlace(float scalar) {
        this.x *= scalar;
        this.y *= scalar;
        this.z *= scalar;
        this.w *= scalar;
    }

    public void multiplyInPlace(Vector4 other) {
        this.x *= other.x;
        this.y *= other.y;
        this.z *= other.z;
        this.w *= other.w;
    }

    public void divideInPlace(float scalar) {
        if (scalar == 0) {
            throw new ArithmeticException("Division by zero");
        }
        float inv = 1.0f / scalar;
        this.x *= inv;
        this.y *= inv;
        this.z *= inv;
        this.w *= inv;
    }

    // Vector operations
    public float dot(Vector4 other) {
        return this.x * other.x +
                this.y * other.y +
                this.z * other.z +
                this.w * other.w;
    }

    public float length() {
        return (float) Math.sqrt(x * x + y * y + z * z + w * w);
    }

    public float lengthSquared() {
        return x * x + y * y + z * z + w * w;
    }

    public float distance(Vector4 other) {
        float dx = this.x - other.x;
        float dy = this.y - other.y;
        float dz = this.z - other.z;
        float dw = this.w - other.w;
        return (float) Math.sqrt(dx*dx + dy*dy + dz*dz + dw*dw);
    }

    public void normalize() {
        float len = length();
        if (len > 0) {
            multiplyInPlace(1.0f / len);
        }
    }

    public Vector4 normalized() {
        Vector4 result = this.copy();
        result.normalize();
        return result;
    }


    public boolean isZero() {
        return x == 0 && y == 0 && z == 0 && w == 0;
    }

    // Component-wise operations
    public float min() {
        return Math.min(Math.min(x, y), Math.min(z, w));
    }

    public float max() {
        return Math.max(Math.max(x, y), Math.max(z, w));
    }

    public Vector4 abs() {
        return new Vector4(
                Math.abs(x),
                Math.abs(y),
                Math.abs(z),
                Math.abs(w)
        );
    }

    public Vector4 clamp(float min, float max) {
        return new Vector4(
                Math.max(min, Math.min(max, x)),
                Math.max(min, Math.min(max, y)),
                Math.max(min, Math.min(max, z)),
                Math.max(min, Math.min(max, w))
        );
    }

    public void clampInPlace(float min, float max) {
        x = Math.max(min, Math.min(max, x));
        y = Math.max(min, Math.min(max, y));
        z = Math.max(min, Math.min(max, z));
        w = Math.max(min, Math.min(max, w));
    }

    // Linear interpolation
    public Vector4 lerp(Vector4 target, float t) {
        return new Vector4(
                x + (target.x - x) * t,
                y + (target.y - y) * t,
                z + (target.z - z) * t,
                w + (target.w - w) * t
        );
    }

    public void lerpInPlace(Vector4 target, float t) {
        x += (target.x - x) * t;
        y += (target.y - y) * t;
        z += (target.z - z) * t;
        w += (target.w - w) * t;
    }

    // Comparison
    public boolean equals(Vector4 other, float epsilon) {
        return Math.abs(this.x - other.x) < epsilon &&
                Math.abs(this.y - other.y) < epsilon &&
                Math.abs(this.z - other.z) < epsilon &&
                Math.abs(this.w - other.w) < epsilon;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof Vector4)) return false;
        Vector4 other = (Vector4) obj;
        return Float.compare(this.x, other.x) == 0 &&
                Float.compare(this.y, other.y) == 0 &&
                Float.compare(this.z, other.z) == 0 &&
                Float.compare(this.w, other.w) == 0;
    }

    @Override
    public int hashCode() {
        int result = 17;
        result = 31 * result + Float.floatToIntBits(x);
        result = 31 * result + Float.floatToIntBits(y);
        result = 31 * result + Float.floatToIntBits(z);
        result = 31 * result + Float.floatToIntBits(w);
        return result;
    }

    // Static utility methods
    public static Vector4 add(Vector4 a, Vector4 b) {
        return a.add(b);
    }

    public static Vector4 subtract(Vector4 a, Vector4 b) {
        return a.subtract(b);
    }

    public static Vector4 multiply(Vector4 v, float scalar) {
        return v.multiply(scalar);
    }

    public static float dot(Vector4 a, Vector4 b) {
        return a.dot(b);
    }

    public static Vector4 zero() {
        return new Vector4(0, 0, 0, 0);
    }

    public static Vector4 one() {
        return new Vector4(1, 1, 1, 1);
    }

    public static Vector4 unitX() {
        return new Vector4(1, 0, 0, 0);
    }

    public static Vector4 unitY() {
        return new Vector4(0, 1, 0, 0);
    }

    public static Vector4 unitZ() {
        return new Vector4(0, 0, 1, 0);
    }

    public static Vector4 unitW() {
        return new Vector4(0, 0, 0, 1);
    }

    // Rectangle/UI helper methods
    public Vector4 topLeft(Vector4 size) {
        return new Vector4(
                this.x - size.x * 0.5f,
                this.y - size.y * 0.5f
        );
    }

    public Vector4 topRight(Vector4 size) {
        return new Vector4(
                this.x + size.x * 0.5f,
                this.y - size.y * 0.5f
        );
    }

    public Vector4 bottomLeft(Vector4 size) {
        return new Vector4(
                this.x - size.x * 0.5f,
                this.y + size.y * 0.5f
        );
    }

    public Vector4 bottomRight(Vector4 size) {
        return new Vector4(
                this.x + size.x * 0.5f,
                this.y + size.y * 0.5f
        );
    }

    // Print
    public void print() {
        Log.d("Vector4", String.format("(%.3f, %.3f, %.3f, %.3f)", x, y, z, w));
    }

    public void print(String tag) {
        Log.d(tag, String.format("(%.3f, %.3f, %.3f, %.3f)", x, y, z, w));
    }

    @Override
    public String toString() {
        return String.format("Vector4(%.3f, %.3f, %.3f, %.3f)", x, y, z, w);
    }
}


class ExtraDrawInfo {
    public Vector4 backgroundColor = new Vector4(1, 1, 1, 1);
    public Vector4 textColor = new Vector4(1, 1, 1, 1);
    public float edgeSmooth = 0;
}

class TouchTracker {
    // View bounds (screen coordinates of drawable region)
    private float viewOffsetX = 0;
    private float viewOffsetY = 0;
    private float viewWidth = 0;
    private float viewHeight = 0;
    private boolean useViewBounds = false;
    public int[] flags = new int[8];

    /**
     * Set the view bounds (drawable region) within the screen
     * @param x Left position of the view on screen
     * @param y Top position of the view on screen (accounting for status bar)
     * @param width Width of the drawable region
     * @param height Height of the drawable region
     */
    public void setViewBounds(float x, float y, float width, float height) {
        this.viewOffsetX = x;
        this.viewOffsetY = y;
        this.viewWidth = width;
        this.viewHeight = height;
        this.useViewBounds = true;
    }

    /**
     * Disable view bounds (use full screen coordinates)
     */
    public void disableViewBounds() {
        this.useViewBounds = false;
    }

    /**
     * Convert screen X to view X
     */
    private float screenToViewX(float screenX) {
        if (!useViewBounds) return screenX;
        return screenX - viewOffsetX;
    }

    /**
     * Convert screen Y to view Y
     */
    private float screenToViewY(float screenY) {
        if (!useViewBounds) return screenY;
        return screenY - viewOffsetY;
    }

    /**
     * Check if screen point is inside view bounds
     */
    private boolean isInViewBounds(float screenX, float screenY) {
        if (!useViewBounds) return true;
        return screenX >= viewOffsetX &&
                screenX <= viewOffsetX + viewWidth &&
                screenY >= viewOffsetY &&
                screenY <= viewOffsetY + viewHeight;
    }

    /**
     * Clamp view coordinates to view bounds
     */
    private float clampViewX(float viewX) {
        if (!useViewBounds) return viewX;
        return Math.max(0, Math.min(viewWidth, viewX));
    }

    private float clampViewY(float viewY) {
        if (!useViewBounds) return viewY;
        return Math.max(0, Math.min(viewHeight, viewY));
    }

    // Touch state flags
    public static class TouchState {
        public static final int NONE = 0;
        public static final int DOWN = 1;    // Just pressed this frame
        public static final int UP = 1 << 1;       // Just released this frame
        public static final int HELD = 1 << 2;     // Currently being held
        public static final int MOVED = 1 << 3;    // Moved while held
    }

    Stack<Integer> remove_touchs = new Stack<>();
    // Data structure to hold all info about a touch point
    private static class TouchPoint {
        int state = TouchState.NONE;

        // Current position (in view coordinates)
        float currentX;
        float currentY;

        // DOWN position (where finger first touched, in view coordinates)
        float downX;
        float downY;

        // Screen positions (for reference)
        float screenX;
        float screenY;
        float downScreenX;
        float downScreenY;

        // Previous position (for movement tracking)
        float prevX;
        float prevY;

        // Timing
        long downTime;
        long lastUpdateTime;

        // Movement tracking
        float totalDeltaX;
        float totalDeltaY;
        float lastDeltaX;
        float lastDeltaY;

        @Override
        public String toString() {
            return String.format("Touch[id=%d, state=%d, down=(%.1f,%.1f), current=(%.1f,%.1f)]",
                    hashCode(), state, downX, downY, currentX, currentY);
        }
    }

    // Store all active touch points
    private Map<Integer, TouchPoint> activeTouches = new HashMap<>();

    // Global state for any touch activity
    public int globalState = TouchState.NONE;

    public void updateTouch(MotionEvent event) {
        int action = event.getActionMasked();
        int pointerIndex = event.getActionIndex();
        int pointerId = event.getPointerId(pointerIndex);
        float screenX = event.getX(pointerIndex);
        float screenY = event.getY(pointerIndex);
        long currentTime = System.currentTimeMillis();

        // Convert to view coordinates
        float viewX = screenToViewX(screenX);
        float viewY = screenToViewY(screenY);

        // Reset global state for new event

        // Check if touch is within view bounds (for DOWN events)
        if ((action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) &&
                useViewBounds && !isInViewBounds(screenX, screenY)) {
            // Ignore touches outside view bounds
            Log.d("TouchTracker", "Ignoring touch outside view bounds: (" + screenX + ", " + screenY + ")");
            return;
        }
        //Log.i("INPUT", "updateTouch");

        switch (action) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN:
                // New touch detected - capture DOWN position
                TouchPoint newPoint = new TouchPoint();
                newPoint.state = TouchState.DOWN | TouchState.HELD;

                // Store screen positions
                newPoint.downScreenX = screenX;
                newPoint.downScreenY = screenY;
                newPoint.screenX = screenX;
                newPoint.screenY = screenY;

                // Set DOWN position (in view coordinates)
                newPoint.downX = viewX;
                newPoint.downY = viewY;

                // Set current position (same as down initially)
                newPoint.currentX = viewX;
                newPoint.currentY = viewY;
                newPoint.prevX = viewX;
                newPoint.prevY = viewY;

                // Set timing
                newPoint.downTime = currentTime;
                newPoint.lastUpdateTime = currentTime;

                // Reset movement
                newPoint.totalDeltaX = 0;
                newPoint.totalDeltaY = 0;
                newPoint.lastDeltaX = 0;
                newPoint.lastDeltaY = 0;

                activeTouches.put(pointerId, newPoint);
                flags[pointerIndex] |= TouchState.DOWN;

                globalState |= TouchState.DOWN;
                Log.d("TouchTracker", "DOWN at view: (" + viewX + ", " + viewY +
                        ") screen: (" + screenX + ", " + screenY + ") for pointer " + pointerId);
                break;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
            case MotionEvent.ACTION_CANCEL:
                // Touch released
                TouchPoint releasedPoint = activeTouches.get(pointerId);
                if (releasedPoint != null) {
                    releasedPoint.state = TouchState.UP;
                    releasedPoint.lastUpdateTime = currentTime;

                    // Store final positions
                    releasedPoint.currentX = viewX;
                    releasedPoint.currentY = viewY;
                    releasedPoint.screenX = screenX;
                    releasedPoint.screenY = screenY;
                }

                globalState |= TouchState.UP;
                flags[pointerIndex] |= TouchState.UP;

                // Remove after tracking UP
                remove_touchs.push(pointerId);
                Log.d("TouchTracker", "UP at view: (" + viewX + ", " + viewY +
                        ") screen: (" + screenX + ", " + screenY + ") for pointer " + pointerId);
                break;

            case MotionEvent.ACTION_MOVE:
                // Update all active pointers
                globalState |= TouchState.HELD;

                for (int i = 0; i < event.getPointerCount(); i++) {
                    int id = event.getPointerId(i);
                    TouchPoint movePoint = activeTouches.get(id);

                    if (movePoint != null) {
                        flags[id] |= TouchState.HELD;
                        float newScreenX = event.getX(i);
                        float newScreenY = event.getY(i);

                        // Convert to view coordinates
                        float newViewX = screenToViewX(newScreenX);
                        float newViewY = screenToViewY(newScreenY);

                        // Optional: Clamp to view bounds
                        float clampedViewX = clampViewX(newViewX);
                        float clampedViewY = clampViewY(newViewY);

                        // Calculate movement deltas (in view coordinates)
                        float deltaX = clampedViewX - movePoint.currentX;
                        float deltaY = clampedViewY - movePoint.currentY;

                        // Update movement tracking
                        movePoint.lastDeltaX = deltaX;
                        movePoint.lastDeltaY = deltaY;
                        movePoint.totalDeltaX += Math.abs(deltaX);
                        movePoint.totalDeltaY += Math.abs(deltaY);

                        // Update positions
                        movePoint.prevX = movePoint.currentX;
                        movePoint.prevY = movePoint.currentY;
                        movePoint.currentX = clampedViewX;
                        movePoint.currentY = clampedViewY;

                        // Store screen positions for reference
                        movePoint.screenX = newScreenX;
                        movePoint.screenY = newScreenY;

                        // Update state
                        movePoint.state = TouchState.HELD;
                        if (Math.abs(deltaX) > 0.1f || Math.abs(deltaY) > 0.1f) {
                            movePoint.state |= TouchState.MOVED;
                            globalState |= TouchState.MOVED;
                        }

                        movePoint.lastUpdateTime = currentTime;

                        // Check if touch moved outside bounds
                        boolean wasClamped = (newViewX != clampedViewX || newViewY != clampedViewY);
                        //Log.v("TouchTracker", "HELD at view: (" + clampedViewX + ", " + clampedViewY +
                        //") screen: (" + newScreenX + ", " + newScreenY + ") for pointer " + id);

                        if (wasClamped) {
                            //Log.v("TouchTracker", "Touch clamped to bounds: (" + clampedViewX + ", " + clampedViewY +
                                    //") original: (" + newViewX + ", " + newViewY + ") for pointer " + id);
                        } else {
                            //Log.v("TouchTracker", "HELD at view: (" + clampedViewX + ", " + clampedViewY +
                                    //") screen: (" + newScreenX + ", " + newScreenY + ") for pointer " + id);
                        }
                    }
                }
                break;
        }
    }
    public void removeTouches()
    {
        for(Integer i : remove_touchs)
        {
            activeTouches.remove(i);
        }
        remove_touchs.clear();
    }

    // Query methods for specific touch points (all return view coordinates)

    public float getDownX(int pointerId) {
        TouchPoint point = activeTouches.get(pointerId);
        return point != null ? point.downX : 0;
    }

    public float getDownY(int pointerId) {
        TouchPoint point = activeTouches.get(pointerId);
        return point != null ? point.downY : 0;
    }

    public float getCurrentX(int pointerId) {
        TouchPoint point = activeTouches.get(pointerId);
        return point != null ? point.currentX : 0;
    }

    public float getCurrentY(int pointerId) {
        TouchPoint point = activeTouches.get(pointerId);
        return point != null ? point.currentY : 0;
    }

    // Screen coordinate getters
    public float getScreenX(int pointerId) {
        TouchPoint point = activeTouches.get(pointerId);
        return point != null ? point.screenX : 0;
    }

    public float getScreenY(int pointerId) {
        TouchPoint point = activeTouches.get(pointerId);
        return point != null ? point.screenY : 0;
    }

    public float getDownScreenX(int pointerId) {
        TouchPoint point = activeTouches.get(pointerId);
        return point != null ? point.downScreenX : 0;
    }

    public float getDownScreenY(int pointerId) {
        TouchPoint point = activeTouches.get(pointerId);
        return point != null ? point.downScreenY : 0;
    }

    // Get the DOWN position for the primary touch (first finger)
    public float getPrimaryDownX() {
        if (activeTouches.isEmpty()) return 0;
        return activeTouches.values().iterator().next().downX;
    }

    public float getPrimaryDownY() {
        if (activeTouches.isEmpty()) return 0;
        return activeTouches.values().iterator().next().downY;
    }

    // Get distance moved from DOWN position
    public Vector4 getDistanceFromDownVec(int pointerId) {
        TouchPoint point = activeTouches.get(pointerId);
        if (point == null) return new Vector4(0.0f, 0.0f, 0.0f, 0.0f);

        float dx = point.currentX - point.downX;
        float dy = point.currentY - point.downY;
        return new Vector4(dx, dy, 0.0f, 0.0f);
    }
    public float getDistanceFromDown(int pointerId) {
        TouchPoint point = activeTouches.get(pointerId);
        if (point == null) return 0;

        float dx = point.currentX - point.downX;
        float dy = point.currentY - point.downY;
        return (float) Math.sqrt(dx*dx + dy*dy);
    }

    // Get movement deltas
    public float getDeltaX(int pointerId) {
        TouchPoint point = activeTouches.get(pointerId);
        return point != null ? point.lastDeltaX : 0;
    }

    public float getDeltaY(int pointerId) {
        TouchPoint point = activeTouches.get(pointerId);
        return point != null ? point.lastDeltaY : 0;
    }

    public float getTotalMovementX(int pointerId) {
        TouchPoint point = activeTouches.get(pointerId);
        return point != null ? point.totalDeltaX : 0;
    }

    public float getTotalMovementY(int pointerId) {
        TouchPoint point = activeTouches.get(pointerId);
        return point != null ? point.totalDeltaY : 0;
    }

    // State checking
    public boolean isPointerDown(int pointerId) {
        TouchPoint point = activeTouches.get(pointerId);
        return point != null && (point.state & TouchState.DOWN) != 0;
    }

    public boolean isPointerHeld(int pointerId) {
        TouchPoint point = activeTouches.get(pointerId);
        return point != null && (point.state & TouchState.HELD) != 0;
    }

    public boolean isPointerMoved(int pointerId) {
        TouchPoint point = activeTouches.get(pointerId);
        return point != null && (point.state & TouchState.MOVED) != 0;
    }

    // Global state queries
    public boolean isAnyTouchDown() {
        return (globalState & TouchState.DOWN) != 0;
    }

    public boolean isAnyTouchHeld() {
        return (globalState & TouchState.HELD) != 0;
    }

    public boolean isAnyTouchMoved() {
        return (globalState & TouchState.MOVED) != 0;
    }

    public boolean isAnyTouchUp() {
        return (globalState & TouchState.UP) != 0;
    }

    // View bounds getters
    public float getViewOffsetX() { return viewOffsetX; }
    public float getViewOffsetY() { return viewOffsetY; }
    public float getViewWidth() { return viewWidth; }
    public float getViewHeight() { return viewHeight; }
    public boolean isUsingViewBounds() { return useViewBounds; }

    /**
     * Convert view coordinates to screen coordinates
     */
    public float viewToScreenX(float viewX) {
        if (!useViewBounds) return viewX;
        return viewX + viewOffsetX;
    }

    public float viewToScreenY(float viewY) {
        if (!useViewBounds) return viewY;
        return viewY + viewOffsetY;
    }

    // Utility methods
    public int getActivePointerCount() {
        return activeTouches.size();
    }

    public boolean hasPointer(int pointerId) {
        return activeTouches.containsKey(pointerId);
    }

    public void printAllTouches() {
        for (Map.Entry<Integer, TouchPoint> entry : activeTouches.entrySet()) {
            Log.d("TouchTracker", "Pointer " + entry.getKey() + ": " + entry.getValue());
        }
    }

    public void reset() {
        activeTouches.clear();
        globalState = TouchState.NONE;
    }
}


enum Align
{
    DEFAULT,
    CENTER,
    CENTER_TOP,
    LEFT,
    RIGHT,
}
class ModifierBuilder
{
    enum Positioning
    {
        DEFAULT,
        ABSOLUTE,
        RELATIVE,
        ALIGN,
    }
    public interface Drag
    {
        public boolean get(GUIItem it, Vector4 drag_offset);
    }
    public ModifierBuilder setStartRelPos(float x, float y){
        start_rel_pos_x = x;
        start_rel_pos_y = y;
        set_rel_start_pos = true;
        pos_type = Positioning.RELATIVE;
        return this;
    }
    public ModifierBuilder setStartAbsPos(float x, float y){
        start_abs_pos_x = x;
        start_abs_pos_y = y;
        set_abs_start_pos = true;
        pos_type = Positioning.RELATIVE;
        return this;
    }

    public ModifierBuilder align(Align align){
        this.align = align;
        pos_type = Positioning.ALIGN;
        return this;
    }
    public ModifierBuilder setBorderColor(float r, float g, float b, float a){
        this.border_color.x = r;
        this.border_color.y = g;
        this.border_color.z = b;
        this.border_color.w = a;
        return this;
    }
    public ModifierBuilder setBorderThickness(float border_thickness){
        this.border_thickness = border_thickness;
        return this;
    }
    public ModifierBuilder setBorderRadius(float w){
        this.border = w;
        return this;
    }
    public ModifierBuilder setSize(float w, float h){
        this.w = w;
        this.h = h;
        return this;
    }
    public ModifierBuilder fillWidth(){
        this.fill_width = true;
        return this;
    }
    public ModifierBuilder setDragFuncUp(Drag d){
        drag_func_up = d;
        return this;
    }
    public ModifierBuilder setDragFunc(Drag d){
        drag_func = d;
        return this;
    }
    public Drag drag_func;
    public Drag drag_func_up;
    public boolean fill_width;

    public boolean set_rel_start_pos;
    public float start_rel_pos_x;
    public float start_rel_pos_y;

    public boolean set_abs_start_pos;
    public float start_abs_pos_x;
    public float start_abs_pos_y;
    public Positioning pos_type = Positioning.DEFAULT;

    public Align align = Align.DEFAULT;
    public float w;
    public float h;
    public float border;
    public Vector4 border_color = new Vector4();
    public float border_thickness;
}

class GUIManager {
    public int screen_frames;
    public  NavItem cur_nav;
    public Vector4 _drag_offset = new Vector4();
    float cursor_timer = 0.0f;
    Map<Integer, GUIItem> items;
    Stack<GUIItem> stack_its = new Stack<>();
    Set<Integer> items_set = new HashSet<>();
    MyGLRenderer opengl_rend;
    DrawVisitor draw_visitor;
    List<Font.Glyph> glyphs = new ArrayList<>();
    LinearAlloc<TextItem> texts_items = new LinearAlloc<>(TextItem::new, 64);
    LinearAlloc<RectItem> rect_items = new LinearAlloc<>(RectItem::new, 64);
    Font font;
    TouchTracker touch;

    int cur_letters = 0;
    int totalLetters = 1024 * 4;
    LetterDraw[] letters = new LetterDraw[totalLetters];
    GUIItem drag_item;

    public  GUIItem root = new RectItem();
    public GUIItem cur_parent;
    public void end_frame()
    {
        touch.globalState = TouchTracker.TouchState.NONE;
        opengl_rend.input_field_text_changed = false;
        if(opengl_rend.input_field_cursor_time > 2.0f)
        {
            opengl_rend.input_field_cursor_time = 0.0f;
        }
        touch.removeTouches();
        screen_frames++;
    }
    public void new_frame()
    {
        stack_its.clear();
        opengl_rend.input_field_cursor_time += opengl_rend.dt;
        cur_letters = 0;
        items_set.clear();
        cur_parent = root;
        root.children.clear();
        root.cursor.x = 0.0f;
        root.cursor.y = 0.0f;
        root.cursorAdvanceH = false;
        root.pos.x = 0.0f;
        root.pos.y = 100.0f;
        root.size.x = opengl_rend.width;
        root.size.y = opengl_rend.height;
        root.isRoot = true;
        texts_items.clear();
        rect_items.clear();

        // safe removal
        items.entrySet().removeIf(entry -> !entry.getValue().wasUsed);
        //touch.reset();
    }
    public GUIManager (MyGLRenderer gl) throws IOException {
        this.opengl_rend = gl;
        this.draw_visitor = new DrawVisitor(gl, this);
        font = new Font(gl.context, "images/custom-msdf.json");
        // FILL the array with actual objects
        for (int i = 0; i < totalLetters; i++) {
            letters[i] = new LetterDraw();
        }
        touch = gl.touch;
    }
    RectItem returnRect()
    {
        return new RectItem();
    }
    <T extends  GUIItem> T guiGetItem(Integer id, Supplier<T> factory)
    {
        GUIItem item;
        if(items_set.contains(id))
        {
            Log.e("error", "duplicate key");
            return null;
        }
        else {
            item = items.get(id);
            if (item == null) {
                item = factory.get();
                items.put(id, item);
                item.first_frame = true;
            }
            else
                item.first_frame = false;

            item.children.clear();
            items_set.add(id);
            cur_parent.children.add(item);
            item.pos = getCursorAbsolutoPos();
            item.size = cur_parent.size.copy();
            item.border_thickness = 0.0f;
            //item.drag = cur_parent.drag;
            item.wasUsed = true;
        }
        item.cursor.x = 0.0f;
        item.cursor.y = 0.0f;

        return (T) item;
    }
    public void default_mod(GUIItem item, ModifierBuilder mod)
    {
        if(mod != null) {
            item.edgeSmooth = mod.border;
            item.border_thickness = mod.border_thickness;
            item.border_color = mod.border_color;
            if(mod.w != 0.0f)
                item.size.x = mod.w;
            if(mod.h != 0.0f)
                item.size.y = mod.h;

            Vector4 start_pos = getCursorAbsolutoPos();
            switch(mod.align)
            {
                case DEFAULT:
                {

                    item.pos.x += item.size.x*0.5f;
                    item.pos.y += item.size.y*0.5f;
                }break;
                case CENTER_TOP:
                {
                    start_pos = cur_parent.pos.copy();
                    float iszx = item.size.x;

                    if((cur_parent.pos.x + iszx) < (cur_parent.pos.x + cur_parent.size.x))
                        start_pos.x += cur_parent.size.x * 0.5f;
                    //start_pos.y += cur_parent.size.y * 0.5f;
                }break;
                default:
                    assert(false);
            }
            item.pos = start_pos;
        }
        //item.pos.x += item.size.x*0.5f;
        item.pos.y += item.size.y*0.5f;

    }
    public void begin_area(String label, ModifierBuilder mod)
    {
        RectItem item = guiGetItem(label.hashCode(), RectItem::new);
        item.no_draw = true;

        //if(label.equals("other_screen"))
            //cur_parent.drag.print();

        stack_its.push(cur_parent);
        dragCallbackLogic(item, mod);

        if(mod != null) {
            item.edgeSmooth = mod.border;
            item.border_thickness = mod.border_thickness;
            item.border_color = mod.border_color;
            if (mod.w != 0.0f)
                item.size.x = mod.w;
            if (mod.h != 0.0f)
                item.size.y = mod.h;
            Vector4 start_pos = item.pos;
            switch(mod.align)
            {
                case DEFAULT:
                {
                }break;
                case CENTER_TOP:
                {
                    start_pos = cur_parent.pos;
                    start_pos.x += cur_parent.size.x * 0.5f;
                    start_pos.x -= mod.w * 0.5f;
                    //start_pos.y -= mod.h * 0.5f;
                    //start_pos.y += cur_parent.size.y * 0.5f;
                }break;
                default:
                    assert(false);
            }
            item.pos = start_pos;
        }

        item.pos.x += cur_parent.drag.x;
        item.pos.y += cur_parent.drag.y;
        cur_parent = item;
        /*
        if(label.equals("area"))
        {
            Log.i("screen", "after");
            getCursorAbsolutoPos().print();
        }
         */
    }
    public void pop_area()
    {
        cur_parent = stack_its.pop();
    }
    public int get_letters_idx(int wants)
    {
        int ret = cur_letters;
        cur_letters += wants;
        assert(cur_letters < totalLetters);
        return ret;
    }
    record TextInfo(TextItem t, float line_width){}
    public TextInfo text(String str, Vector4 textColor, float textScale){
        // Default parameter handling (textScale defaults to 1.0 if not provided)
        if (textScale == 0) {
            textScale = 1.0f;
        }

        // Clear glyphs
        glyphs.clear();

        // Convert UTF-8 string to UTF-32 code points
        int[] utf32Chars = new int[512];
        int totalChars = 0;
        totalChars = utf8ToUtf32(str, utf32Chars);

        if (totalChars >= 512) {
            return null;
        }

        // Get or create text item
        TextItem textItem = texts_items.get();
        cur_parent.children.add(textItem);
        textItem.pos = getCursorAbsolutoPos();
        textItem.letters_idx = get_letters_idx(totalChars);
        textItem.totalLetters = totalChars;

        // Layout the text
        font.layoutText(utf32Chars, 0, 0);

        if(font.glyph_placs.size() == 0 ) return null;
        float startXOffset = -textScale * font.glyph_placs.get(0).srcRect.width * 0.25f;

        // Calculate line width
        float lineWidth = font.getTextWidth(utf32Chars) * textScale;

        int prevSize = cur_parent.children.size();

        int i = 0;
        //Vector4 curCursor = getCursorAbsolutoPos();
        for (Font.GlyphPlacement g : font.glyph_placs) {
            LetterDraw curLetter = letters[textItem.letters_idx + i];

            float fontImgSize = 1024.0f;

            // Original glyph dimensions
            float origWidth = g.srcRect.width;
            float origHeight = g.srcRect.height;

            // Scaled dimensions
            float scaledWidth = origWidth * textScale;
            float scaledHeight = origHeight * textScale;

            // Calculate UV coordinates
            float xOffset = (float)g.srcRect.x / fontImgSize;
            float yOffset = (float)g.srcRect.y / fontImgSize;
            float uvXSize = origWidth / fontImgSize;
            float uvYSize = origHeight / fontImgSize;

            // Position calculation
            curLetter.posX = (int) ((g.destX * textScale) +  scaledWidth * 0.5f + startXOffset);
            curLetter.posY = (int) ((g.destY * textScale) +  scaledHeight * 0.5f);

            // Convert UVs to fixed point (UINT16_MAX representation)
            curLetter.uvPosX = (int) (xOffset * 65535);  // UINT16_MAX = 65535
            curLetter.uvPosY = (int) (yOffset * 65535);
            curLetter.uvSzX = (int) (uvXSize * 65535);
            curLetter.uvSzY = (int) (uvYSize * 65535);

            // Set scaled dimensions
            curLetter.szX = (int) scaledWidth;
            curLetter.szY = (int) scaledHeight;

            // Convert color from 0-1 float to 0-255 int
            curLetter.r = (char) (textColor.x * 255);
            curLetter.g = (char) (textColor.y * 255);
            curLetter.b = (char) (textColor.z * 255);
            curLetter.a = (char) (textColor.w * 255);

            i++;
        }

        // Advance cursor
        if (cur_parent.cursorAdvanceH) {
            cur_parent.cursor.x += lineWidth;
        } else {
            cur_parent.cursor.y += font.getCommon().lineHeight * textScale;
        }

        return new TextInfo(textItem, lineWidth);
    }

    // Helper method for UTF-8 to UTF-32 conversion
    private int utf8ToUtf32(String str, int[] utf32Chars) {
        int length = str.length();
        int count = 0;

        for (int i = 0; i < length && count < utf32Chars.length; i++) {
            char c = str.charAt(i);

            if (Character.isHighSurrogate(c) && i + 1 < length) {
                // Surrogate pair (UTF-16 to UTF-32)
                char low = str.charAt(i + 1);
                if (Character.isLowSurrogate(low)) {
                    utf32Chars[count++] = Character.toCodePoint(c, low);
                    i++; // Skip the low surrogate
                } else {
                    utf32Chars[count++] = c; // Invalid surrogate pair, treat as single char
                }
            } else {
                utf32Chars[count++] = c; // Single UTF-16 code unit (BMP character)
            }
        }

        return count;
    }
    public void drawItem(GUIItem item)
    {
        if(!item.isRoot)
            item.accept(draw_visitor);
        for(GUIItem ch : item.children)
        {
            drawItem(ch);
        }
    }
    public float getLineWidth(String str) {
        // Clear glyph placements
        font.glyph_placs.clear(); // Assuming Font has this list

        // Convert UTF-8 string to UTF-32 code points
        int[] utf32Chars = new int[512];
        int totalChars = utf8ToUtf32(str, utf32Chars);

        if (totalChars >= 512) {
            return 0.0f;
        }

        // Layout the text (populates glyph_placs)
        font.layoutText(utf32Chars, 0, 0);

        // Calculate width from glyph placements
        float maxX = 0.0f;
        for (Font.GlyphPlacement g : font.glyph_placs) {
            float glyphRight = g.destX + g.advance;
            if (glyphRight > maxX) {
                maxX = glyphRight;
            }
        }

        return maxX; // Return the width in pixels
    }
    public void advanceCursor(Vector4 sz) {
        if (cur_parent.cursorAdvanceH) {
            cur_parent.cursor.x += sz.x;
        } else {
            cur_parent.cursor.y += sz.y;
        }
    }
    public boolean isCursorInArea(Vector4 start, Vector4 size) {
        // Assuming input_man is a field in your GUIManager
        float cx = touch.getCurrentX(0);
        float cy = touch.getCurrentY(0);

        boolean xAxis = cx >= start.x && cx <= (start.x + size.x);
        boolean yAxis = cy >= start.y && cy <= (start.y + size.y);

        return xAxis && yAxis;
    }
    public Vector4 get_item_top_left(Vector4 pos, Vector4 size) {
        return new Vector4(
                pos.x - size.x * 0.5f,
                pos.y - size.y * 0.5f,
                0.0f,
                0.0f
        );
    }
    public Vector4 getCursorAbsolutoPos()
    {
        return Vector4.add(cur_parent.cursor.add(cur_parent.pos), cur_parent.drag);
    }
    public void dragCallbackLogic(GUIItem item, ModifierBuilder mod)
    {
        //Log.i("drag", Boolean.toString(drag_item == null));
        if(mod == null) return;
        if(mod.drag_func != null && touch.getDistanceFromDown(0) > 50.0)
        {
            _drag_offset = touch.getDistanceFromDownVec(0);
            if(drag_item == item) {
                mod.drag_func.get(item, _drag_offset);
            }
            if(drag_item == null) {
                if(mod.drag_func.get(item, _drag_offset))
                    drag_item = item;
            }
        }
        if(touch.isAnyTouchUp())
        {
            if(mod.drag_func_up != null)
            {
                mod.drag_func_up.get(item, _drag_offset);
            }
            item.freeze_drag_y_axis = false;
            item.freeze_drag_x_axis = false;
            item.drag.x = 0.0f;
            item.drag.y = 0.0f;
            drag_item = null;
            _drag_offset.x = 0.0f;
            _drag_offset.y = 0.0f;
        }
    }
    public void setItemStartPos(GUIItem i, ModifierBuilder mod, GUIItem parent)
    {
        if(mod == null ) return;
        if(mod.set_abs_start_pos) {
            i.pos.x = mod.start_abs_pos_x + parent.drag.x;
            i.pos.y = mod.start_abs_pos_y + parent.drag.y;
        }
        else if(mod.set_rel_start_pos) {
            i.pos.x = parent.pos.x + parent.size.x * mod.start_rel_pos_x;
            i.pos.y = parent.pos.y + parent.size.y * mod.start_rel_pos_y;
        }
        //i.cursor.x = 0.0f;
        //i.cursor.y = 0.0f;
        //Log.i("ABS", "pos");

    }
    public void video(String str, ModifierBuilder mod)
    {
        GUIItem item = guiGetItem(str.hashCode(), VideoItem::new);

        ((VideoItem)item).player = opengl_rend.videoPlayer;

        Vector4 container_sz = cur_parent.size;
        //getCursorAbsolutoPos().print();
        //cur_parent.pos.print();

        setItemStartPos(item, mod, cur_parent);
        item.pos.x += container_sz.x*0.5f;
        item.pos.y += container_sz.y*0.5f;
        dragCallbackLogic(item, mod);
        if (touch.isAnyTouchUp()) {
            float x = touch.getCurrentX(0);
            ((Activity)opengl_rend.glSurfaceView.getContext()).runOnUiThread(() -> {
                float touch_x = x;
                float p = touch_x / opengl_rend.width;
                long dur = opengl_rend.videoPlayer.player.getDuration();
                long l = (long) ((double) dur * (double) p);
                //opengl_rend.videoPlayer.pr(p);
                opengl_rend.videoPlayer.seekTo(l);
            });
        }
        //item.size.x = 1000.0f;
        //item.size.y = 1000.0f;
    }
    public void input_field(String label, String show, Consumer<String> text_change, ModifierBuilder mod)
    {
        InputTextInfo info = (InputTextInfo) MyGLRenderer.globals.get(label);
        if(info == null)
        {
            MyGLRenderer.globals.put(label, new InputTextInfo());
            info = (InputTextInfo) MyGLRenderer.globals.get(label);

        }

        Integer id = label.hashCode();
        GUIItem item = guiGetItem(id, RectItem::new);
        item.edgeSmooth = 50.0f;
        item.size.x = cur_parent.size.x;
        item.size.y = 100.0f;
        item.pos.x += item.size.x * 0.5f;
        item.pos.y += item.size.y * 0.5f;


        Vector4 start_pos = getCursorAbsolutoPos();
        stack_its.push(cur_parent);
        cur_parent = item;

        //Log.i("POS", "1 x "+Float.toString(item.pos.x));


        //opengl_rend.
        float szy =  font.getCommon().lineHeight;
        cur_parent.cursor.x -= item.size.x * 0.5f - 30.0f;
        cur_parent.cursor.y -= szy * 0.5f;

        assert info != null;
        info.str = show;
        String in_str = info.str;
        float line_width = getLineWidth(in_str);
        //Log.i("TIME", Float.toString(opengl_rend.input_field_cursor_time));
        //if(opengl_rend.input_field_text_changed) {
        item.cur_cursor_character = Math.clamp(item.cur_cursor_character, 0, font.glyph_placs.size());


        if(opengl_rend.input_field_cursor_time < 1.0f && opengl_rend.keyboard_showing){
            float cursor_x = 0.0f;
            if(!font.glyph_placs.isEmpty() && item.cur_cursor_character > 0 ) {
                Font.GlyphPlacement g = null;
                if(item.cur_cursor_character >= font.glyph_placs.size())
                {
                    g = font.glyph_placs.get(font.glyph_placs.size() - 1);
                }
                else
                {
                    g = font.glyph_placs.get(item.cur_cursor_character - 1);
                }
                if (g != null) {
                    cursor_x = g.destX + g.advance;
                }
            }
            RectItem cursor = rect_items.get();
            cur_parent.children.add(cursor);
            cursor.pos = getCursorAbsolutoPos();
            cursor.pos.y += 20.0f;
            cursor.pos.x += cursor_x;
            cursor.size.x = 6.0f;
            cursor.size.y = 50.0f;
            cursor.color = opengl_rend.BLACK;
            Vector4 pos = cursor.pos;
            //Log.i("POS", "x "+Float.toString(pos.x) + "y "+Float.toString(pos.y));
        }


        text(in_str, opengl_rend.BLACK, 1.0f);

        Vector4 top_left = get_item_top_left(item.pos, item.size);

        //Log.i("SELECTION", "new selection "+Integer.toString(item.cur_cursor_character));
        if(isCursorInArea(top_left, item.size)) {
            if (touch.isAnyTouchUp()) {
                float touch_x =  touch.getCurrentX(0);

                int cur_idx = 0;
                float absx = getCursorAbsolutoPos().x;
                for(Font.GlyphPlacement gl : font.glyph_placs)
                {
                    float cur_x = absx + gl.destX + gl.advance;
                    if(cur_x > touch_x) break;
                    cur_idx++;
                }
                item.cur_cursor_character = cur_idx;
                InputTextInfo finalInfo = info;
                int finalCur_idx = cur_idx;
                opengl_rend.keyboard.post(()->{
                    opengl_rend.keyboard.setText(finalInfo.str);
                    int start = opengl_rend.keyboard.getSelectionStart();
                    Log.i("SELECTION", "selection "+Integer.toString(start));

                });
                opengl_rend.showKeyboard(info);
            }
        }
        InputTextInfo finalInfo1 = info;
        opengl_rend.keyboard.post(()->{
            if(opengl_rend.text_added > 0)
            {
                item.cur_cursor_character += opengl_rend.text_added;
                Log.i("CURSOR", Integer.toString(item.cur_cursor_character));
                text_change.accept(opengl_rend.keyboard.getText().toString());
            }
            if(opengl_rend.text_deleted > 0)
            {
                Log.i("CURSOR", "prev "+Integer.toString(item.cur_cursor_character));
                if(item.cur_cursor_character < (opengl_rend.keyboard.length() - 1))
                    item.cur_cursor_character -= opengl_rend.text_deleted;
                Log.i("CURSOR", Integer.toString(item.cur_cursor_character));
                text_change.accept(opengl_rend.keyboard.getText().toString());
            }
            item.cur_cursor_character = (int) Math.clamp(item.cur_cursor_character, 0, opengl_rend.keyboard.length());
            opengl_rend.keyboard.setSelection(item.cur_cursor_character);
            opengl_rend.text_added = 0;
            opengl_rend.text_deleted = 0;

        });
        //Log.i("CURSOR TEXT", "addr " +finalInfo1.str);
        if(!info.str.equals(show))
        {
            //text_change.accept(info.str);

        }
        //Log.i("POS", "3 x "+Float.toString(item.pos.x));
        cur_parent = stack_its.pop();
        advanceCursor(item.size);
    }
    public void pop_nav_screen(NavItem n)
    {
        if(!n.screens_stack.isEmpty())
        {
            n.screen_idx = n.screens_stack.pop();
        }
    }
    public void push_nav_screen(NavItem n, String new_idx)
    {
        String old_idx = n.screen_idx;
        int sz = n.screens_stack.size();
        if(sz > 0 && n.screens_stack.peek().equals(new_idx))
        {
            n.screen_idx = n.screens_stack.pop();
        }
        else {
            n.screens_stack.push(old_idx);
            n.screen_idx = new_idx;
        }
        screen_frames = 0;
    }
    public ScreenInfo getScreenByName(String name, List<ScreenInfo> screens)
    {
        for(ScreenInfo s : screens)
        {
            if(s.name.equals(name)) return s;
        }
        return null;
    }
    public void nav(String label, List<ScreenInfo> screens)
    {
        NavItem item = guiGetItem(label.hashCode(), NavItem::new);
        cur_nav = item;
        if(item.screen_idx == null) item.screen_idx = screens.get(0).name;

        this.begin_area("_root", new ModifierBuilder()
                .setStartAbsPos(item.cur_window_offset.x, 0.0f)
                .setDragFuncUp((GUIItem i, Vector4 drag_offset)-> {
                    float offset = drag_offset.x / opengl_rend.width;
                    int new_idx = 0;
                    float deltax = Math.abs(touch.getDeltaX(0));
                    if(Math.abs(offset) > 0.4 || deltax > 40.0f)
                    {
                        ScreenInfo cur = getScreenByName(item.screen_idx, screens);
                        String next_screen_name;
                        if(cur != null) {
                            if (offset > 0)
                                next_screen_name = cur.other_screens[0];
                            else
                                next_screen_name = cur.other_screens[1];
                            if(!next_screen_name.isEmpty())
                            {
                                ScreenInfo new_s = getScreenByName(next_screen_name, screens);
                                push_nav_screen(item, new_s.name);
                            }
                        }
                    }
                    //Log.i("OFFSET", Float.toString(offset));
                    if (i.freeze_drag_x_axis)
                    {
                        if(drag_offset.y > 200.0f)
                        {
                        }
                        if(drag_offset.y < -200.0f)
                        {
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
                        float deltax = Math.abs(touch.getDeltaX(0));
                        Log.i("daltax", Float.toString(deltax));

                        if (x > 50.0f || deltax > 40.0f) {
                            //Log.i("VECTORma", "frooze y");
                            i.freeze_drag_y_axis = true;
                        }
                        return false;
                    }
                    return true;
                }));

        Vector4 root_drag = cur_parent.drag;


        this.begin_area("screen_"+item.screen_idx, new ModifierBuilder()
                .setStartAbsPos(0.0f , 0.0f));
        for(ScreenInfo s : screens)
        {
            if(s.name == item.screen_idx)
            {
                s.func.run();
            }
        }
        this.pop_area();

        this.pop_area();

    }
    public void texture(String label, GUITexture tex, ModifierBuilder mod)
    {
        Integer id = label.hashCode();
        TextureItem item = guiGetItem(id, TextureItem::new);
        item.q = MyGLRenderer.texQuad;

        //GUIItem prev_p = cur_parent;

        item.size.x = 100.0f;
        item.size.y = 100.0f;

        default_mod(item, mod);

        //cur_parent.cursor.y -= item.size.y*0.5f;
        //cur_parent.cursor.x -= item.size.x*0.5f;
        advanceCursor(item.size);
        item.image = tex;

    }
    public boolean button(String str, ModifierBuilder mod)
    {
        Integer id = str.hashCode();
        GUIItem item = guiGetItem(id, RectItem::new);
        item.edgeSmooth = 50.0f;
        item.border_thickness = 2.0f;

        //GUIItem prev_p = cur_parent;

        //Vector4 prev_cursor = cur_parent.cursor;
        Vector4 start_pos = getCursorAbsolutoPos();
        stack_its.push(cur_parent);
        GUIItem prev_par = cur_parent;
        cur_parent = item;
        float line_width = getLineWidth(str);
        float paddingx = 20.0f;
        float paddingy = 20.0f;
        float text_scale = 1.0f;
        float szy =  font.getCommon().lineHeight + 20 + paddingy * 2.0f;
        float szx = line_width + szy;
        if(mod.fill_width)
        {
            szx = cur_parent.size.x;
        }
        switch(mod.pos_type){
            case DEFAULT:
            {
                cur_parent.cursor.x += szy * 0.5f;
                item.pos = start_pos.copy();
            }break;
            case RELATIVE:
            {
                cur_parent.cursor.x += szy * 0.5f;
                setItemStartPos(item, mod, prev_par);
            }break;
            case ALIGN:
            {
                switch (mod.align)
                {
                    case DEFAULT:
                    {
                        cur_parent.cursor.x += szy * 0.5f;

                    }break;
                    case CENTER:
                    {
                        cur_parent.cursor.x += szx * 0.5;
                        cur_parent.cursor.x -= line_width * 0.5;
                    }break;
                    case LEFT:
                    {
                        //cur_parent.cursor.x -= szx * 0.5;
                        cur_parent.cursor.x += szy * 0.5f;
                    }break;
                    case RIGHT:
                    {
                        cur_parent.cursor.x += szx;
                        cur_parent.cursor.x -= line_width;
                    }break;
                }
            }break;
        }
        // placing the start of the line at the center of the box first
        //centralizing the text
        cur_parent.cursor.y -= font.getCommon().lineHeight * text_scale * 0.5;
        cur_parent.cursor.y += szy * 0.5f;
        text(str, opengl_rend.BLACK, text_scale);

        //item.pos.y = 0.0f;
        item.pos.x += szx * 0.5;
        item.pos.y += szy * 0.5;
        item.size.x = szx;
        item.size.y = szy;

        Vector4 top_left = get_item_top_left(item.pos, item.size);


        cur_parent = stack_its.pop();
        //cur_parent.cursor = prev_cursor;

        float marginx = 20.0f;
        float marginy = 20.0f;

        advanceCursor(Vector4.add(item.size, new Vector4(marginx, marginy)));
        if(isCursorInArea(top_left, item.size)) {
            if(touch.isAnyTouchUp()) {
                item.clickedTime = GUIItem.BUTTON_TIME_START;
                item.clickedPosX = touch.getPrimaryDownX();
                item.clickedPosY = touch.getPrimaryDownY();
                return true;
            }
        }
        return false;
    }
}