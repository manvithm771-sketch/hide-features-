package com.hidefeatures.android.accessibility
import android.accessibilityservice.AccessibilityService
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.hidefeatures.android.recognition.*
import java.util.ArrayDeque
import java.util.Locale
class HideFeaturesAccessibilityService:AccessibilityService() {
 private var lastProcessedAt=0L
 private var overlays:NavigationOverlayController?=null
 override fun onServiceConnected(){super.onServiceConnected();overlays=NavigationOverlayController(this)}
 override fun onAccessibilityEvent(event:AccessibilityEvent?) {
  if(event==null)return
  val pkg=event.packageName?.toString()
  if(pkg!=IG&&pkg!=YT){overlays?.clear();return}
  if(!pref(PREF_CONSENT)){overlays?.clear();return}
  val now=SystemClock.elapsedRealtime();if(now-lastProcessedAt<250)return;lastProcessedAt=now
  val root=rootInActiveWindow
  if(root==null||root.packageName?.toString()!=pkg){root?.recycle();overlays?.clear();return}
  val signals=mutableListOf<NodeSignal>();var visited=0
  try {
   val q=ArrayDeque<Pair<AccessibilityNodeInfo,Int>>();q.add(root to 0)
   while(q.isNotEmpty()&&visited<350){
    val (node,depth)=q.removeFirst();visited++
    try {
     collect(node,pkg)?.let{signals.add(it)}
     if(depth<18)for(i in 0 until node.childCount)node.getChild(i)?.let{q.add(it to depth+1)}
    }catch(_:Exception){}finally{try{node.recycle()}catch(_:Exception){}}
   }
  } finally {
   val report=FeatureRecognitionEngine.recognize(signals,visited)
   log(pkg,event.eventType,report)
   if(pref(PREF_SUPPRESSION))overlays?.show(report.candidates) else overlays?.clear()
  }
 }
 private fun collect(n:AccessibilityNodeInfo,pkg:String):NodeSignal? {
  val id=n.viewIdResourceName.orEmpty().lowercase(Locale.ROOT)
  val t=n.text?.toString()?.trim()?.lowercase(Locale.ROOT).orEmpty()
  val d=n.contentDescription?.toString()?.trim()?.lowercase(Locale.ROOT).orEmpty()
  val parent=try{n.parent}catch(_:Exception){null}
  val click=n.isClickable||(parent?.isClickable==true);val b=Rect()
  try{if(click&&parent?.isClickable==true)parent.getBoundsInScreen(b)else n.getBoundsInScreen(b)}catch(_:Exception){n.getBoundsInScreen(b)}finally{try{parent?.recycle()}catch(_:Exception){}}
  val feature=when(pkg){
   IG->when{ id.contains("reel")||t=="reels"||d=="reels"->TargetFeature.INSTAGRAM_REELS_TAB;id.contains("explore")||t=="explore"||d=="explore"->TargetFeature.INSTAGRAM_EXPLORE_TAB;else->null}
   YT->if(id.contains("short")||t=="shorts"||d=="shorts")TargetFeature.YOUTUBE_SHORTS_TAB else null
   else->null
  }?:return null
  val hasId=when(feature){TargetFeature.INSTAGRAM_REELS_TAB->id.contains("reel");TargetFeature.INSTAGRAM_EXPLORE_TAB->id.contains("explore");TargetFeature.YOUTUBE_SHORTS_TAB->id.contains("short")}
  val label=when(feature){TargetFeature.INSTAGRAM_REELS_TAB->"reels";TargetFeature.INSTAGRAM_EXPLORE_TAB->"explore";TargetFeature.YOUTUBE_SHORTS_TAB->"shorts"}
  return NodeSignal(feature,hasId,t==label||d==label,click,b.centerY()>=resources.displayMetrics.heightPixels*0.78,b.left,b.top,b.right,b.bottom)
 }
 private fun pref(key:String)=getSharedPreferences(PREFS,MODE_PRIVATE).getBoolean(key,false)
 private fun log(pkg:String,event:Int,r:RecognitionReport){
  val version=try{@Suppress("DEPRECATION") packageManager.getPackageInfo(pkg,0).versionName?:"unknown"}catch(_:PackageManager.NameNotFoundException){"unknown"}
  val summary=if(r.candidates.isEmpty())"none" else r.candidates.joinToString(", "){it.feature.diagnosticId+" ("+String.format(Locale.US,"%.2f",it.confidence)+")"}
  getSharedPreferences(DIAG,MODE_PRIVATE).edit().putString("package",pkg).putString("version",version).putInt("event_type",event).putInt("node_count",r.visitedNodeCount).putString("candidates",summary).putLong("updated_at",System.currentTimeMillis()).apply()
  Log.d("HideFeaturesRecognition","package="+pkg+" version="+version+" event="+event+" nodes="+r.visitedNodeCount+" candidates="+summary)
 }
 override fun onInterrupt(){overlays?.clear()}
 override fun onDestroy(){overlays?.clear();super.onDestroy()}
 companion object {
  private const val IG="com.instagram.android";private const val YT="com.google.android.youtube"
  private const val PREFS="hide_features_privacy";private const val DIAG="hide_features_diagnostics"
  private const val PREF_CONSENT="accessibility_consent";private const val PREF_SUPPRESSION="navigation_suppression_enabled"
 }
}
