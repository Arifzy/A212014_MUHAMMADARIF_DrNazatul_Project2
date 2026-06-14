package com.example.a212014_muhammadarif_drnazatul_project2.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

class StepSensorManager(context: Context, private val onStepCountChanged: (Int) -> Unit) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private var initialSteps = -1

    fun start() {
        stepSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_STEP_COUNTER) {
            val totalStepsSinceBoot = event.values[0].toInt()
            if (initialSteps == -1) {
                initialSteps = totalStepsSinceBoot
            }
            val stepsTakenSinceStart = totalStepsSinceBoot - initialSteps
            if (stepsTakenSinceStart > 0) {
                onStepCountChanged(stepsTakenSinceStart)
                // Reset initial steps to 0-base for the next update if we want to report increments
                // But usually we just report total session steps or delta.
                // Let's just report delta and reset.
                initialSteps = totalStepsSinceBoot
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
