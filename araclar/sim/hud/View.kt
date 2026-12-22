package android.view

import android.content.Context
import android.graphics.Canvas

class MotionEvent(val actionMasked: Int, val actionIndex: Int, private val xs: Float, private val ys: Float, private val id: Int = 0) {
    val pointerCount get() = 1
    fun getPointerId(i: Int) = id
    fun getX(i: Int) = xs
    fun getY(i: Int) = ys
    companion object {
        const val ACTION_DOWN = 0; const val ACTION_UP = 1; const val ACTION_MOVE = 2; const val ACTION_CANCEL = 3
        const val ACTION_POINTER_DOWN = 5; const val ACTION_POINTER_UP = 6
    }
}
open class View(val ctx: Context) {
    protected open fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {}
    open fun onTouchEvent(e: MotionEvent) = false
    protected open fun onDraw(c: Canvas) {}
    fun postInvalidateOnAnimation() {}
    fun size(w: Int, h: Int) = onSizeChanged(w, h, 0, 0)
    fun paint(c: Canvas) = onDraw(c)
}
