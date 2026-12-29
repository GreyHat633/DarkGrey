package com.greyhat.dark_grey.client.render;

import java.nio.IntBuffer;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GLContext;

/** 透明的弧形气浪。只折射波前覆盖的场景像素，保留场景深度和视角。 */
final class MartyrShockwave {
    static final int LIFE = 35;
    private static final int SEGMENTS = 112, BANDS = 14;
    private static final String VERTEX = "#version 120\n"
        + "varying vec2 offset;\n"
        + "void main(){\n"
        + " gl_Position = ftransform();\n"
        + " vec3 normal = mat3(gl_ModelViewMatrix) * gl_MultiTexCoord0.xyz;\n"
        + " offset = normal.xy * gl_MultiTexCoord0.w;\n"
        + "}";
    private static final String FRAGMENT = "#version 120\n"
        + "uniform sampler2D scene; uniform vec4 viewport; varying vec2 offset;\n"
        + "void main(){\n"
        + " vec2 uv = (gl_FragCoord.xy - viewport.xy) / viewport.zw;\n"
        + " vec2 shift = offset * (0.004 * viewport.w) / viewport.zw;\n"
        + " gl_FragColor = texture2D(scene, uv + shift);\n"
        + "}";

    private final IntBuffer viewport = BufferUtils.createIntBuffer(16);
    private int program, texture, width, height, oldProgram, oldUnit, oldTexture;
    private boolean disabled;

    private static int compile(int type, String text) {
        int id = GL20.glCreateShader(type);
        GL20.glShaderSource(id, text);
        GL20.glCompileShader(id);
        if (GL20.glGetShaderi(id, GL20.GL_COMPILE_STATUS) == 0) {
            String error = GL20.glGetShaderInfoLog(id, 2048);
            GL20.glDeleteShader(id);
            throw new IllegalStateException(error);
        }
        return id;
    }

    private static int link() {
        int v = 0, f = 0, id = 0;
        try {
            v = compile(GL20.GL_VERTEX_SHADER, VERTEX);
            f = compile(GL20.GL_FRAGMENT_SHADER, FRAGMENT);
            id = GL20.glCreateProgram();
            GL20.glAttachShader(id, v);
            GL20.glAttachShader(id, f);
            GL20.glLinkProgram(id);
            if (GL20.glGetProgrami(id, GL20.GL_LINK_STATUS) == 0)
                throw new IllegalStateException(GL20.glGetProgramInfoLog(id, 2048));
            return id;
        } catch (RuntimeException e) {
            if (id != 0) GL20.glDeleteProgram(id);
            throw e;
        } finally {
            if (v != 0) GL20.glDeleteShader(v);
            if (f != 0) GL20.glDeleteShader(f);
        }
    }

    // 同一帧的多道波共用一张场景快照。没有气浪时不拷贝帧缓冲。
    boolean begin() {
        if (disabled || !GLContext.getCapabilities().OpenGL21) return false;
        viewport.clear();
        GL11.glGetInteger(GL11.GL_VIEWPORT, viewport);
        int x = viewport.get(0), y = viewport.get(1), w = viewport.get(2), h = viewport.get(3);
        if (w <= 0 || h <= 0 || GL11.glGetInteger(GL13.GL_SAMPLES) > 1) return false;
        if (program == 0) program = link();
        oldProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        oldUnit = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        oldTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        GL11.glPushAttrib(GL11.GL_CURRENT_BIT | GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        try {
            if (texture == 0) texture = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
            if (w != width || h != height) {
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
                GL11.glCopyTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, x, y, w, h, 0);
                width = w;
                height = h;
            } else GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, x, y, w, h);
            GL20.glUseProgram(program);
            GL20.glUniform1i(GL20.glGetUniformLocation(program, "scene"), 0);
            GL20.glUniform4f(GL20.glGetUniformLocation(program, "viewport"), x, y, w, h);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);
            GL11.glColorMask(true, true, true, false);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_BLEND);
            return true;
        } catch (RuntimeException e) {
            end();
            throw e;
        }
    }

    static double radius(double age, double power) {
        return MartyrCloudMesh.RADIUS * power * (1 - Math.pow(1 - MartyrCloudMesh.clamp(age / 31), 1.55));
    }

    void draw(double x, double y, double z, double age, double power) {
        if (age <= 0 || age >= LIFE || power <= 0) return;
        double front = radius(age, power);
        double strength = Math.sqrt(power) * MartyrCloudMesh.ease(age / 3)
            * (1 - MartyrCloudMesh.ease((age - 26) / 9));
        double depth = Math.min(3.8 * power, front * 0.33);
        double rise = Math.min(4.5 * power, front * 0.35);
        for (int b = 0; b < BANDS; b++) {
            GL11.glBegin(GL11.GL_TRIANGLE_STRIP);
            for (int i = 0; i <= SEGMENTS; i++) {
                double a = 2 * Math.PI * i / SEGMENTS;
                double dx = Math.cos(a), dz = Math.sin(a);
                for (int k = b; k <= b + 1; k++) {
                    double f = k / (double) BANDS;
                    double r = front - depth * f * f;
                    double h = 0.06 * power + rise * f;
                    // 相邻的压缩、舒张区反向偏折。两边的偏移都自然归零。
                    double shift = strength * Math.sin(Math.PI * f) * Math.sin(2 * Math.PI * f);
                    GL11.glTexCoord4d(dx, 0.28 + 0.67 * f, dz, shift);
                    GL11.glVertex3d(x + r * dx, y + h, z + r * dz);
                }
            }
            GL11.glEnd();
        }
    }

    void end() {
        GL20.glUseProgram(oldProgram);
        GL11.glPopAttrib();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, oldTexture);
        GL13.glActiveTexture(oldUnit);
    }

    void release() {
        if (texture != 0) GL11.glDeleteTextures(texture);
        if (program != 0) GL20.glDeleteProgram(program);
        texture = program = width = height = 0;
    }

    void disable() {
        disabled = true;
        release();
    }
}
