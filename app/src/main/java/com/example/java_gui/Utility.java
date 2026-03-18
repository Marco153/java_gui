package com.example.java_gui;

import android.opengl.Matrix;

class MatrixHelper {
    public static void buildModelMatrix(float[] matrix, Vector4 pos, Vector4 rot, Vector4 scale) {
        Matrix.setIdentityM(matrix, 0);
        Matrix.translateM(matrix, 0, pos.x, pos.y, pos.z);
        Matrix.rotateM(matrix, 0, rot.w, rot.x, rot.y, rot.z); // Assuming rot.w is angle
        Matrix.scaleM(matrix, 0, scale.x, scale.y, scale.z);
    }

    public static void buildOrthographicMatrix(float[] matrix, float halfHeight, float aspect, float near, float far) {
        float halfWidth = halfHeight * aspect;
        Matrix.orthoM(matrix, 0, -halfWidth, halfWidth, -halfHeight, halfHeight, near, far);
    }
}
