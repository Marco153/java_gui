package com.example.java_gui;

import android.opengl.GLES20;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

import android.opengl.GLES20;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;

import android.opengl.GLES20;
import android.opengl.GLES30;
import android.opengl.Matrix;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

import android.opengl.GLES30;
import android.opengl.GLES11Ext;
import android.util.Log;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;

class VertexArrayBuffer {
    private int vaoId;
    private int vboId;      // Vertex Buffer Object for positions
    private int uvboId;     // UV Buffer Object for texture coordinates
    private int iboId;      // Index Buffer Object

    private int vertexCount;
    private int indexCount;

    // Quad vertices (4 corners)
    private static final int COORDS_PER_VERTEX = 3;
    private static final float[] QUAD_VERTICES = {
            -0.5f, -0.5f, 0.0f,  // bottom left (index 0)
            0.5f, -0.5f, 0.0f,  // bottom right (index 1)
            -0.5f,  0.5f, 0.0f,  // top left (index 2)
            0.5f,  0.5f, 0.0f   // top right (index 3)
    };

    // UV coordinates (for texture mapping)
    private static final float[] UV_COORDS = {
            0.0f, 1.0f,  // bottom left
            1.0f, 1.0f,  // bottom right
            0.0f, 0.0f,  // top left
            1.0f, 0.0f   // top right
    };

    // Draw order (indices for two triangles)
    private static final short[] DRAW_ORDER = {
            0, 1, 2,  // first triangle (bottom-left, bottom-right, top-left)
            1, 3, 2   // second triangle (bottom-right, top-right, top-left)
    };

    public VertexArrayBuffer() {
        generateVAO();
    }

    private void generateVAO() {
        // Generate VAO
        int[] vaos = new int[1];
        GLES30.glGenVertexArrays(1, vaos, 0);
        vaoId = vaos[0];

        // Bind VAO
        GLES30.glBindVertexArray(vaoId);

        // Setup vertex buffer (positions)
        setupVertexBuffer();

        // Setup UV buffer
        setupUVBuffer();

        // Setup index buffer
        setupIndexBuffer();

        // Unbind VAO
        GLES30.glBindVertexArray(0);

        vertexCount = QUAD_VERTICES.length / COORDS_PER_VERTEX;
        indexCount = DRAW_ORDER.length;
    }

    private void setupVertexBuffer() {
        // Create VBO for vertices
        int[] vbos = new int[1];
        GLES30.glGenBuffers(1, vbos, 0);
        vboId = vbos[0];

        // Bind VBO
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId);

        // Create vertex buffer data
        ByteBuffer vbb = ByteBuffer.allocateDirect(QUAD_VERTICES.length * 4);
        vbb.order(ByteOrder.nativeOrder());
        FloatBuffer vertexBuffer = vbb.asFloatBuffer();
        vertexBuffer.put(QUAD_VERTICES);
        vertexBuffer.position(0);

        // Upload data to GPU
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER,
                QUAD_VERTICES.length * 4,
                vertexBuffer,
                GLES30.GL_STATIC_DRAW);

        // Set vertex attribute (location = 0)
        GLES30.glVertexAttribPointer(0, COORDS_PER_VERTEX,
                GLES30.GL_FLOAT, false, 0, 0);
        GLES30.glEnableVertexAttribArray(0);

        // Unbind VBO (but keep attribute enabled)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0);
    }

    private void setupUVBuffer() {
        // Create UVBO for texture coordinates
        int[] uvbos = new int[1];
        GLES30.glGenBuffers(1, uvbos, 0);
        uvboId = uvbos[0];

        // Bind UVBO
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, uvboId);

        // Create UV buffer data
        ByteBuffer ubb = ByteBuffer.allocateDirect(UV_COORDS.length * 4);
        ubb.order(ByteOrder.nativeOrder());
        FloatBuffer uvBuffer = ubb.asFloatBuffer();
        uvBuffer.put(UV_COORDS);
        uvBuffer.position(0);

        // Upload data to GPU
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER,
                UV_COORDS.length * 4,
                uvBuffer,
                GLES30.GL_STATIC_DRAW);

        // Set vertex attribute (location = 1)
        GLES30.glVertexAttribPointer(1, 2,
                GLES30.GL_FLOAT, false, 0, 0);
        GLES30.glEnableVertexAttribArray(1);

        // Unbind UVBO
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0);
    }

    private void setupIndexBuffer() {
        // Create IBO for indices
        int[] ibos = new int[1];
        GLES30.glGenBuffers(1, ibos, 0);
        iboId = ibos[0];

        // Bind IBO
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, iboId);

        // Create index buffer data
        ByteBuffer ibb = ByteBuffer.allocateDirect(DRAW_ORDER.length * 2);
        ibb.order(ByteOrder.nativeOrder());
        ShortBuffer indexBuffer = ibb.asShortBuffer();
        indexBuffer.put(DRAW_ORDER);
        indexBuffer.position(0);

        // Upload data to GPU
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER,
                DRAW_ORDER.length * 2,
                indexBuffer,
                GLES30.GL_STATIC_DRAW);

        // Note: IBO remains bound to VAO
        // No need to unbind as it's part of VAO state
    }

    public void bind() {
        GLES30.glBindVertexArray(vaoId);
    }

    public void unbind() {
        GLES30.glBindVertexArray(0);
    }

    public void draw() {
        bind();
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, indexCount,
                GLES30.GL_UNSIGNED_SHORT, 0);
    }

    public void cleanup() {
        int[] buffers = {vboId, uvboId, iboId};
        GLES30.glDeleteBuffers(3, buffers, 0);

        int[] vaos = {vaoId};
        GLES30.glDeleteVertexArrays(1, vaos, 0);

        vaoId = 0;
        vboId = 0;
        uvboId = 0;
        iboId = 0;
    }

    public int getVaoId() { return vaoId; }
    public int getVertexCount() { return vertexCount; }
    public int getIndexCount() { return indexCount; }
}
public class Quad {
    // Shader
    private Shader shader;

    // VAO for geometry
    private VertexArrayBuffer vao;

    // Matrices
    private float[] projectionMatrix = new float[16];
    private float[] modelMatrix = new float[16];
    private int texture_id;

    // Shader type enum
    public enum ShaderType {
        LETTER,
        VIDEO
    }

    public Quad(ShaderType shaderType) {
        // Create VAO with vertex data
        vao = new VertexArrayBuffer();

        // Create appropriate shader
        if (shaderType == ShaderType.VIDEO) {
            shader = new VideoShader();
        } else {
            shader = new LetterShader();
        }

        // Initialize matrices
        Matrix.setIdentityM(modelMatrix, 0);
        Matrix.setIdentityM(projectionMatrix, 0);
    }

    public void draw() {
        // Activate shader
        shader.activate();

        // Set matrix uniforms
        shader.setProjectionMatrix(projectionMatrix);
        shader.setModelMatrix(modelMatrix);

        // Set default texture unit
        if (shader instanceof LetterShader) {
            ((LetterShader) shader).setTextureUnit(0);
        } else if (shader instanceof VideoShader) {
            ((VideoShader) shader).setTextureUnit(0);
        }

        // Draw using VAO
        vao.draw();
    }

    public void setTexture(int textureId) {
        if (textureId <= 0) {
            Log.e("Quad", "Invalid texture ID: " + textureId);
            return;
        }

        this.texture_id = textureId;

        // Bind the texture
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0);
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId);
    }
    // Letter shader specific methods
    public void setClickPosTime(float x, float y, float t, float w) {
        if (shader instanceof LetterShader) {
            ((LetterShader) shader).setClickPosTime(x, y, t, w);
        }
    }

    public void setUvSizeOffset(float sizeX, float sizeY, float offsetX, float offsetY) {
        if (shader instanceof LetterShader) {
            ((LetterShader) shader).setUvSizeOffset(sizeX, sizeY, offsetX, offsetY);
        }
    }

    public void setRectSize(float width, float height) {
        if (shader instanceof LetterShader) {
            ((LetterShader) shader).setRectSize(width, height);
        }
    }

    public void setBorderThickness(float t) {
        if (shader instanceof LetterShader) {
            ((LetterShader) shader).setBorderThickness(t);
        }
    }
    public void setRadius(float radius) {
        if (shader instanceof LetterShader) {
            ((LetterShader) shader).setRadius(radius);
        }
    }

    public void setColor(float r, float g, float b, float a) {
        if (shader instanceof LetterShader) {
            ((LetterShader) shader).setColor(r, g, b, a);
        }
    }

    // Matrix setters
    public void setProjectionMatrix(float[] matrix) {
        System.arraycopy(matrix, 0, projectionMatrix, 0, 16);
    }

    public void setModelMatrix(float[] matrix) {
        System.arraycopy(matrix, 0, modelMatrix, 0, 16);
    }

    public void translate(float x, float y, float z) {
        Matrix.translateM(modelMatrix, 0, x, y, z);
    }

    public void scale(float x, float y, float z) {
        Matrix.scaleM(modelMatrix, 0, x, y, z);
    }

    public void rotate(float angle, float x, float y, float z) {
        Matrix.rotateM(modelMatrix, 0, angle, x, y, z);
    }

    public void setPosition(Vector4 pos) {
        Matrix.setIdentityM(modelMatrix, 0);
        Matrix.translateM(modelMatrix, 0, pos.x, pos.y, pos.z);
    }
    public void setPosition(float x, float y, float z) {
        Matrix.setIdentityM(modelMatrix, 0);
        Matrix.translateM(modelMatrix, 0, x, y, z);
    }

    public void setOrthoProjection(float left, float right, float bottom, float top, float near, float far) {
        Matrix.orthoM(projectionMatrix, 0, left, right, bottom, top, near, far);
    }

    public void cleanup() {
        if (shader != null) {
            shader.cleanup();
            shader = null;
        }
        if (vao != null) {
            vao.cleanup();
            vao = null;
        }
    }

    // Direct access to shader
    public Shader getShader() {
        return shader;
    }

    public boolean isLetterShader() {
        return shader instanceof LetterShader;
    }

    public boolean isVideoShader() {
        return shader instanceof VideoShader;
    }
}

