package com.example.wallpaper

import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder

/**
 * AiForge Android Live Wallpaper Service backed by the exact same 3-layer [MatrixRainEngine]
 * powering the in-app animated background.
 */
class AiForgeWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = MatrixWallpaperEngine()

    inner class MatrixWallpaperEngine : Engine() {
        private val rain = MatrixRainEngine()
        private val handler = Handler(Looper.getMainLooper())
        private var lastNanos = 0L
        private var visible = false

        private val tick = object : Runnable {
            override fun run() {
                drawFrame()
                if (visible) {
                    handler.postDelayed(this, 16L)
                }
            }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            rain.resize(width, height)
            super.onSurfaceChanged(holder, format, width, height)
        }

        override fun onVisibilityChanged(isVisible: Boolean) {
            visible = isVisible
            handler.removeCallbacks(tick)
            if (isVisible) {
                lastNanos = 0L
                handler.post(tick)
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            visible = false
            handler.removeCallbacks(tick)
            super.onSurfaceDestroyed(holder)
        }

        override fun onDestroy() {
            visible = false
            handler.removeCallbacks(tick)
            super.onDestroy()
        }

        private fun drawFrame() {
            val now = SystemClock.elapsedRealtimeNanos()
            val dt = if (lastNanos == 0L) 0f else (now - lastNanos) / 1e9f
            lastNanos = now
            rain.update(dt)

            val holder = surfaceHolder
            val canvas = holder.lockCanvas() ?: return
            try {
                canvas.drawColor(Color.BLACK)
                rain.draw(canvas)
            } finally {
                runCatching { holder.unlockCanvasAndPost(canvas) }
            }
        }
    }
}
