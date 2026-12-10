package com.lantechbd.onemate.ui

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.input.pointer.pointerInput
import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.Build
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.ar.core.ArCoreApk
import com.google.ar.core.Anchor
import com.google.ar.core.Config
import com.google.ar.core.Coordinates2d
import com.google.ar.core.DepthPoint
import com.google.ar.core.HitResult
import com.google.ar.core.Plane
import com.google.ar.core.Point
import com.google.ar.core.Pose
import com.google.ar.core.Session
import com.google.ar.core.TrackingState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import com.lantechbd.onemate.engine.MoreScenes
import com.lantechbd.onemate.engine.Scene
import com.lantechbd.onemate.engine.CalibMath
import com.lantechbd.onemate.engine.MeasureMath
import com.lantechbd.onemate.engine.ArExport
import com.lantechbd.onemate.engine.ArMath
import com.lantechbd.onemate.engine.HitSmoother
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.ConcurrentLinkedQueue
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/** What the camera session saw in one frame: the pinned points (world and screen) and what the centre of the screen points at. */
internal class ArFrameInfo(
    val tracking: Boolean,
    val pinsWorld: List<DoubleArray>,
    val pinsScreen: List<Offset?>,
    val hitWorld: DoubleArray?,
    val hitOnPlane: Boolean,
    val center: Offset,
    /** True when several recent readings under the ring agree, so a pin will be reliable. */
    val steady: Boolean = false,
    /** Distance in metres from the phone to the point under the ring (null when there is none). */
    val distance: Double? = null,
    /** For each pin: true when its anchor lost tracking (the number is kept, the dot is shown yellow). */
    val pinsLost: List<Boolean> = emptyList(),
    /** How the phone is held now: pitch and roll in degrees (null when not tracking). */
    val tilt: DoubleArray? = null,
    /** For each pin: pitch and roll of the phone when it was pinned. */
    val pinAngles: List<DoubleArray> = emptyList(),
    /** For each pin: metres per view pixel at its depth (before the digital zoom); used for the live move readout. */
    val pinsMpp: List<Double> = emptyList(),
    /** The camera's right and up directions in the world (unit vectors), to turn a finger move into a world move. */
    val camRight: DoubleArray? = null,
    val camUp: DoubleArray? = null,
)

/** Shared between the camera thread and the screen: the last frame, and the commands from the buttons. */
internal class ArModel {
    var info by mutableStateOf<ArFrameInfo?>(null)
    var problem by mutableStateOf<String?>(null)
    /** The answer to the last press of the round button: how it went, and when (millis). */
    var note by mutableStateOf<String?>(null)
    var noteAt by mutableStateOf(0L)
    /** For the small debug line: found planes, kind of surface under the centre, and whether depth is on. */
    var planes by mutableStateOf(0)
    var hitKind by mutableStateOf("-")
    var depthOn by mutableStateOf(false)
    /** Where the ring is on the screen, as a fraction of its width and height; the finger can move it. */
    /** One picture per pin (taken at the moment of the pin), newest last. */
    var photos by mutableStateOf<List<ArPhoto>>(emptyList())
    /** The one picture taken after Done, with the whole line in view (null until taken). */
    var overview by mutableStateOf<ArPhoto?>(null)
    /** Goes up every time the overview picture was tried, so the screen knows to move on. */
    var shotTick by mutableStateOf(0)
    /** Digital zoom of the camera view, 1..8, around the ring. */
    var zoom by mutableStateOf(1f)
    /** After Done: no measuring, only pins on the picture and the shutter. */
    @Volatile var review = false
    /** In the review: the ring is shown again, to see how far along the line the phone points. */
    @Volatile var walk = false
    /** A pin dragged to a new spot in the review: which pin, and the spot in view pixels. */
    @Volatile var moveIndex = -1
    @Volatile var moveX = 0f
    @Volatile var moveY = 0f
    @Volatile var aimX = 0.5f
    @Volatile var aimY = 0.5f
    /** The magnifier: on or off, the spot it looks at and its bubble (top-left and side), all in view pixels, and its strength. */
    @Volatile var loupeOn = false
    @Volatile var loupeSX = 0f
    @Volatile var loupeSY = 0f
    @Volatile var loupeBX = 0f
    @Volatile var loupeBY = 0f
    @Volatile var loupeSize = 0f
    @Volatile var loupeMag = 3f
    val commands = ConcurrentLinkedQueue<Int>()

    companion object {
        const val PIN = 1
        const val UNDO = 2
        const val CLEAR = 3
        const val SHOT = 4
        const val MOVE = 5
    }
}

private fun findActivity(context: Context): Activity? {
    var c: Context? = context
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

private fun displayRotation(context: Context): Int = try {
    if (Build.VERSION.SDK_INT >= 30) {
        context.display?.rotation ?: 0
    } else {
        @Suppress("DEPRECATION")
        (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.rotation
    }
} catch (ex: Exception) {
    0
}

/** Draws the camera picture behind everything and reads the pinned points; runs on the GL thread. */
private class ArRenderer(private val context: Context, private val model: ArModel) : GLSurfaceView.Renderer {
    @Volatile var session: Session? = null
    @Volatile private var width = 0
    @Volatile private var height = 0
    @Volatile private var geometryDirty = true

    private var textureId = 0
    private var program = 0
    private var posLoc = 0
    private var texLoc = 0
    private val quad: FloatBuffer = floatBuffer(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f))
    private val quadTex: FloatBuffer = floatBuffer(FloatArray(8))
    private val anchors = ArrayList<Anchor>()
    private val shots = ArrayList<ArPhoto?>()
    /** The pinned points as they were taken: the numbers use these, so they never change after the pin. */
    private val frozen = ArrayList<DoubleArray>()
    private val angles = ArrayList<DoubleArray>()
    private val zoomTex: FloatBuffer = floatBuffer(FloatArray(8))
    private val loupeTex: FloatBuffer = floatBuffer(FloatArray(8))
    private var roundLoc = -1
    private val baseTex = FloatArray(8)
    private var baseReady = false
    /** The overview picture was asked for: the next frame is drawn without zoom and kept. */
    @Volatile private var shotPending = false
    @Volatile private var movePending = false
    private val smoother = HitSmoother()
    private val view = FloatArray(16)
    private val proj = FloatArray(16)
    private val viewProj = FloatArray(16)

    private fun floatBuffer(data: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(data); position(0) }

    private fun shader(type: Int, source: String): Int {
        val id = GLES20.glCreateShader(type)
        GLES20.glShaderSource(id, source)
        GLES20.glCompileShader(id)
        return id
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0f, 0f, 0f, 1f)
        val tex = IntArray(1)
        GLES20.glGenTextures(1, tex, 0)
        textureId = tex[0]
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureId)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        val vs = shader(
            GLES20.GL_VERTEX_SHADER,
            "attribute vec4 a_Position; attribute vec2 a_TexCoord; varying vec2 v_TexCoord; varying vec2 v_Pos; void main() { gl_Position = a_Position; v_TexCoord = a_TexCoord; v_Pos = a_Position.xy; }",
        )
        val fs = shader(
            GLES20.GL_FRAGMENT_SHADER,
            "#extension GL_OES_EGL_image_external : require\nprecision mediump float; varying vec2 v_TexCoord; varying vec2 v_Pos; uniform float u_Round; uniform samplerExternalOES u_Texture; void main() { if (u_Round > 0.5 && dot(v_Pos, v_Pos) > 1.0) discard; gl_FragColor = texture2D(u_Texture, v_TexCoord); }",
        )
        program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        posLoc = GLES20.glGetAttribLocation(program, "a_Position")
        texLoc = GLES20.glGetAttribLocation(program, "a_TexCoord")
        roundLoc = GLES20.glGetUniformLocation(program, "u_Round")
    }

    override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) {
        GLES20.glViewport(0, 0, w, h)
        width = w
        height = h
        geometryDirty = true
    }

    /** Texture corners for the zoomed picture: the picture is enlarged around the ring, so the ring keeps its place. */
    private fun updateZoomTex(z: Float) {
        if (!baseReady) return
        val cx = model.aimX * 2f - 1f
        val cy = 1f - model.aimY * 2f
        val xs = floatArrayOf(-1f, 1f, -1f, 1f)
        val ys = floatArrayOf(-1f, -1f, 1f, 1f)
        val out = FloatArray(8)
        for (i in 0 until 4) {
            val u = (ArMath.zoomSource(xs[i], cx, z) + 1f) / 2f
            val v = (ArMath.zoomSource(ys[i], cy, z) + 1f) / 2f
            out[i * 2] = baseTex[0] + u * (baseTex[2] - baseTex[0]) + v * (baseTex[4] - baseTex[0])
            out[i * 2 + 1] = baseTex[1] + u * (baseTex[3] - baseTex[1]) + v * (baseTex[5] - baseTex[1])
        }
        zoomTex.position(0)
        zoomTex.put(out)
        zoomTex.position(0)
    }

    private fun drawBackground() {
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(false)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureId)
        GLES20.glUseProgram(program)
        GLES20.glUniform1f(roundLoc, 0f)
        quad.position(0)
        val tex = if (baseReady) zoomTex else quadTex
        tex.position(0)
        GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, 0, quad)
        GLES20.glVertexAttribPointer(texLoc, 2, GLES20.GL_FLOAT, false, 0, tex)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glEnableVertexAttribArray(texLoc)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(posLoc)
        GLES20.glDisableVertexAttribArray(texLoc)
        GLES20.glDepthMask(true)
    }

    /**
     * The magnifier: the same camera picture drawn again into a small round window (the bubble), enlarged around the spot the
     * finger works on, so the exact place can be seen. The ring and the cross are drawn over it by the screen.
     */
    private fun drawLoupe() {
        if (!model.loupeOn || !baseReady || width == 0 || height == 0) return
        val size = model.loupeSize.toInt()
        if (size < 40) return
        val z = model.zoom
        val cx = model.aimX * 2f - 1f
        val cy = 1f - model.aimY * 2f
        val sx = model.loupeSX / width * 2f - 1f
        val sy = 1f - model.loupeSY / height * 2f
        val hx = (size / model.loupeMag) / width
        val hy = (size / model.loupeMag) / height
        val xs = floatArrayOf(-1f, 1f, -1f, 1f)
        val ys = floatArrayOf(-1f, -1f, 1f, 1f)
        val out = FloatArray(8)
        for (i in 0 until 4) {
            val px = sx + xs[i] * hx
            val py = sy + ys[i] * hy
            val u = (ArMath.zoomSource(px, cx, z) + 1f) / 2f
            val v = (ArMath.zoomSource(py, cy, z) + 1f) / 2f
            out[i * 2] = baseTex[0] + u * (baseTex[2] - baseTex[0]) + v * (baseTex[4] - baseTex[0])
            out[i * 2 + 1] = baseTex[1] + u * (baseTex[3] - baseTex[1]) + v * (baseTex[5] - baseTex[1])
        }
        loupeTex.position(0)
        loupeTex.put(out)
        loupeTex.position(0)
        val bx = model.loupeBX.toInt().coerceIn(0, maxOf(0, width - size))
        val by = (height - model.loupeBY.toInt() - size).coerceIn(0, maxOf(0, height - size))
        GLES20.glEnable(GLES20.GL_SCISSOR_TEST)
        GLES20.glScissor(bx, by, size, size)
        GLES20.glViewport(bx, by, size, size)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(false)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureId)
        GLES20.glUseProgram(program)
        GLES20.glUniform1f(roundLoc, 1f)
        quad.position(0)
        GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, 0, quad)
        GLES20.glVertexAttribPointer(texLoc, 2, GLES20.GL_FLOAT, false, 0, loupeTex)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glEnableVertexAttribArray(texLoc)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(posLoc)
        GLES20.glDisableVertexAttribArray(texLoc)
        GLES20.glUniform1f(roundLoc, 0f)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_SCISSOR_TEST)
        GLES20.glViewport(0, 0, width, height)
    }

    /** The first hit that is a real surface: a found plane (inside its edge), a depth point or a feature point with a direction. */
    private fun firstGoodHit(hits: List<HitResult>): Pair<HitResult, Boolean>? {
        for (h in hits) {
            val t = h.trackable
            if (t is Plane && t.isPoseInPolygon(h.hitPose)) return h to true
            if (t is DepthPoint) return h to false
            if (t is Point && t.orientationMode == Point.OrientationMode.ESTIMATED_SURFACE_NORMAL) return h to false
        }
        return null
    }

    private fun clearAnchors() {
        anchors.forEach { it.detach() }
        anchors.clear()
        shots.clear()
        angles.clear()
        frozen.clear()
        model.photos = emptyList()
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        val s = session ?: return
        if (width == 0 || height == 0) return
        if (geometryDirty) {
            s.setDisplayGeometry(displayRotation(context), width, height)
            geometryDirty = false
        }
        s.setCameraTextureName(textureId)
        val frame = try { s.update() } catch (ex: Exception) { return }
        if (frame.hasDisplayGeometryChanged()) {
            frame.transformCoordinates2d(Coordinates2d.OPENGL_NORMALIZED_DEVICE_COORDINATES, quad, Coordinates2d.TEXTURE_NORMALIZED, quadTex)
            quadTex.position(0)
            quadTex.get(baseTex)
            quadTex.position(0)
            baseReady = true
        }
        // The overview picture is taken without zoom, so the pins fit it exactly
        val shotNow = shotPending
        updateZoomTex(if (shotNow) 1f else model.zoom)
        drawBackground()
        drawLoupe()
        val camera = frame.camera
        val center = Offset(width * model.aimX, height * model.aimY)

        // Buttons: pin, undo, clear
        var wantPin = false
        while (true) {
            when (model.commands.poll() ?: break) {
                ArModel.PIN -> wantPin = true
                ArModel.UNDO -> if (anchors.isNotEmpty()) {
                    anchors.removeAt(anchors.lastIndex).detach()
                    if (shots.isNotEmpty()) shots.removeAt(shots.lastIndex)
                    if (frozen.isNotEmpty()) frozen.removeAt(frozen.lastIndex)
                    if (angles.isNotEmpty()) angles.removeAt(angles.lastIndex)
                    model.photos = shots.filterNotNull()
                }
                ArModel.CLEAR -> clearAnchors()
                ArModel.SHOT -> shotPending = true
                ArModel.MOVE -> movePending = true
            }
        }
        if (camera.trackingState != TrackingState.TRACKING) {
            smoother.reset()
            if (movePending) { movePending = false; model.note = "tracking"; model.noteAt = System.currentTimeMillis() }
            // The pins are not dropped: their numbers stay, they just cannot be drawn until the camera finds its place again
            model.info = ArFrameInfo(false, frozen.map { it.copyOf() }, emptyList(), null, false, center)
            if (wantPin) { model.note = "tracking"; model.noteAt = System.currentTimeMillis() }
            if (shotNow) { shotPending = false; model.note = "tracking"; model.noteAt = System.currentTimeMillis(); model.overview = null; model.shotTick = model.shotTick + 1 }
            return
        }
        camera.getProjectionMatrix(proj, 0, 0.05f, 100f)
        camera.getViewMatrix(view, 0)
        Matrix.multiplyMM(viewProj, 0, proj, 0, view, 0)

        // How the phone is held: the angle of the viewing direction above the horizon, and the sideways twist
        val cam = camera.displayOrientedPose
        val ax = cam.getTransformedAxis(0, 1f)
        val ay = cam.getTransformedAxis(1, 1f)
        val az = cam.getTransformedAxis(2, 1f)
        val tiltNow = ArMath.tilt(
            doubleArrayOf(-az[0].toDouble(), -az[1].toDouble(), -az[2].toDouble()),
            doubleArrayOf(ay[0].toDouble(), ay[1].toDouble(), ay[2].toDouble()),
            doubleArrayOf(ax[0].toDouble(), ax[1].toDouble(), ax[2].toDouble()),
        )
        if (shotNow) {
            shotPending = false
            model.overview = ArPhotoKit.capture(width, height, viewProj)
            model.shotTick = model.shotTick + 1
        }
        // A pin dragged to a new spot in the review: it is measured again from here, where the view is wider and the depth is better
        if (movePending) {
            movePending = false
            val i = model.moveIndex
            if (i in anchors.indices) {
                val hs = try { frame.hitTest(model.moveX, model.moveY) } catch (ex: Exception) { emptyList<HitResult>() }
                val g = firstGoodHit(hs) ?: hs.firstOrNull()?.let { it to false }
                if (g == null) {
                    model.note = "none"; model.noteAt = System.currentTimeMillis()
                } else {
                    val pose = g.first.hitPose
                    anchors[i].detach()
                    anchors[i] = s.createAnchor(Pose.makeTranslation(pose.tx(), pose.ty(), pose.tz()))
                    frozen[i] = doubleArrayOf(pose.tx().toDouble(), pose.ty().toDouble(), pose.tz().toDouble())
                }
            }
        }
        // After Done nothing is measured (no hit-tests), unless the "walk along the line" view is on
        val idle = model.review && !model.walk
        val hits = if (idle) emptyList<HitResult>() else try { frame.hitTest(center.x, center.y) } catch (ex: Exception) { emptyList<HitResult>() }
        // A good surface first; otherwise any hit the session offers (a plane edge, a feature point), so the button still works
        val good = firstGoodHit(hits) ?: hits.firstOrNull()?.let { it to false }
        model.hitKind = when (val tr = good?.first?.trackable) { is Plane -> "plane"; is DepthPoint -> "depth"; is Point -> "point"; null -> "none"; else -> "other" }
        model.planes = try { s.getAllTrackables(Plane::class.java).count { it.trackingState == TrackingState.TRACKING } } catch (ex: Exception) { 0 }
        // The point under the ring is the middle of the last few readings, so one noisy depth value cannot move it
        val smooth = if (good != null) {
            val pose = good.first.hitPose
            smoother.add(doubleArrayOf(pose.tx().toDouble(), pose.ty().toDouble(), pose.tz().toDouble()))
        } else {
            smoother.reset()
            null
        }
        val cp = camera.pose
        val dist: Double? = smooth?.let {
            val dx = it[0] - cp.tx(); val dy = it[1] - cp.ty(); val dz = it[2] - cp.tz()
            Math.sqrt(dx * dx + dy * dy + dz * dz)
        }
        if (wantPin) {
            if (good == null || smooth == null) {
                model.note = "none"
            } else if (ArMath.tooClose(dist)) {
                model.note = "close"
            } else if (!smoother.steady()) {
                model.note = "steady"
            } else {
                // A free anchor at the steadied point: it does not slide along with a feature point that is refined later
                anchors.add(s.createAnchor(Pose.makeTranslation(smooth[0].toFloat(), smooth[1].toFloat(), smooth[2].toFloat())))
                frozen.add(smooth.copyOf())
                angles.add(tiltNow.copyOf())
                shots.add(if (ArPrefs.photos) ArPhotoKit.capture(width, height, viewProj) else null)
                model.photos = shots.filterNotNull()
                model.note = null
            }
            model.noteAt = System.currentTimeMillis()
        }

        val worlds = ArrayList<DoubleArray>()
        val screens = ArrayList<Offset?>()
        val lostList = ArrayList<Boolean>()
        val mpps = ArrayList<Double>()
        for (i in anchors.indices) {
            val a = anchors[i]
            val fw = frozen[i]
            // The number uses the point as it was pinned; the dot follows the anchor while it is tracked
            worlds.add(fw.copyOf())
            val tracked = a.trackingState == TrackingState.TRACKING
            val at = if (tracked) a.pose.let { doubleArrayOf(it.tx().toDouble(), it.ty().toDouble(), it.tz().toDouble()) } else fw
            val sc = MeasureMath.project(viewProj, at[0], at[1], at[2], width.toDouble(), height.toDouble())
            screens.add(if (sc == null) null else Offset(sc[0].toFloat(), sc[1].toFloat()))
            lostList.add(!tracked)
            val ddx = at[0] - cp.tx(); val ddy = at[1] - cp.ty(); val ddz = at[2] - cp.tz()
            val dd = Math.sqrt(ddx * ddx + ddy * ddy + ddz * ddz)
            val focal = maxOf(1e-3, proj[0].toDouble() * width / 2.0)
            mpps.add(dd / focal)
        }
        val dpose = camera.displayOrientedPose
        val ra = dpose.getTransformedAxis(0, 1f)
        val ua = dpose.getTransformedAxis(1, 1f)
        model.info = ArFrameInfo(
            true, worlds, screens, smooth, good?.second == true, center, smoother.steady(), dist, lostList, tiltNow, angles.map { it.copyOf() },
            mpps, doubleArrayOf(ra[0].toDouble(), ra[1].toDouble(), ra[2].toDouble()), doubleArrayOf(ua[0].toDouble(), ua[1].toDouble(), ua[2].toDouble()),
        )
    }

    fun release() {
        clearAnchors()
    }
}

/** What the person is measuring in the camera view. */
private enum class ArKind { LENGTH, AREA, HEIGHT }

/** Number of decimals that shows about one millimetre in the unit at [unit]. */
private fun arDecimals(unit: Int): Int = ArMath.decimalsFor(MeasureMath.UNITS[unit].second)

/** A number with the decimals that fit the unit, no trailing zeros. */
private fun arNum(v: Double, unit: Int): String {
    if (v.isNaN() || v.isInfinite()) return ""
    return java.math.BigDecimal(v).setScale(arDecimals(unit), java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
}

/** Writes a length given in metres in the unit at [unit] (a number with its short name). */
private fun lengthText(metres: Double, unit: Int): String =
    arNum(MeasureMath.inUnit(metres * 1000.0, unit), unit) + " " + MeasureMath.UNITS[unit].first

/** Writes an area given in square metres in the square of the unit at [unit]. */
private fun areaText(squareMetres: Double, unit: Int): String {
    val f = MeasureMath.UNITS[unit].second
    return arNum(squareMetres * 1_000_000.0 / (f * f), unit) + " " + MeasureMath.UNITS[unit].first + "²"
}

/** The units offered in the camera view; the long ones (km, mi, yd) make no sense for things within arm's reach. */
private val AR_UNITS = listOf("mm", "cm", "m", "in", "ft")

@Composable
private fun ArUnits(chosen: Int, onMore: () -> Unit, onChoose: (Int) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        AR_UNITS.forEach { name ->
            val i = MeasureMath.unitIndex(name)
            RefChip(name, chosen == i) { onChoose(i) }
        }
        RefChip("⋯ " + t("All units", "সব ইউনিট"), AR_UNITS.none { MeasureMath.unitIndex(it) == chosen }) { onMore() }
    }
}

/** The second way of writing a length: millimetres for the old measures (in, ft ...), feet and inches for the metric ones. */
private fun arAlt(metres: Double, unit: Int): String =
    if (MeasureMath.UNITS[unit].first in listOf("in", "ft", "yd", "mi", "mil", "fathom", "chain", "furlong")) lengthText(metres, MeasureMath.unitIndex("mm"))
    else ArMath.feetInches(metres)

/** The tilt as outlined text (dark outline, bright fill, no box): green when the phone is upright or flat. */
@Composable
private fun ArTiltReadout(tilt: DoubleArray, modifier: Modifier = Modifier) {
    val pitch = tilt[0]
    val level = Math.abs(pitch) < 1.5 || Math.abs(pitch) > 88.5
    val text = arPitchText(pitch) + "   " + t("roll ", "পাশে ") + Math.round(tilt[1]) + "°"
    Canvas(modifier.size(width = 230.dp, height = 28.dp)) {
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 15.sp.toPx(); textAlign = android.graphics.Paint.Align.CENTER; typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        val x = size.width / 2f
        val y = size.height * 0.72f
        paint.style = android.graphics.Paint.Style.STROKE; paint.strokeWidth = 3.dp.toPx(); paint.color = 0xCC000000.toInt()
        drawContext.canvas.nativeCanvas.drawText(text, x, y, paint)
        paint.style = android.graphics.Paint.Style.FILL; paint.color = if (level) 0xFF4CD964.toInt() else 0xFFFFFFFF.toInt()
        drawContext.canvas.nativeCanvas.drawText(text, x, y, paint)
    }
}

/** "35° ↓" for a phone pointing 35 degrees below the horizon, "12° ↑" above it. */
private fun arPitchText(pitch: Double): String = Math.round(Math.abs(pitch)).toString() + "° " + (if (pitch < 0) "↓" else "↑")

/** One decimal, a dot as the separator. */
private fun arDeg(v: Double): String = String.format(java.util.Locale.US, "%.1f", v) + "°"

/** How much a line rises or falls: "level" or "3.2° ↑". */
private fun arSlopeText(deg: Double): String =
    if (Math.abs(deg) < 0.5) t("level", "সমতল") else arDeg(Math.abs(deg)) + (if (deg > 0) " ↑" else " ↓")

@Composable
private fun ArStatusChip(color: Color, text: String) {
    Row(
        Modifier.clip(RoundedCornerShape(18.dp)).background(Color(0xB3000000)).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        BasicText(text, style = label(13, Color.White, FontWeight.SemiBold))
    }
}

/**
 * Measure in the camera view, in the way of the iPhone Measure app: aim the centre point at a surface, tap the round
 * button to pin the start, move, and pin again. Each pin starts the next side. Length, area and height modes.
 * [onUse] sends the main answer to the calculator.
 */
@Composable
internal fun ArMeasure(onUse: (String) -> Unit, onUnsupported: () -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var permitted by remember { mutableStateOf(context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permitted = it }
    val dim = label(14, GColors.TextSecondary)

    if (!permitted) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BasicText(
                t("Camera measuring needs the camera. The picture stays on your phone; nothing is recorded or sent.", "ক্যামেরায় মাপতে ক্যামেরা লাগবে। ছবি ফোনেই থাকে; কিছু রেকর্ড বা পাঠানো হয় না।"),
                style = dim,
            )
            RefButton(t("Allow the camera", "ক্যামেরার অনুমতি দিন"), { ask.launch(Manifest.permission.CAMERA) })
        }
        return
    }

    ArPrefs.load(context)
    val model = remember { ArModel() }
    val renderer = remember { ArRenderer(context, model) }
    var kind by remember { mutableStateOf(ArKind.LENGTH) }
    // The pins and pictures frozen when Done is pressed; null while measuring
    var frozenRaw by remember { mutableStateOf<List<DoubleArray>?>(null) }
    var frozenPhotos by remember { mutableStateOf<List<ArPhoto>>(emptyList()) }
    var shotIndex by remember { mutableStateOf(-1) }
    var calib by remember { mutableStateOf(false) }
    var calMode by remember { mutableStateOf(false) }
    var calDialog by remember { mutableStateOf(false) }
    var calKnown by remember { mutableStateOf("") }
    var calUnit by remember { mutableStateOf(-1) }
    LaunchedEffect(ArCalib.startRequest) { if (ArCalib.startRequest) { calMode = true; ArCalib.startRequest = false } }
    var scale by remember { mutableStateOf(readScale(context)) }
    // The message about the last press of the round button disappears after a few seconds
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(model.noteAt) { kotlinx.coroutines.delay(3500); nowMs = System.currentTimeMillis() }
    var unit by remember {
        mutableStateOf(MeasureMath.unitIndex(
            if (ArPrefs.unitName.isNotEmpty()) ArPrefs.unitName else if (UiSettings.lengthUnit in AR_UNITS) UiSettings.lengthUnit else "mm",
        ))
    }
    LaunchedEffect(ArPrefs.unitName) { if (ArPrefs.unitName.isNotEmpty()) unit = MeasureMath.unitIndex(ArPrefs.unitName) }
    var unitMenu by remember { mutableStateOf(false) }
    // After Done the camera stays on, but nothing is measured: only the pins on the picture and the shutter
    var review by remember { mutableStateOf(false) }
    var walk by remember { mutableStateOf(false) }
    LaunchedEffect(review) { model.review = review; if (!review) { walk = false; model.walk = false } }
    LaunchedEffect(walk) { model.walk = walk }
    var sliderOn by remember { mutableStateOf(false) }
    // A pin held by a finger in the review (its index and where the finger is, in view pixels)
    var dragPin by remember { mutableStateOf(-1) }
    var frozenAngles by remember { mutableStateOf<List<DoubleArray>>(emptyList()) }
    val boxSize = remember { floatArrayOf(0f, 0f) }
    var dragAt by remember { mutableStateOf(Offset.Zero) }
    // The visible camera area ends where the slim bottom bar starts; until a finger moves the ring it stays centred in that area
    var barH by remember { mutableStateOf(0f) }
    var ringMoved by remember { mutableStateOf(false) }
    var ringHeld by remember { mutableStateOf(false) }
    val barHold = remember { floatArrayOf(0f) }
    barHold[0] = if (!review && !ArFull.on) barH else 0f
    // Full screen: only the ring, the pins and a few round buttons stay; the phone's bars hide too
    DisposableEffect(Unit) { onDispose { ArFull.on = false } }
    DisposableEffect(ArFull.on) {
        val window = arActivity(context)?.window
        if (window != null) {
            val bars = androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
            if (ArFull.on) {
                bars.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                bars.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            // Leaving full screen: bring the bars back unless the whole app is set to full screen
            if (window != null && !UiSettings.shownFullScreen) {
                androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            }
        }
    }
    LaunchedEffect(sliderOn, model.zoom) { if (sliderOn) { kotlinx.coroutines.delay(6000); sliderOn = false } }
    var surface by remember { mutableStateOf<GLSurfaceView?>(null) }
    var sheet by remember { mutableStateOf(false) }
    // Back: closes the open menu, then full screen, then the result (a new measurement starts) or the review; only then the page closes
    DisposableEffect(Unit) {
        ArFull.backHook = {
            when {
                unitMenu -> { unitMenu = false; true }
                sheet -> { sheet = false; true }
                ArFull.on -> { ArFull.on = false; true }
                frozenRaw != null -> {
                    model.commands.add(ArModel.CLEAR); frozenRaw = null; review = false; model.overview = null; model.zoom = 1f
                    true
                }
                review -> { review = false; model.overview = null; true }
                else -> false
            }
        }
        onDispose { ArFull.backHook = null }
    }
    // The ring starts in the middle, at the height chosen in Settings; a finger can still move it
    LaunchedEffect(ArPrefs.ringPct, ArPrefs.recentre) {
        ringMoved = false
        model.aimX = 0.5f
        model.aimY = if (boxSize[1] > 0f) ((ArPrefs.ringPct / 100f) * (boxSize[1] - barHold[0]) / boxSize[1]).coerceIn(0.1f, 0.9f) else ArPrefs.ringPct / 100f
    }
    // Re-centre whenever the visible area changes (the bottom bar comes or goes) and the ring has not been moved by hand
    LaunchedEffect(barH, review, ArFull.on, ringMoved) {
        if (!ringMoved && boxSize[1] > 0f) {
            model.aimX = 0.5f
            model.aimY = ((ArPrefs.ringPct / 100f) * (boxSize[1] - barHold[0]) / boxSize[1]).coerceIn(0.1f, 0.9f)
        }
    }

    // Open the camera session when the screen is shown, and close it when it is hidden
    DisposableEffect(lifecycle) {
        var installRequested = true
        var session: Session? = null
        fun open() {
            val activity = findActivity(context) ?: return
            try {
                if (session == null) {
                    when (ArCoreApk.getInstance().requestInstall(activity, installRequested)) {
                        ArCoreApk.InstallStatus.INSTALL_REQUESTED -> { installRequested = false; return }
                        ArCoreApk.InstallStatus.INSTALLED -> {}
                    }
                    val s = Session(context)
                    val config = Config(s)
                    config.updateMode = Config.UpdateMode.LATEST_CAMERA_IMAGE
                    config.planeFindingMode = Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL
                    config.focusMode = Config.FocusMode.AUTO
                    if (s.isDepthModeSupported(Config.DepthMode.AUTOMATIC)) { config.depthMode = Config.DepthMode.AUTOMATIC; model.depthOn = true } else model.depthOn = false
                    s.configure(config)
                    session = s
                    renderer.session = s
                }
                session?.resume()
                surface?.onResume()
                model.problem = null
            } catch (ex: Exception) {
                model.problem = ex.javaClass.simpleName
            }
        }
        fun close() {
            surface?.onPause()
            try { session?.pause() } catch (ex: Exception) { /* already paused */ }
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) open()
            if (event == Lifecycle.Event.ON_PAUSE) close()
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) open()
        onDispose {
            lifecycle.removeObserver(observer)
            close()
            renderer.session = null
            renderer.release()
            try { session?.close() } catch (ex: Exception) { /* closed */ }
        }
    }

    val ringReach = with(androidx.compose.ui.platform.LocalDensity.current) { 90.dp.toPx() }
    val pinReach = with(androidx.compose.ui.platform.LocalDensity.current) { 40.dp.toPx() }
    // When the camera area grows or shrinks (full screen), the ring keeps its place on the phone's screen
    val lastBox = remember { floatArrayOf(0f, 0f) }
    Box(
        Modifier.fillMaxSize().onGloballyPositioned { lc ->
            val top = lc.positionInWindow().y
            val h = lc.size.height.toFloat()
            boxSize[0] = lc.size.width.toFloat(); boxSize[1] = h
            if (h > 0f && (h != lastBox[1] || top != lastBox[0])) {
                if (!ringMoved) {
                    model.aimX = 0.5f
                    model.aimY = ((ArPrefs.ringPct / 100f) * (h - barHold[0]) / h).coerceIn(0.1f, 0.9f)
                } else if (lastBox[1] > 0f) {
                    val screenY = lastBox[0] + model.aimY * lastBox[1]
                    model.aimY = ((screenY - top) / h).coerceIn(0.1f, 0.9f)
                }
                lastBox[0] = top; lastBox[1] = h
            }
        }.background(Color.Black).mouseGrab(near = { at, size ->
            val x = at.x - size.width * model.aimX
            val y = at.y - size.height * model.aimY
            x * x + y * y < ringReach * ringReach
        }).pointerInput(Unit) {
            // One finger on the ring moves it; two fingers anywhere zoom the picture (digital zoom around the ring)
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val cx = size.width * model.aimX
                val cy = size.height * model.aimY
                // In the review a pin close to the finger can be dragged to where it really belongs
                var pinDrag = -1
                if (model.review && frozenRaw == null) {
                    val inf = model.info
                    val zc0 = inf?.center
                    val z0 = model.zoom
                    if (inf != null && zc0 != null) {
                        var best = pinReach * pinReach
                        inf.pinsScreen.forEachIndexed { i, o ->
                            if (o != null) {
                                val sx = zc0.x + (o.x - zc0.x) * z0
                                val sy = zc0.y + (o.y - zc0.y) * z0
                                val d2 = (down.position.x - sx) * (down.position.x - sx) + (down.position.y - sy) * (down.position.y - sy)
                                if (d2 < best) { best = d2; pinDrag = i }
                            }
                        }
                    }
                    if (pinDrag >= 0) { dragPin = pinDrag; dragAt = down.position; down.consume() }
                }
                var dragging = pinDrag < 0 && (!model.review || model.walk) && (down.position.x - cx) * (down.position.x - cx) + (down.position.y - cy) * (down.position.y - cy) < ringReach * ringReach
                do {
                    val event = awaitPointerEvent()
                    val pressed = event.changes.filter { it.pressed }
                    if (pinDrag >= 0 && pressed.size == 1) {
                        dragAt = pressed[0].position
                        pressed[0].consume()
                    } else if (pressed.size >= 2) {
                        dragging = false
                        if (ArPrefs.pinchZoom) {
                            val a = pressed[0]
                            val b = pressed[1]
                            val now = Math.hypot((a.position.x - b.position.x).toDouble(), (a.position.y - b.position.y).toDouble()).toFloat()
                            val before = Math.hypot((a.previousPosition.x - b.previousPosition.x).toDouble(), (a.previousPosition.y - b.previousPosition.y).toDouble()).toFloat()
                            if (before > 1f) {
                                model.zoom = (model.zoom * now / before).coerceIn(1f, 8f)
                                sliderOn = true
                            }
                            event.changes.forEach { it.consume() }
                        }
                    } else if (dragging && pressed.size == 1) {
                        val ch = pressed[0]
                        val d = ch.positionChange()
                        ringMoved = true
                        ringHeld = true
                        model.aimX = (model.aimX + d.x / size.width).coerceIn(0.06f, 0.94f)
                        model.aimY = (model.aimY + d.y / size.height).coerceIn(0.1f, 0.9f)
                        ch.consume()
                    }
                } while (event.changes.any { it.pressed })
                ringHeld = false
                if (pinDrag >= 0) {
                    // The spot in the camera's own pixels (the picture was zoomed around the ring)
                    val inf = model.info
                    val zc1 = inf?.center ?: Offset(size.width * model.aimX, size.height * model.aimY)
                    model.moveIndex = pinDrag
                    model.moveX = zc1.x + (dragAt.x - zc1.x) / model.zoom
                    model.moveY = zc1.y + (dragAt.y - zc1.y) / model.zoom
                    model.commands.add(ArModel.MOVE)
                    dragPin = -1
                }
            }
        },
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                GLSurfaceView(ctx).apply {
                    preserveEGLContextOnPause = true
                    setEGLContextClientVersion(2)
                    setEGLConfigChooser(8, 8, 8, 8, 16, 0)
                    setRenderer(renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    surface = this
                }
            },
        )
        val info = model.info
        val problem = model.problem
        if (problem != null) {
            Column(Modifier.align(Alignment.Center).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BasicText(
                    t("Camera measuring does not work on this phone ($problem). Use the Photo or Tilt tab.", "এই ফোনে ক্যামেরা মাপ চলছে না ($problem)। ছবি বা টিল্ট ট্যাব ব্যবহার করুন।"),
                    style = label(15, Color.White, FontWeight.Medium),
                )
                RefButton(t("Open the Photo tab", "ছবি ট্যাব খুলুন"), onUnsupported)
            }
            return@Box
        }
        val amber = GColors.Amber
        val accent = Color(0xFF4FC3F7)
        val green = Color(0xFF4CD964)
        // Raw pins place the dots on the picture; the calibrated ones give the numbers
        val rawPins = info?.pinsWorld ?: emptyList()
        val pins = rawPins.map { ArMath.scaled(it, scale) }
        val screens = info?.pinsScreen ?: emptyList()
        val hit = info?.hitWorld?.let { ArMath.scaled(it, scale) }
        val tooClose = info != null && ArMath.tooClose(info.distance)
        val ready = info != null && info.tracking && hit != null && info.steady && !tooClose

        // Height mode uses only the first pin and the live point; the others use the whole chain
        val chain = if (kind == ArKind.HEIGHT) pins.take(1) else pins
        val closed = kind == ArKind.AREA && chain.size >= 3
        // The pinned part and the live part are kept apart: the big number only counts what is pinned
        val pinned = MeasureMath.pathLength(chain, closed)
        val live = if (hit != null && chain.isNotEmpty() && !closed) MeasureMath.distance3(chain.last(), hit) else null
        val liveHeight = if (hit != null && chain.isNotEmpty()) MeasureMath.verticalDelta(chain.first(), hit) else null

        // The zoom enlarges the picture around the ring, so the pins and lines are moved the same way
        val zc = info?.center ?: Offset.Zero
        val zoomF = model.zoom
        val zScreens: List<Offset?> = screens.mapIndexed { i, o -> if (i == dragPin) dragAt else if (o == null) null else Offset(zc.x + (o.x - zc.x) * zoomF, zc.y + (o.y - zc.y) * zoomF) }
        // The magnifier while a pin or the ring is held by a finger: its spot and bubble go to the camera thread
        val loupeDensity = androidx.compose.ui.platform.LocalDensity.current
        val loupeSizePx = with(loupeDensity) { 118.dp.toPx() }
        val loupeGapPx = with(loupeDensity) { 64.dp.toPx() }
        val loupeLive = ArPrefs.loupe && (dragPin >= 0 || ringHeld) && boxSize[0] > 0f && boxSize[1] > 0f
        val loupeSpot = if (dragPin >= 0) dragAt else Offset(boxSize[0] * model.aimX, boxSize[1] * model.aimY)
        val loupeBub = ArMath.loupePlace(loupeSpot.x.toDouble(), loupeSpot.y.toDouble(), loupeSizePx.toDouble(), loupeGapPx.toDouble(), boxSize[0].toDouble().coerceAtLeast(1.0), boxSize[1].toDouble().coerceAtLeast(1.0))
        androidx.compose.runtime.SideEffect {
            model.loupeSX = loupeSpot.x; model.loupeSY = loupeSpot.y
            model.loupeBX = loupeBub[0].toFloat(); model.loupeBY = loupeBub[1].toFloat()
            model.loupeSize = loupeSizePx
            model.loupeMag = ArPrefs.LOUPE_MAGS[ArPrefs.loupeMag]
            model.loupeOn = loupeLive
        }
        // Nothing live is drawn once the result is on screen, and nothing is drawn outside the camera view
        Canvas(Modifier.fillMaxSize().clipToBounds()) {
            val paint = android.graphics.Paint().apply {
                color = android.graphics.Color.WHITE
                textSize = 15f * density
                isAntiAlias = true
                isFakeBoldText = true
                textAlign = android.graphics.Paint.Align.CENTER
            }
            val tagBg = android.graphics.Paint().apply { color = 0xF2FFFFFF.toInt(); isAntiAlias = true }
            val tagLive = android.graphics.Paint().apply { color = 0xE64FC3F7.toInt(); isAntiAlias = true }
            // A number on a small dark (or blue) tag, so it reads on any picture
            fun tag(text: String, x: Float, y: Float, bg: android.graphics.Paint, ink: Int) {
                val nc = drawContext.canvas.nativeCanvas
                val w = paint.measureText(text)
                nc.drawRoundRect(x - w / 2 - 10f, y - paint.textSize - 2f, x + w / 2 + 10f, y + 10f, 14f, 14f, bg)
                paint.color = ink
                nc.drawText(text, x, y, paint)
                paint.color = android.graphics.Color.WHITE
            }
            // Filled area first
            if (closed) {
                val pts = zScreens.take(chain.size).filterNotNull()
                if (pts.size >= 3) {
                    val path = Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) }; close() }
                    drawPath(path, amber.copy(alpha = 0.25f))
                }
            }
            val shown = zScreens.take(chain.size)
            for (i in 1 until shown.size) {
                val a = shown[i - 1]; val b = shown[i]
                if (a != null && b != null) {
                    drawLine(Color.White, a, b, strokeWidth = 6f)
                    tag(lengthText(MeasureMath.distance3(chain[i - 1], chain[i]), unit), (a.x + b.x) / 2, (a.y + b.y) / 2 - 14f, tagBg, android.graphics.Color.BLACK)
                }
            }
            if (closed && shown.size >= 3) {
                val a = shown.last(); val b = shown.first()
                if (a != null && b != null) {
                    drawLine(Color.White, a, b, strokeWidth = 6f)
                    tag(lengthText(MeasureMath.distance3(chain.last(), chain.first()), unit), (a.x + b.x) / 2, (a.y + b.y) / 2 - 14f, tagBg, android.graphics.Color.BLACK)
                }
            }
            // The moving line from the last pin to the ring, with its own length on it
            val c = info?.center
            if (c != null && info != null && info.tracking && shown.isNotEmpty() && !closed && !review && frozenRaw == null) {
                val last = shown.last()
                if (last != null) {
                    drawLine(accent, last, c, strokeWidth = 5f)
                    val text = if (kind == ArKind.HEIGHT) liveHeight?.let { lengthText(it, unit) } else live?.let { "+ " + lengthText(it, unit) }
                    if (text != null) tag(text, (last.x + c.x) / 2, (last.y + c.y) / 2 - 22f, tagLive, android.graphics.Color.BLACK)
                }
            }
            // The pin: a white dot with a soft dark halo so it shows on any picture; yellow when its anchor lost tracking
            val pr = ArPrefs.pinRadiusDp() * density
            shown.forEachIndexed { i, p ->
                if (p != null) {
                    val lostPin = info?.pinsLost?.getOrNull(i) == true
                    drawPinMark(ArPrefs.pinStyle, p, pr, if (lostPin) amber else Color.White)
                }
            }
            // The ring: white; red when the camera is lost or the surface is too close
            if (c != null && frozenRaw == null && (!review || walk)) {
                val bad = info == null || !info.tracking || ArMath.tooClose(info.distance)
                val col = if (bad) Color(0xFFFF5252) else Color.White
                // A dark outline under the ring keeps it visible on a white wall too
                drawCircle(Color(0x8C000000), ArPrefs.ringRadiusDp().dp.toPx(), c, style = Stroke(width = 5.5f.dp.toPx()))
                drawCircle(Color(0x8C000000), 4f.dp.toPx(), c)
                drawCircle(col, ArPrefs.ringRadiusDp().dp.toPx(), c, style = Stroke(width = 2.5f.dp.toPx()))
                drawCircle(col, 2.5f.dp.toPx(), c)
            }
            // The magnifier's round frame and the cross on the exact spot; the picture inside is drawn by the camera view
            if (loupeLive) {
                val bc = Offset(loupeBub[0].toFloat() + loupeSizePx / 2f, loupeBub[1].toFloat() + loupeSizePx / 2f)
                drawCircle(Color(0xCC000000), loupeSizePx / 2f + 2.5f * density, bc, style = Stroke(width = 5f * density))
                drawCircle(Color.White, loupeSizePx / 2f, bc, style = Stroke(width = 2.5f * density))
                val arm = 16f * density
                val hole = 4f * density
                val cross = listOf(
                    Offset(bc.x - arm, bc.y) to Offset(bc.x - hole, bc.y), Offset(bc.x + hole, bc.y) to Offset(bc.x + arm, bc.y),
                    Offset(bc.x, bc.y - arm) to Offset(bc.x, bc.y - hole), Offset(bc.x, bc.y + hole) to Offset(bc.x, bc.y + arm),
                )
                cross.forEach { (p0, p1) -> drawLine(Color(0xCC000000), p0, p1, strokeWidth = 4.5f * density) }
                cross.forEach { (p0, p1) -> drawLine(Color.White, p0, p1, strokeWidth = 2f * density) }
                drawCircle(amber, 1.8f * density, bc)
                // How far the pin was moved and how its sides change, written live under the bubble
                val di = dragPin
                val so = screens.getOrNull(di)
                val mpp = info?.pinsMpp?.getOrNull(di)
                val ra = info?.camRight
                val ua = info?.camUp
                val rp = rawPins.getOrNull(di)
                if (di >= 0 && so != null && mpp != null && ra != null && ua != null && rp != null) {
                    val sx0 = zc.x + (so.x - zc.x) * zoomF
                    val sy0 = zc.y + (so.y - zc.y) * zoomF
                    val k = mpp / zoomF
                    val dxm = (dragAt.x - sx0) * k
                    val dym = -(dragAt.y - sy0) * k
                    val moveText = (if (dxm >= 0) "→ " else "← ") + lengthText(Math.abs(dxm) * scale, unit) + "   " + (if (dym >= 0) "↑ " else "↓ ") + lengthText(Math.abs(dym) * scale, unit)
                    var ty = loupeBub[1].toFloat() + loupeSizePx + 26f * density
                    if (ty > size.height - 40f * density) ty = loupeBub[1].toFloat() - 14f * density
                    tag(moveText, bc.x.coerceIn(120f * density, size.width - 120f * density), ty, tagLive, android.graphics.Color.BLACK)
                    // The sides next to the held pin: what they were and what they become
                    val nw = doubleArrayOf(
                        rp[0] + ra[0] * dxm + ua[0] * dym, rp[1] + ra[1] * dxm + ua[1] * dym, rp[2] + ra[2] * dxm + ua[2] * dym,
                    )
                    val newPin = ArMath.scaled(nw, scale)
                    var row = 1
                    listOf(di - 1, di + 1).forEach { j ->
                        val other = pins.getOrNull(j)
                        if (other != null) {
                            val before = MeasureMath.distance3(pins[di], other)
                            val after = MeasureMath.distance3(newPin, other)
                            val diff = after - before
                            val line = lengthText(before, unit) + " → " + lengthText(after, unit) + "  (" + (if (diff >= 0) "+" else "−") + lengthText(Math.abs(diff), unit) + ")"
                            tag(line, bc.x.coerceIn(150f * density, size.width - 150f * density), ty + row * 34f * density, tagBg, android.graphics.Color.BLACK)
                            row++
                        }
                    }
                }
            }
        }

        // What is pinned, as one short text, for the top and for the bar looks
        val totalText: String? = when (kind) {
            ArKind.LENGTH -> if (chain.size >= 2) lengthText(pinned, unit) else null
            ArKind.AREA -> if (chain.size >= 3) areaText(MeasureMath.polygonArea3(chain), unit) else if (chain.size >= 2) lengthText(pinned, unit) else null
            ArKind.HEIGHT -> if (pins.size >= 2) lengthText(MeasureMath.verticalDelta(pins[0], pins[1]), unit) else null
        }
        val liveShort: String? = if (kind == ArKind.HEIGHT) liveHeight?.let { lengthText(it, unit) } else live?.let { "+ " + lengthText(it, unit) }
        val noteText = if (model.noteAt > 0L && maxOf(nowMs, System.currentTimeMillis()) - model.noteAt < 3500L) when (model.note) {
            "none" -> t("No surface here. Aim at a textured, well-lit surface.", "এখানে তল নেই। নকশাওয়ালা, আলোকিত তলে তাক করুন।")
            "close" -> t("Too close: move the phone back a little.", "খুব কাছে: ফোন একটু পিছিয়ে নিন।")
            "tracking" -> t("Move the phone slowly first.", "আগে ফোন আস্তে নাড়ুন।")
            "steady" -> t("Hold still for a moment, then tap again.", "এক মুহূর্ত স্থির রেখে আবার চাপুন।")
            else -> null
        } else null
        val step = ArPrefs.style == 7
        val bubble = noteText ?: when {
            info == null -> t("Starting the camera…", "ক্যামেরা চালু হচ্ছে…")
            !info.tracking -> t("Move slowly, finding its place", "আস্তে নাড়ুন, জায়গা চিনছে")
            hit == null -> t("Aim at a surface", "কোনো তলের দিকে তাক করুন")
            tooClose -> t("Too close: move the phone back", "খুব কাছে: ফোন একটু পিছিয়ে নিন")
            !info.steady -> t("Hold steady…", "স্থির রাখুন…")
            info.pinsLost.any { it } -> t("A pin lost its place; numbers are kept", "একটি পিন জায়গা হারিয়েছে; সংখ্যা ঠিক আছে")
            step && pins.isEmpty() -> t("Step 1: aim at the start, tap +", "ধাপ ১: শুরুতে তাক করে + চাপুন")
            step -> t("Step 2: go to the next point, tap +", "ধাপ ২: পরের বিন্দুতে গিয়ে + চাপুন")
            else -> t("Add a point", "পয়েন্ট বসান")
        }
        val warn = noteText != null || tooClose || (info != null && !info.tracking)
        val canDone = pins.size >= 2
        // Done: the camera stays on but nothing is measured any more; the shutter takes the one picture with the whole line
        val doFinish = { model.overview = null; review = true; walk = false; ArFull.on = false; model.zoom = 1f }
        // To the result screen, with the overview picture when there is one
        val showResult = { withShot: Boolean ->
            frozenAngles = model.info?.pinAngles ?: emptyList()
            frozenRaw = rawPins.toList()
            frozenPhotos = if (withShot) model.photos + listOfNotNull(model.overview) else model.photos
            shotIndex = -1
        }
        // After Done: when every pin is already in view (pinned from a distance with the zoom), the overview picture is taken at once
        LaunchedEffect(review) {
            if (review && ArPrefs.autoShot && frozenRaw == null) {
                kotlinx.coroutines.delay(500)
                val inf = model.info
                val need = if (kind == ArKind.HEIGHT) 2 else 1
                val spots = inf?.pinsScreen?.take(if (kind == ArKind.HEIGHT) 2 else Int.MAX_VALUE) ?: emptyList()
                val allIn = inf != null && inf.tracking && spots.size >= need &&
                    spots.all { it != null && it.x in 24f..(boxSize[0] - 24f) && it.y in 24f..(boxSize[1] - 24f) }
                if (allIn && review && frozenRaw == null) model.commands.add(ArModel.SHOT)
            }
        }
        LaunchedEffect(model.shotTick) { if (model.shotTick > 0 && review && frozenRaw == null) showResult(true) }

        // Top: settings button, the total, and Done when it is set to the top
        if (!ArFull.on) Box(
            Modifier.align(Alignment.TopStart).padding(top = 12.dp, start = 12.dp).size(44.dp).clip(CircleShape)
                .background(Color(0x401E1E1E)).clickable { sheet = true },
            contentAlignment = Alignment.Center,
        ) { BasicText("⚙", style = label(20, Color.White, FontWeight.Medium).copy(shadow = Shadow(Color(0xCC000000), Offset(0f, 1f), 6f))) }
        if (ArFull.on && !review) {
            Box(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 36.dp).size(78.dp).clip(CircleShape)
                    .background(Color(0x661E1E1E)).clickable { model.commands.add(ArModel.PIN) },
                contentAlignment = Alignment.Center,
            ) { BasicText("+", style = label(40, Color.White, FontWeight.Light)) }
            if (canDone) Box(
                Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 50.dp).size(52.dp).clip(CircleShape)
                    .background(Color(0xB3FFB300)).clickable { doFinish() },
                contentAlignment = Alignment.Center,
            ) { BasicText("✓", style = label(22, GColors.Ink, FontWeight.Bold)) }
            // The way back: big and easy to see, low at the left under the thumb
            Row(
                Modifier.align(Alignment.BottomStart).padding(start = 20.dp, bottom = 54.dp).clip(RoundedCornerShape(26.dp))
                    .background(Color(0xB3000000)).border(1.5.dp, Color(0xCCFFFFFF), RoundedCornerShape(26.dp))
                    .clickable { ArFull.on = false }.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BasicText("⤡", style = label(20, Color.White, FontWeight.Bold))
                BasicText(t("Exit", "ফিরুন"), style = label(15, Color.White, FontWeight.SemiBold))
            }
        }
        // The phone's tilt as thin outlined text, so nothing under it is hidden; it stays in full screen too
        val tiltNow = info?.tilt
        if (ArPrefs.showTilt && tiltNow != null && frozenRaw == null) ArTiltReadout(tiltNow, Modifier.align(Alignment.TopCenter).padding(top = if (ArFull.on) 14.dp else 62.dp))
        // The zoom button: opens a small panel with quick steps and minus / plus (a pinch does the same)
        if (ArPrefs.zoomSlider && !ArFull.on) Box(
            Modifier.align(Alignment.TopStart).padding(top = 12.dp, start = 64.dp).size(44.dp).clip(CircleShape)
                .background(if (sliderOn) Color(0xE6FFB300) else Color(0x401E1E1E)).clickable { sliderOn = !sliderOn },
            contentAlignment = Alignment.Center,
        ) { BasicText("🔍", style = label(18, Color.White, FontWeight.Medium).copy(shadow = Shadow(Color(0xCC000000), Offset(0f, 1f), 6f))) }
        if (model.zoom > 1.05f && !sliderOn && !ArFull.on) Box(Modifier.align(Alignment.TopStart).padding(top = 62.dp, start = 14.dp)) {
            BasicText("%.1f×".format(model.zoom), style = label(13, Color.White, FontWeight.SemiBold).copy(shadow = Shadow(Color(0xCC000000), Offset(0f, 1f), 6f)))
        }
        if (sliderOn && ArPrefs.zoomSlider && !ArFull.on) Row(
            Modifier.align(Alignment.TopStart).padding(top = 62.dp, start = 12.dp).clip(RoundedCornerShape(26.dp)).background(Color(0xB3000000))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            ZoomStepBtn("−", false, { model.zoom = (model.zoom / 1.25f).coerceIn(1f, 8f); sliderOn = true })
            for (step in listOf(1f, 2f, 4f, 8f)) ZoomStepBtn("${step.toInt()}×", Math.abs(model.zoom - step) < 0.06f, { model.zoom = step; sliderOn = true })
            ZoomStepBtn("+", false, { model.zoom = (model.zoom * 1.25f).coerceIn(1f, 8f); sliderOn = true })
        }
        if (ArPrefs.showTotal && totalText != null && ArPrefs.style != 2 && ArPrefs.style != 6 && !ArFull.on) {
            Box(Modifier.align(Alignment.TopCenter).padding(top = 18.dp)) {
                if (ArPrefs.style == 5) BasicText(totalText, style = label(40, Color.White, FontWeight.Bold))
                else Box(Modifier.clip(RoundedCornerShape(16.dp)).background(Color(0x9E1E1E1E)).padding(horizontal = 14.dp, vertical = 6.dp)) {
                    BasicText(t("Total ", "মোট ") + totalText, style = label(14, Color.White, FontWeight.SemiBold))
                }
            }
        }
        if (canDone && ArPrefs.doneTop && !review && !ArFull.on) Box(
            Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 12.dp).clip(RoundedCornerShape(22.dp)).background(amber).clickable { doFinish() }
                .padding(horizontal = 18.dp, vertical = 11.dp),
        ) { BasicText("✓ " + t("Done", "শেষ"), style = label(15, GColors.Ink, FontWeight.Bold)) }

        if (!review && !ArFull.on) ArControls(
            style = ArPrefs.style, doneAtTop = ArPrefs.doneTop, canDone = canDone, ready = ready, bubble = bubble, warn = warn,
            total = totalText, live = liveShort,
            onUndo = { model.commands.add(ArModel.UNDO) }, onPin = { model.commands.add(ArModel.PIN) }, onDone = { doFinish() },
            onClear = { model.commands.add(ArModel.CLEAR) },
        )

        // The slim bar at the bottom: the three kinds of measuring, the unit (opens the list), and at the right the full-screen button
        if (!review && !ArFull.on) Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().onSizeChanged { barH = it.height.toFloat() }.background(Color(0xFF0B0B0B)).padding(vertical = 8.dp, horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                listOf(ArKind.LENGTH to t("Length", "দৈর্ঘ্য"), ArKind.AREA to t("Area", "ক্ষেত্রফল"), ArKind.HEIGHT to t("Height", "উচ্চতা")).forEach { (k, name) ->
                    Box(
                        Modifier.padding(horizontal = 2.dp).clip(RoundedCornerShape(14.dp)).background(if (kind == k) Color(0x29FFFFFF) else Color.Transparent)
                            .clickable { kind = k }.padding(horizontal = 11.dp, vertical = 9.dp),
                    ) { BasicText(name, style = label(13, if (kind == k) Color.White else Color(0x80FFFFFF), FontWeight.SemiBold)) }
                }
                Box(
                    Modifier.padding(horizontal = 2.dp).clip(RoundedCornerShape(14.dp)).background(Color(0x1FFFFFFF)).clickable { unitMenu = true }
                        .padding(horizontal = 11.dp, vertical = 9.dp),
                ) { BasicText(MeasureMath.UNITS[unit].first + " ▾", style = label(13, Color.White, FontWeight.SemiBold)) }
            }
            // Full screen: everything goes except the ring, the pins and the round button; this one sits low at the right, under the thumb
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(Color(0x33FFFFFF)).clickable { ArFull.on = true; sliderOn = false },
                contentAlignment = Alignment.Center,
            ) { BasicText("⛶", style = label(20, Color.White, FontWeight.Medium)) }
        }

        // After Done: the shutter for the one overview picture, and the "walk along the line" view
        if (review && frozenRaw == null) {
            val walkPts = if (kind == ArKind.HEIGHT) pins.take(2) else chain
            val along = if (walk && hit != null && walkPts.size >= 2) ArMath.along(walkPts, closed, hit) else null
            val reviewText = noteText ?: if (!walk) t("Step back so the whole line is in view. If a pin moved, drag it to the right spot. Then tap the shutter.", "পিছিয়ে যান যাতে পুরো লাইন দেখা যায়। কোনো পিন সরে গেলে টেনে ঠিক জায়গায় বসান। তারপর শাটার চাপুন।")
                else if (along != null) t("From start ", "শুরু থেকে ") + lengthText(along.travelled, unit) + t(" · left ", " · বাকি ") + lengthText(along.total - along.travelled, unit)
                else t("Move the ring onto the line.", "রিংটি লাইনের ওপর আনুন।")
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.clip(RoundedCornerShape(20.dp)).background(if (noteText != null) Color(0xE6B3261E) else Color(0xB31E1E1E)).padding(horizontal = 16.dp, vertical = 9.dp)) {
                    BasicText(reviewText, style = label(15, Color.White, FontWeight.SemiBold))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    RefChip("‹ " + t("Measure", "মাপুন"), false) { review = false; model.overview = null }
                    Box(
                        Modifier.size(76.dp).clip(CircleShape).background(Color.White).clickable { model.commands.add(ArModel.SHOT) }.padding(6.dp),
                        contentAlignment = Alignment.Center,
                    ) { Box(Modifier.fillMaxSize().clip(CircleShape).background(Color(0xFFE8E8E8)).border(2.dp, Color(0xFF9E9E9E), CircleShape)) }
                    RefChip(t("Walk along", "লাইনে হাঁটুন"), walk) { walk = !walk }
                }
                RefChip(t("Result without a new photo", "নতুন ছবি ছাড়া ফলাফল"), false) { showResult(false) }
            }
        }

        // Calibration with a ruler: pin two marks, then say what the ruler shows
        if (calMode && !sheet && !calDialog) Box(Modifier.fillMaxSize()) {
            Column(
                Modifier.align(Alignment.TopCenter).padding(top = 64.dp, start = 12.dp, end = 12.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xCC000000)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BasicText(
                    when {
                        rawPins.isEmpty() -> t("Calibration: pin the start on a mark of the ruler", "ক্যালিব্রেশন: স্কেলের একটা দাগে স্টার্ট পিন দিন")
                        rawPins.size == 1 -> t("Now pin the end on a mark at least 20 cm away", "এবার কমপক্ষে ২০ সেমি দূরের দাগে এন্ড পিন দিন")
                        else -> t("Press Check to say what the ruler shows", "Check চেপে স্কেলে কত দেখাচ্ছে বলুন")
                    },
                    style = label(14, Color.White, FontWeight.SemiBold),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RefButton(t("Check", "Check"), { calDialog = true }, enabled = rawPins.size >= 2)
                    RefButton(t("Cancel", "বাতিল"), { calMode = false; model.commands.add(ArModel.CLEAR) }, filled = false)
                }
            }
        }
        if (calMode && calDialog && rawPins.size >= 2) {
            val d = MeasureMath.distance3(rawPins[0], rawPins[1])
            val names = listOf("mm", "cm", "in")
            if (calUnit < 0) calUnit = names.indexOf(MeasureMath.UNITS[unit].first).let { if (it < 0) 0 else it }
            val shownUnit = MeasureMath.unitIndex(names[calUnit])
            Column(
                Modifier.fillMaxSize().background(Color(0xFF0E0E10)).padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BasicText(t("What does your ruler show?", "আপনার স্কেলে কত দেখাচ্ছে?"), style = label(20, Color.White, FontWeight.Bold))
                BasicText(t("The app shows", "অ্যাপ দেখাচ্ছে") + "  " + lengthText(d * scale, shownUnit), style = label(26, Color(0xFFFFC107), FontWeight.Bold))
                if (d < 0.10) BasicText(t("The span is under 10 cm. A longer span (20 cm or more) gives a better result.", "দূরত্ব ১০ সেমির কম। লম্বা দূরত্ব (২০ সেমি বা বেশি) নিলে ফল ভালো হয়।"), style = label(13, Color(0xFFFFB74D)))
                else if (d < 0.20) BasicText(t("A longer span (20 cm or more) would give a better result.", "লম্বা দূরত্ব (২০ সেমি বা বেশি) নিলে ফল আরও ভালো হয়।"), style = label(13, Color(0xFFBBBBBB)))
                RefButton(t("✓ Same as my ruler", "✓ স্কেলের সাথে মিলেছে"), {
                    scale = ArCalib.addCheck(context, scale)
                    Toast.makeText(context, t("Kept. Factor ×", "রাখা হলো। গুণক ×") + "%.3f".format(scale), Toast.LENGTH_SHORT).show()
                    calMode = false; calDialog = false; model.commands.add(ArModel.CLEAR)
                })
                BasicText(t("Or my ruler shows a different value:", "অথবা আমার স্কেলে অন্য মান আছে:"), style = label(13, Color(0xFFBBBBBB), FontWeight.Medium))
                RefField(calKnown, { calKnown = it.take(10) }, t("Value on the ruler", "স্কেলের মান"), keyboard = KeyboardType.Decimal)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    names.forEachIndexed { i, n -> RefChip(n, calUnit == i) { calUnit = i } }
                }
                RefButton(t("Save this value", "এই মান সেভ করুন"), {
                    val v = calKnown.trim().replace(',', '.').toDoubleOrNull()
                    val mm = if (v != null) CalibMath.toMm(v, names[calUnit]) else null
                    val f = if (mm != null) ArMath.calibrationFactor(mm / 1000.0, d) else null
                    if (f == null) {
                        Toast.makeText(context, t("That value looks wrong for these pins (the factor must be between 0.5 and 2).", "এই পিনের জন্য মানটা ঠিক মনে হচ্ছে না (গুণক ০.৫ থেকে ২ এর মধ্যে হতে হবে)।"), Toast.LENGTH_LONG).show()
                    } else {
                        scale = ArCalib.addCheck(context, f)
                        Toast.makeText(context, t("Saved. Factor ×", "সেভ হলো। গুণক ×") + "%.3f".format(scale), Toast.LENGTH_SHORT).show()
                        calMode = false; calDialog = false; model.commands.add(ArModel.CLEAR)
                    }
                })
                RefButton(t("Back to the pins", "পিনে ফিরুন"), { calDialog = false }, filled = false)
            }
        }

        // Settings sheet: the options with a live picture, calibration, and clear
        if (sheet) Column(
            Modifier.fillMaxSize().background(Color(0xFF0E0E10)).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                BasicText(t("Measure settings", "মাপের সেটিংস"), style = label(20, Color.White, FontWeight.Bold))
                RefChip("✕ " + t("Close", "বন্ধ"), false) { sheet = false }
            }
            ArSettingsPanel()
            RefChip(
                t("Calibration", "ক্যালিব্রেশন") + "  ×" + "%.3f".format(scale) + (if (ArCalib.samples(context).isNotEmpty()) "  (" + ArCalib.samples(context).size + ")" else ""),
                calib,
            ) { calib = !calib }
            if (calib) {
                Column(Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0x33FFFFFF)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BasicText(
                        t("Use this once, or when a reading looks wrong. Pin two marks of a ruler; the phone keeps the ratio. Without it the normal reading (×1) is used.",
                            "প্রথমবার, অথবা মাপ ভুল মনে হলে এটা করুন। স্কেলের দুই দাগে পিন দিন; ফোন অনুপাতটা মনে রাখবে। না করলে সাধারণ মাপ (×১) চলবে।"),
                        style = label(12, Color(0xFFEEEEEE)),
                    )
                    HowToCard(howCalCamera())
                    RefButton(t("Start calibration", "ক্যালিব্রেশন শুরু"), {
                        calMode = true; calDialog = false; calib = false; sheet = false; model.commands.add(ArModel.CLEAR)
                    })
                    RefButton(t("Reset to ×1", "রিসেট ×১"), { ArCalib.resetCamera(context); scale = 1.0 }, filled = false)
                }
            }
            RefButton(t("Clear all pins", "সব পিন মুছুন"), { model.commands.add(ArModel.CLEAR); sheet = false }, filled = false)
            BasicText(
                t("Also in Account > Settings > Measure. Camera measuring is usually within a few percent: use a flat, well-lit, textured surface, stay 40 cm or more away, move slowly.",
                    "অ্যাকাউন্ট > সেটিংস > মাপ-এও পাবেন। ক্যামেরা-মাপ সাধারণত কয়েক শতাংশের মধ্যে ঠিক থাকে: সমতল, আলোকিত, নকশাওয়ালা তল নিন, ৪০ সেমি বা বেশি দূরে থাকুন, আস্তে নাড়ুন।"),
                style = label(11, Color(0xFFBBBBBB)),
            )
        }

        // After Done: a still result, fully opaque. The measurement is drawn on the picture taken while measuring.
        val fraw = frozenRaw
        if (fraw != null && fraw.size >= 2) {
            val fch = fraw.map { ArMath.scaled(it, scale) }
            val fclosed = kind == ArKind.AREA && fch.size >= 3
            val sides = ArrayList<Double>()
            if (kind == ArKind.HEIGHT) sides.add(MeasureMath.verticalDelta(fch[0], fch[1]))
            else {
                for (i in 1 until fch.size) sides.add(MeasureMath.distance3(fch[i - 1], fch[i]))
                if (fclosed) sides.add(MeasureMath.distance3(fch.last(), fch.first()))
            }
            val sum = if (kind == ArKind.HEIGHT) sides[0] else MeasureMath.pathLength(fch, fclosed)
            val area = if (fclosed) MeasureMath.polygonArea3(fch) else 0.0
            val headline = when {
                kind == ArKind.HEIGHT -> lengthText(sum, unit)
                fclosed -> areaText(area, unit)
                else -> lengthText(sum, unit)
            }
            val headTitle = when {
                kind == ArKind.HEIGHT -> t("Height", "উচ্চতা")
                fclosed -> t("Area", "ক্ষেত্রফল")
                else -> t("Total length", "মোট দৈর্ঘ্য")
            }
            // A side that climbs gets its height difference and slope written after its length (drawing, SVG, DXF, PDF)
            val sideTexts = sides.mapIndexed { i, len ->
                var text = lengthText(len, unit)
                if (kind != ArKind.HEIGHT) {
                    val a = fch[i]
                    val b = if (i + 1 < fch.size) fch[i + 1] else fch.first()
                    val rise = com.lantechbd.onemate.engine.TiltMath.riseOfSide(a, b)
                    if (kotlin.math.abs(rise) >= 0.005) {
                        text += "  Δh " + (if (rise > 0) "+" else "−") + lengthText(kotlin.math.abs(rise), unit) + " · " + String.format(java.util.Locale.US, "%.1f", com.lantechbd.onemate.engine.TiltMath.slopeOfSide(a, b)) + "°"
                    }
                }
                text
            }
            val shownRaw = if (kind == ArKind.HEIGHT) fraw.take(2) else fraw
            val vis = frozenPhotos.map { ArPhotoKit.visibleCount(it, shownRaw) }
            val auto = ArMath.bestPhoto(vis)
            val idx = if (shotIndex in frozenPhotos.indices) shotIndex else auto
            val annotated = remember(idx, fraw, unit, scale, kind, frozenPhotos) {
                if (idx < 0) null else ArPhotoKit.annotate(frozenPhotos[idx], shownRaw, sideTexts, fclosed, "$headTitle: $headline")
            }
            // The crop frame opens over the picture without the total bar; the bar is drawn after the cut
            var cropOpen by remember { mutableStateOf(false) }
            if (cropOpen && idx >= 0) {
                val photo = frozenPhotos[idx]
                val flatPic = remember(idx, fraw, kind, frozenPhotos) { ArPhotoKit.annotate(photo, shownRaw, sideTexts, fclosed, "", bar = false) }
                val cropAuto = remember(idx, fraw, kind, frozenPhotos) { ArPhotoKit.autoCrop(photo, shownRaw) }
                ArCropDialog(
                    flatPic, cropAuto, cropAuto,
                    onSave = { frame ->
                        cropOpen = false
                        ArPhotoKit.save(context, ArPhotoKit.annotate(photo, shownRaw, sideTexts, fclosed, "$headTitle: $headline", crop = frame))
                    },
                    onCancel = { cropOpen = false },
                )
            }
            val flat = fch.map { it[0] to it[2] }
            val scene = remember(fch.size, unit, sum, kind) {
                if (kind == ArKind.HEIGHT) null
                else MoreScenes.track(flat, true, MeasureMath.UNITS[unit].first, 1000.0 / MeasureMath.UNITS[unit].second)?.let { Scene(904.0, 420.0, 0, it) }
            }
            Column(
                Modifier.fillMaxSize().background(Color(0xFF0E0E10)).padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BasicText(headTitle, style = label(14, Color(0xFFDDDDDD)))
                BasicText(headline, style = label(36, Color.White, FontWeight.Bold))
                if (kind != ArKind.AREA) BasicText("= " + arAlt(sum, unit), style = label(14, Color(0xFFDDDDDD)))
                if (fclosed) BasicText(t("Perimeter ", "পরিসীমা ") + lengthText(sum, unit), style = label(14, Color(0xFFDDDDDD)))
                if (annotated != null) {
                    Image(
                        bitmap = annotated.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).clip(RoundedCornerShape(14.dp)),
                    )
                    if (frozenPhotos.size > 1) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        frozenPhotos.forEachIndexed { i, ph ->
                            Image(
                                bitmap = ph.bitmap.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop,
                                modifier = Modifier.size(width = 56.dp, height = 84.dp).clip(RoundedCornerShape(10.dp))
                                    .border(if (i == idx) 3.dp else 0.dp, amber, RoundedCornerShape(10.dp)).clickable { shotIndex = i },
                            )
                        }
                    }
                }
                val slopes = ArrayList<Double>()
                if (kind != ArKind.HEIGHT) {
                    for (i in 1 until fch.size) slopes.add(ArMath.slopeDeg(fch[i - 1], fch[i]))
                    if (fclosed) slopes.add(ArMath.slopeDeg(fch.last(), fch.first()))
                }
                if (kind != ArKind.HEIGHT) sideTexts.forEachIndexed { i, tx ->
                    BasicText(t("Side ", "বাহু ") + (i + 1) + ": " + tx + "  ·  " + arSlopeText(slopes.getOrElse(i) { 0.0 }), style = label(14, Color(0xFFDDDDDD)))
                }
                // The shape of the line: height lean, corners, straight or bent
                if (kind == ArKind.HEIGHT) {
                    val lean = 90.0 - Math.abs(ArMath.slopeDeg(fch[0], fch[1]))
                    BasicText(t("Lean from vertical: ", "খাড়া থেকে হেলান: ") + arDeg(lean), style = label(14, Color(0xFFDDDDDD)))
                } else if (fch.size >= 3) {
                    for (i in 1 until fch.size - 1) BasicText(t("Corner at pin ", "কোণ, পিন ") + (i + 1) + ": " + arDeg(ArMath.cornerDeg(fch[i - 1], fch[i], fch[i + 1])), style = label(14, Color(0xFFDDDDDD)))
                    if (fclosed) {
                        BasicText(t("Corner at pin 1: ", "কোণ, পিন ১: ") + arDeg(ArMath.cornerDeg(fch.last(), fch.first(), fch[1])), style = label(14, Color(0xFFDDDDDD)))
                        BasicText(t("Corner at pin ", "কোণ, পিন ") + fch.size + ": " + arDeg(ArMath.cornerDeg(fch[fch.size - 2], fch.last(), fch.first())), style = label(14, Color(0xFFDDDDDD)))
                    } else {
                        val dev = ArMath.maxDeviation(fch)
                        BasicText(
                            if (dev < maxOf(0.005, sum * 0.005)) t("Straight line", "সোজা লাইন") else t("Bent: up to ", "বাঁকা: সোজা লাইন থেকে সর্বোচ্চ ") + lengthText(dev, unit) + t(" off the straight line", " সরে"),
                            style = label(14, Color(0xFFDDDDDD)),
                        )
                    }
                }
                // How the phone was held at each pin; a big difference between the first and the last pin is a warning
                if (ArPrefs.showTilt && frozenAngles.size >= 2) {
                    BasicText(t("Phone angle at each pin", "প্রতি পিনে ফোনের কোণ"), style = label(14, Color.White, FontWeight.SemiBold))
                    frozenAngles.forEachIndexed { i, a -> BasicText(t("Pin ", "পিন ") + (i + 1) + ": " + arPitchText(a[0]) + "  ·  " + t("roll ", "পাশে ") + Math.round(a[1]) + "°", style = label(14, Color(0xFFDDDDDD))) }
                    val spread = ArMath.angleSpread(frozenAngles.first(), frozenAngles.last())
                    if (spread > 15.0) BasicText(
                        t("The phone was held very differently at the first and the last pin (", "প্রথম ও শেষ পিনে ফোন অনেক আলাদাভাবে ধরা ছিল (") + Math.round(spread) + t("° apart). The measure may be less exact.", "° তফাত)। মাপ কম নির্ভুল হতে পারে।"),
                        style = label(14, Color(0xFFFFB74D), FontWeight.SemiBold),
                    )
                }
                if (scene != null) WalkTrack(scene)
                ArUnits(unit, { unitMenu = true }) { unit = it }
                if (annotated != null) RefButton(t("Save HD picture", "HD ছবি রাখুন"), { if (ArPrefs.cropAsk) cropOpen = true else ArPhotoKit.save(context, annotated) })
                // The drawing in real size (millimetres): plan view of the pins, or a vertical line for a height
                val plan: List<DoubleArray> = if (kind == ArKind.HEIGHT) listOf(doubleArrayOf(0.0, 0.0), doubleArrayOf(0.0, sum))
                    else fch.map { doubleArrayOf(it[0], -it[2]) }
                val drawTitle = "$headTitle: $headline"
                // Screen-coordinate plan (y down) for the PDF, SVG and pictures; the CAD file wants y up
                val screenPlan = plan.map { doubleArrayOf(it[0], -it[1]) }
                BasicText(t("Save the drawing (real size)", "ড্রয়িং রাখুন (আসল মাপে)"), style = label(14, Color(0xFFDDDDDD)))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RefChip("PDF", false) { ArDrawingKit.saveBytes(context, "pdf", "application/pdf", ArDrawingKit.pdf(screenPlan, fclosed, sideTexts, drawTitle)) }
                    RefChip("SVG", false) { ArDrawingKit.save(context, "svg", "image/svg+xml", ArExport.svg(screenPlan, fclosed, sideTexts, drawTitle)) }
                    RefChip("DXF", false) { ArDrawingKit.save(context, "dxf", "application/dxf", ArExport.dxf(plan, fclosed, sideTexts, drawTitle)) }
                    RefChip("PNG", false) { ArDrawingKit.saveBytes(context, "png", "image/png", ArDrawingKit.picture(screenPlan, fclosed, sideTexts, drawTitle, false)) }
                    RefChip("JPG", false) { ArDrawingKit.saveBytes(context, "jpg", "image/jpeg", ArDrawingKit.picture(screenPlan, fclosed, sideTexts, drawTitle, true)) }
                }
                RefButton(t("Use in the calculator", "ক্যালকুলেটরে নিন"), {
                    onUse(arNum(if (fclosed) area * 1_000_000.0 / (MeasureMath.UNITS[unit].second * MeasureMath.UNITS[unit].second) else MeasureMath.inUnit(sum * 1000.0, unit), unit))
                }, filled = annotated == null)
                RefButton(t("Back to measuring", "মাপায় ফিরুন"), { frozenRaw = null; review = false; model.overview = null }, filled = false)
                RefButton(t("New measurement", "নতুন মাপ"), { model.commands.add(ArModel.CLEAR); frozenRaw = null; review = false; model.overview = null; model.zoom = 1f }, filled = false)
            }
        }
        // The list of all units: a tap on the unit chip opens it, a tap on a unit chooses it
        if (unitMenu) Box(Modifier.fillMaxSize().background(Color(0x66000000)).clickable { unitMenu = false }) {
            Column(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 60.dp).width(230.dp).heightIn(max = 380.dp).clip(RoundedCornerShape(16.dp))
                    .background(Color(0xF2101012)).verticalScroll(rememberScrollState()).padding(6.dp),
            ) {
                arUnitOrder().forEach { name ->
                    val chosen = MeasureMath.UNITS[unit].first == name
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (chosen) amber else Color.Transparent)
                            .clickable { unit = MeasureMath.unitIndex(name); ArPrefs.unitName = name; ArPrefs.save(context); unitMenu = false }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                    ) { BasicText(name, style = label(15, if (chosen) GColors.Ink else Color.White, FontWeight.SemiBold)) }
                }
            }
        }
    }
}


/** One step button of the camera zoom panel: a 44dp touch target, filled amber when it is the current zoom. */
@Composable
private fun ZoomStepBtn(text: String, active: Boolean, onTap: () -> Unit) {
    Box(
        Modifier.defaultMinSize(minWidth = 44.dp).height(44.dp).clip(CircleShape)
            .background(if (active) Color(0xE6FFB300) else Color.Transparent).clickable { onTap() }.padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) { BasicText(text, style = label(15, if (active) GColors.Ink else Color.White, FontWeight.Bold)) }
}

/** True when this phone cannot run ARCore, so the Measure tool starts on the Photo tab. */
internal fun arUnsupported(context: Context): Boolean {
    val availability = try { com.google.ar.core.ArCoreApk.getInstance().checkAvailability(context) } catch (ex: Exception) { null }
    return availability != null && availability.isUnsupported
}
