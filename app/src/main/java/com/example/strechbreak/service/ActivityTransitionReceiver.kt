package com.example.strechbreak.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.strechbreak.StrechBreakApp
import com.example.strechbreak.domain.model.MotionState
import com.google.android.gms.location.ActivityTransition
import com.google.android.gms.location.ActivityTransitionResult
import com.google.android.gms.location.DetectedActivity

class ActivityTransitionReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_PROCESS_TRANSITIONS =
            "com.example.strechbreak.action.PROCESS_ACTIVITY_TRANSITIONS"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null || !ActivityTransitionResult.hasResult(intent)) return

        val result = ActivityTransitionResult.extractResult(intent) ?: return
        val holder = (context.applicationContext as? StrechBreakApp)
            ?.container
            ?.monitorStateHolder
            ?: return

        for (event in result.transitionEvents) {
            if (event.transitionType == ActivityTransition.ACTIVITY_TRANSITION_ENTER) {
                val motion = when (event.activityType) {
                    DetectedActivity.IN_VEHICLE -> MotionState.IN_VEHICLE
                    DetectedActivity.WALKING,
                    DetectedActivity.RUNNING,
                    DetectedActivity.ON_BICYCLE -> MotionState.MOVING
                    DetectedActivity.STILL -> MotionState.STILL
                    else -> null
                }
                if (motion != null) {
                    holder.updateMotionState(motion)
                }
            }
        }
    }
}
