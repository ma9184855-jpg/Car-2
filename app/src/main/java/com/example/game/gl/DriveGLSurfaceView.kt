package com.example.game.gl

import android.content.Context
import android.graphics.PixelFormat
import android.opengl.GLSurfaceView
import com.example.game.sim.GameEngine
import com.example.game.sim.GameHudState

class DriveGLSurfaceView(
    context: Context,
    engine: GameEngine,
    onHudUpdate: (GameHudState) -> Unit
) : GLSurfaceView(context) {

    val renderer: DriveRenderer

    init {
        setEGLContextClientVersion(3)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        // Opaque SurfaceView avoids compositor alpha sync overhead during cold start
        holder.setFormat(PixelFormat.OPAQUE)
        setZOrderOnTop(false)
        preserveEGLContextOnPause = true
        renderer = DriveRenderer(engine, onHudUpdate)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }
}
