package com.hidefeatures.android.accessibility
import android.accessibilityservice.AccessibilityService
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import com.hidefeatures.android.recognition.RecognitionCandidate
internal class NavigationOverlayController(private val service:AccessibilityService) {
 private val wm=service.getSystemService(AccessibilityService.WINDOW_SERVICE) as WindowManager
 private val views=mutableMapOf<String,View>()
 fun show(candidates:List<RecognitionCandidate>) {
  val valid=candidates.filter{it.confidence>=0.80&&it.right>it.left&&it.bottom>it.top}
  val keys=valid.map{it.feature.diagnosticId}.toSet()
  (views.keys-keys).toList().forEach(::remove)
  valid.forEach { c ->
   val key=c.feature.diagnosticId
   val v=views[key]
   if(v==null) {
    val cover=View(service).apply {
     setBackgroundColor(surfaceColor());isClickable=true;isFocusable=false
     contentDescription="Hidden navigation feature"
     setOnTouchListener{_,_->true}
    }
    val p=WindowManager.LayoutParams(c.right-c.left,c.bottom-c.top,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
     WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.OPAQUE).apply {
      gravity=Gravity.TOP or Gravity.START;x=c.left;y=c.top;title="Hide Features navigation cover"
     }
    try{wm.addView(cover,p);views[key]=cover}catch(_:Exception){}
   } else {
    val p=v.layoutParams as? WindowManager.LayoutParams?:return@forEach
    p.width=c.right-c.left;p.height=c.bottom-c.top;p.x=c.left;p.y=c.top
    try{wm.updateViewLayout(v,p)}catch(_:Exception){remove(key)}
   }
  }
 }
 fun clear(){views.keys.toList().forEach(::remove)}
 private fun remove(key:String){val v=views.remove(key)?:return;try{wm.removeView(v)}catch(_:Exception){}}
 private fun surfaceColor():Int {
  val night=service.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
  return if(night==Configuration.UI_MODE_NIGHT_YES) Color.rgb(15,15,15) else Color.WHITE
 }
}
