package com.example.java_gui;
import android.opengl.GLES30;
import android.util.Log;

interface ShaderFuncs
{
    public void getUniformLocations();
}
public abstract class Shader implements ShaderFuncs {
    private static final String TAG = "Shader";

    protected int programId;

    // Common attributes
    protected int positionHandle;
    protected int uvHandle;

    // Common uniforms
    protected int projectionMatrixHandle;
    protected int modelMatrixHandle;

    public int textureHandle;
    public int clickPosTimeHandle;
    public int borderThickness;
    public int uvSizeOffsetHandle;
    public int rectSizeHandle;
    public int radiusHandle;
    public int colorHandle;
    public int borderColorHandle;


    public Shader(String vertexCode, String fragmentCode) {
        compileShader(vertexCode, fragmentCode);
        getUniformLocations();
    }

    protected void compileShader(String vertexCode, String fragmentCode) {
        int vertexShader = loadShader(GLES30.GL_VERTEX_SHADER, vertexCode);
        int fragmentShader = loadShader(GLES30.GL_FRAGMENT_SHADER, fragmentCode);

        programId = GLES30.glCreateProgram();
        GLES30.glAttachShader(programId, vertexShader);
        GLES30.glAttachShader(programId, fragmentShader);
        GLES30.glLinkProgram(programId);

        // Check link status
        int[] linkStatus = new int[1];
        GLES30.glGetProgramiv(programId, GLES30.GL_LINK_STATUS, linkStatus, 0);
        if (linkStatus[0] == 0) {
            String log = GLES30.glGetProgramInfoLog(programId);
            Log.e(TAG, "Program link error: " + log);
            GLES30.glDeleteProgram(programId);
            programId = 0;
        }
    }

    protected int loadShader(int type, String shaderCode) {
        int shader = GLES30.glCreateShader(type);
        GLES30.glShaderSource(shader, shaderCode);
        GLES30.glCompileShader(shader);

        int[] compileStatus = new int[1];
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, compileStatus, 0);
        if (compileStatus[0] == 0) {
            String log = GLES30.glGetShaderInfoLog(shader);
            Log.e(TAG, "Shader compilation error: " + log);
            GLES30.glDeleteShader(shader);
            return 0;
        }

        return shader;
    }


    public void activate() {
        GLES30.glUseProgram(programId);
    }

    public void deactivate() {
        GLES30.glUseProgram(0);
    }

    public int getProgramId() {
        return programId;
    }

    // Common getters
    public int getPositionHandle() { return 0; } // layout(location = 0)
    public int getUVHandle() { return 1; } // layout(location = 1)

    public int getProjectionMatrixHandle() { return projectionMatrixHandle; }
    public int getModelMatrixHandle() { return modelMatrixHandle; }

    public void setProjectionMatrix(float[] matrix) {
        if (projectionMatrixHandle >= 0) {
            GLES30.glUniformMatrix4fv(projectionMatrixHandle, 1, false, matrix, 0);
        }
    }

    public void setModelMatrix(float[] matrix) {
        if (modelMatrixHandle >= 0) {
            GLES30.glUniformMatrix4fv(modelMatrixHandle, 1, false, matrix, 0);
        }
    }

    public void cleanup() {
        if (programId != 0) {
            GLES30.glDeleteProgram(programId);
            programId = 0;
        }
    }

    public void getUniformLocations() {
        GLES30.glUseProgram(programId);

        // Common uniforms
        projectionMatrixHandle = GLES30.glGetUniformLocation(programId, "uProjection");
        modelMatrixHandle = GLES30.glGetUniformLocation(programId, "uModel");

        // Letter-specific uniforms
        textureHandle = GLES30.glGetUniformLocation(programId, "uTexture");
        clickPosTimeHandle = GLES30.glGetUniformLocation(programId, "click_pos_time");
        borderThickness = GLES30.glGetUniformLocation(programId, "border_thickness");
        uvSizeOffsetHandle = GLES30.glGetUniformLocation(programId, "uv_size_offset");
        rectSizeHandle = GLES30.glGetUniformLocation(programId, "rect_size");
        radiusHandle = GLES30.glGetUniformLocation(programId, "radius");
        colorHandle = GLES30.glGetUniformLocation(programId, "color");
        borderColorHandle = GLES30.glGetUniformLocation(programId, "border_color");
    }

    public void setBorderThickness(float t) {
        GLES30.glUniform1f(borderThickness, t);
    }
    public void setTextureUnit(int unit) {
        if (textureHandle >= 0) {
            GLES30.glUniform1i(textureHandle, unit);
        }
    }

    public void setClickPosTime(float x, float y, float t, float w) {
        if (clickPosTimeHandle >= 0) {
            GLES30.glUniform4f(clickPosTimeHandle, x, y, t, w);
        }
    }

    public void setUvSizeOffset(float sizeX, float sizeY, float offsetX, float offsetY) {
        if (uvSizeOffsetHandle >= 0) {
            GLES30.glUniform4f(uvSizeOffsetHandle, sizeX, sizeY, offsetX, offsetY);
        }
    }

    public void setRectSize(float width, float height) {
        if (rectSizeHandle >= 0) {
            GLES30.glUniform2f(rectSizeHandle, width, height);
        }
    }

    public void setRadius(float radius) {
        if (radiusHandle >= 0) {
            GLES30.glUniform1f(radiusHandle, radius);
        }
    }

    public void setBorderColor(float r, float g, float b, float a) {
        if (borderColorHandle >= 0) {
            GLES30.glUniform4f(borderColorHandle, r, g, b, a);
        }
    }
    public void setColor(float r, float g, float b, float a) {
        if (colorHandle >= 0) {
            GLES30.glUniform4f(colorHandle, r, g, b, a);
        }
    }
}




class TextureShader extends Shader {

    // Vertex shader code
    private static final String VERTEX_CODE =
            "#version 300 es\n" +
                    "layout(location = 0) in vec3 inPosition;\n" +
                    "layout(location = 1) in vec2 inUV;\n" +
                    "\n" +
                    "out vec2 fragUV;\n" +
                    "\n" +
                    "uniform mat4 uProjection;\n" +
                    "uniform mat4 uModel;\n" +
                    "\n" +
                    "void main() {\n" +
                    "    fragUV = inUV;\n" +
                    //"    fragUV.x = 1.0 - fragUV.x;\n" +
                    "    gl_Position = uModel * vec4(inPosition, 1.0);\n" +
                    "}\n";

    // Fragment shader code for letters
    private static final String FRAGMENT_CODE =
            "#version 300 es\n" +
                    "precision mediump float;\n" +
                    "\n" +
                    "in vec2 fragUV;\n" +
                    "\n" +
                    "uniform sampler2D uTexture;\n" +
                    "uniform vec4 click_pos_time;\n" +
                    "uniform vec4 uv_size_offset;\n" +
                    "uniform vec2 rect_size;      // rectangle size in pixels\n" +
                    "uniform float radius;   // corner radius\n" +
                    "uniform float border_thickness;   // corner radius\n" +
                    "uniform vec4 color;\n" +
                    "uniform vec4 border_color;\n" +
                    "\n" +
                    "out vec4 outColor;\n" +
                    "\n" +
                    "float median(float a, float b, float c)\n" +
                    "{\n" +
                    "    return max(min(a, b), min(max(a, b), c));\n" +
                    "}\n" +
                    "\n" +
                    "float roundedBoxSDF(vec2 p, vec2 halfSize, float radius)\n" +
                    "{\n" +
                    "    vec2 q = abs(p) - halfSize + radius;\n" +
                    "    return length(max(q, 0.0)) - radius;\n" +
                    "}\n" +
                    "\n" +
                    "void main() {\n" +
                    "    vec2 size  = uv_size_offset.xy;\n" +
                    "    vec2 offset = uv_size_offset.zw;\n" +
                    "\n" +
                    "    vec4 tex_col = texture(uTexture, offset + (size * fragUV));\n" +
                    "    float val = median(outColor.x, outColor.y, outColor.z);\n" +
                    "\n" +
                    "    vec2 pos = fragUV * rect_size - rect_size * 0.5;\n" +
                    "\n" +
                    "    float dist = roundedBoxSDF(pos, rect_size * 0.5, radius);\n" +
                    "    float og_dist = roundedBoxSDF(pos, rect_size * 0.5, radius + border_thickness);\n" +
                    "\n" +
                    "    if(dist > 0.0)\n" +
                    "        discard;\n" +
                    "\n" +
                    "    vec2 click = click_pos_time.xy;\n" +
                    "    float t = click_pos_time.z;   // 0 → 1\n" +
                    "\n" +
                    "    float maxRadius = 1000.0;      // how big it grows\n" +
                    "    float rippleRadius = t * maxRadius;\n" +
                    "\n" +
                    "    dist = length(click - gl_FragCoord.xy);\n" +
                    "\n" +
                    "    // thickness of the ring\n" +
                    "    float thickness = 20.0;\n" +
                    "\n" +
                    "    // create a smooth ring instead of filled disk\n" +
                    "    float ring = smoothstep(rippleRadius + thickness, rippleRadius, dist);\n" +
                    "\n" +
                    "    // fade whole effect over time\n" +
                    "    float fade = 1.0 - t;\n" +
                    "\n" +
                    "    vec4 rippleColor = vec4(0.8, 0.8, 0.8, 1.0);\n" +
                    "\n" +
                    "    // final blend\n" +
                    "    vec4 final_col = mix(color * tex_col, rippleColor, ring * fade);\n" +
                    "    float thickness_val = 1.0;\n" +
                    "    float safe_bt = max(abs(border_thickness), 1e-2);\n" +
                    "    float s = step(1e-2, border_thickness);\n" +
                    "    float border_val = smoothstep(0.0, -safe_bt, float(int(og_dist / safe_bt))*safe_bt);\n" +
                    "    thickness_val = mix(1.0, border_val, s);\n" +
                    "\n" +
                    "    outColor = mix(border_color, final_col, thickness_val);\n" +
                    //"    outColor = vec4(s);\n" +
                    "}\n";

    // Uniform handles
    public TextureShader() {
        super(VERTEX_CODE, FRAGMENT_CODE);
    }

    public void setTextureUnit(int unit) {
        if (textureHandle >= 0) {
            GLES30.glUniform1i(textureHandle, unit);
        }
    }

    public void setClickPosTime(float x, float y, float t, float w) {
        if (clickPosTimeHandle >= 0) {
            GLES30.glUniform4f(clickPosTimeHandle, x, y, t, w);
        }
    }

    public void setUvSizeOffset(float sizeX, float sizeY, float offsetX, float offsetY) {
        if (uvSizeOffsetHandle >= 0) {
            GLES30.glUniform4f(uvSizeOffsetHandle, sizeX, sizeY, offsetX, offsetY);
        }
    }

    public void setRectSize(float width, float height) {
        if (rectSizeHandle >= 0) {
            GLES30.glUniform2f(rectSizeHandle, width, height);
        }
    }

    public void setRadius(float radius) {
        if (radiusHandle >= 0) {
            GLES30.glUniform1f(radiusHandle, radius);
        }
    }

    public void setColor(float r, float g, float b, float a) {
        if (colorHandle >= 0) {
            GLES30.glUniform4f(colorHandle, r, g, b, a);
        }
    }

    // Getters matching your requested variable names
    public int getProgram() { return programId; }
    public int getPosition() { return 0; }
    public int getUv() { return 1; }
    public int getProjectionMatrix() { return projectionMatrixHandle; }
    public int getModelMatrix() { return modelMatrixHandle; }
    public int getSizeOffset() { return uvSizeOffsetHandle; }
    public int getColorU() { return colorHandle; }
    public int getRadiusU() { return radiusHandle; }
    public int getRectSizeU() { return rectSizeHandle; }
    public int getClickPosTime() { return clickPosTimeHandle; }
}
class ImageShader{
}
class LetterShader extends Shader {

    // Vertex shader code
    private static final String VERTEX_CODE =
            "#version 300 es\n" +
                    "layout(location = 0) in vec3 inPosition;\n" +
                    "layout(location = 1) in vec2 inUV;\n" +
                    "\n" +
                    "out vec2 fragUV;\n" +
                    "\n" +
                    "uniform mat4 uProjection;\n" +
                    "uniform mat4 uModel;\n" +
                    "\n" +
                    "void main() {\n" +
                    "    fragUV = inUV;\n" +
                    //"    fragUV.x = 1.0 - fragUV.x;\n" +
                    "    gl_Position = uModel * vec4(inPosition, 1.0);\n" +
                    "}\n";

    // Fragment shader code for letters
    private static final String FRAGMENT_CODE =
            "#version 300 es\n" +
                    "precision mediump float;\n" +
                    "\n" +
                    "in vec2 fragUV;\n" +
                    "\n" +
                    "uniform sampler2D uTexture;\n" +
                    "uniform vec4 click_pos_time;\n" +
                    "uniform vec4 uv_size_offset;\n" +
                    "uniform vec2 rect_size;      // rectangle size in pixels\n" +
                    "uniform float radius;   // corner radius\n" +
                    "uniform float border_thickness;   // corner radius\n" +
                    "uniform vec4 color;\n" +
                    "\n" +
                    "out vec4 outColor;\n" +
                    "\n" +
                    "float median(float a, float b, float c)\n" +
                    "{\n" +
                    "    return max(min(a, b), min(max(a, b), c));\n" +
                    "}\n" +
                    "\n" +
                    "float roundedBoxSDF(vec2 p, vec2 halfSize, float radius)\n" +
                    "{\n" +
                    "    vec2 q = abs(p) - halfSize + radius;\n" +
                    "    return length(max(q, 0.0)) - radius;\n" +
                    "}\n" +
                    "\n" +
                    "void main() {\n" +
                    "    vec2 size  = uv_size_offset.xy;\n" +
                    "    vec2 offset = uv_size_offset.zw;\n" +
                    "\n" +
                    "    vec4 tex_col = texture(uTexture, offset + (size * fragUV));\n" +
                    "    outColor = tex_col;\n" +
                    "    float val = median(outColor.x, outColor.y, outColor.z);\n" +
                    "\n" +
                    "    vec2 pos = fragUV * rect_size - rect_size * 0.5;\n" +
                    "\n" +
                    "    float dist = roundedBoxSDF(pos, rect_size * 0.5, radius);\n" +
                    "    float og_dist = roundedBoxSDF(pos, rect_size * 0.5, radius + border_thickness);\n" +
                    "\n" +
                    "    if(dist > 0.0)\n" +
                    "        discard;\n" +
                    "    if (val < 0.4) discard;\n" +
                    "\n" +
                    "    vec2 click = click_pos_time.xy;\n" +
                    "    float t = click_pos_time.z;   // 0 → 1\n" +
                    "\n" +
                    "    float maxRadius = 1000.0;      // how big it grows\n" +
                    "    float rippleRadius = t * maxRadius;\n" +
                    "\n" +
                    "    dist = length(click - gl_FragCoord.xy);\n" +
                    "\n" +
                    "    // thickness of the ring\n" +
                    "    float thickness = 20.0;\n" +
                    "\n" +
                    "    // create a smooth ring instead of filled disk\n" +
                    "    float ring = smoothstep(rippleRadius + thickness, rippleRadius, dist);\n" +
                    "\n" +
                    "    // fade whole effect over time\n" +
                    "    float fade = 1.0 - t;\n" +
                    "\n" +
                    "    vec4 rippleColor = vec4(0.8, 0.8, 0.8, 1.0);\n" +
                    "\n" +
                    "    // final blend\n" +
                    "    vec4 final_col = mix(color, rippleColor, ring * fade);\n" +
                    "    float thickness_val = 1.0;\n" +
                    "    float safe_bt = max(abs(border_thickness), 1e-2);\n" +
                    "    float s = step(1e-2, border_thickness);\n" +
                    "    float border_val = smoothstep(0.0, -safe_bt, float(int(og_dist / safe_bt))*safe_bt);\n" +
                    "    thickness_val = mix(1.0, border_val, s);\n" +
                    "\n" +
                    "    outColor = mix(vec4(0.5), final_col, thickness_val);\n" +
                    //"    outColor = vec4(s);\n" +
                    "}\n";

    // Uniform handles
    public LetterShader() {
        super(VERTEX_CODE, FRAGMENT_CODE);
    }


    // Getters matching your requested variable names
    public int getProgram() { return programId; }
    public int getPosition() { return 0; }
    public int getUv() { return 1; }
    public int getProjectionMatrix() { return projectionMatrixHandle; }
    public int getModelMatrix() { return modelMatrixHandle; }
    public int getSizeOffset() { return uvSizeOffsetHandle; }
    public int getColorU() { return colorHandle; }
    public int getRadiusU() { return radiusHandle; }
    public int getRectSizeU() { return rectSizeHandle; }
    public int getClickPosTime() { return clickPosTimeHandle; }
}
class VideoShader extends Shader {

    // Vertex shader code (same as base)
    private static final String VERTEX_CODE =
            "#version 300 es\n" +
                    "layout(location = 0) in vec3 inPosition;\n" +
                    "layout(location = 1) in vec2 inUV;\n" +
                    "\n" +
                    "out vec2 fragUV;\n" +
                    "\n" +
                    "uniform mat4 uProjection;\n" +
                    "uniform mat4 uModel;\n" +
                    "\n" +
                    "void main() {\n" +
                    "    fragUV = inUV;\n" +
                    //"    fragUV.x = 1.0 - fragUV.x;\n" +
                    "    gl_Position = uModel * vec4(inPosition, 1.0);\n" +
                    "}\n";

    // Fragment shader code for video (external texture)
    private static final String FRAGMENT_CODE =
            "#version 300 es\n" +
                    "#extension GL_OES_EGL_image_external_essl3 : require\n" +
                    "precision mediump float;\n" +
                    "uniform samplerExternalOES yuvTex;\n" +
                    "in vec2 fragUV;\n" +
                    "out vec4 fragColor;\n" +
                    "void main() {\n" +
                    "    fragColor = texture(yuvTex, fragUV);\n" +
                    "}\n";

    // Uniform handle for yuv texture
    private int yuvTexHandle;

    public VideoShader() {
        super(VERTEX_CODE, FRAGMENT_CODE);
    }

    @Override
    public void getUniformLocations() {
        GLES30.glUseProgram(programId);

        // Common uniforms
        projectionMatrixHandle = GLES30.glGetUniformLocation(programId, "uProjection");
        modelMatrixHandle = GLES30.glGetUniformLocation(programId, "uModel");

        // Video-specific uniform
        yuvTexHandle = GLES30.glGetUniformLocation(programId, "yuvTex");
    }

    public void setTextureUnit(int unit) {
        if (yuvTexHandle >= 0) {
            GLES30.glUniform1i(yuvTexHandle, unit);
        }
    }

    // Getters matching your requested variable names
    public int getProgram() { return programId; }
    public int getPosition() { return 0; }
    public int getUv() { return 1; }
    public int getProjectionMatrix() { return projectionMatrixHandle; }
    public int getModelMatrix() { return modelMatrixHandle; }
    public int getYuvTex() { return yuvTexHandle; }
}