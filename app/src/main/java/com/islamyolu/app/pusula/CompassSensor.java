package com.islamyolu.app.pusula;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.function.IntSupplier;

/**
 * Pusula sensörü. Jiroskop destekli birleşik sensör varsa onu (titremesiz ve hızlı), yoksa
 * jiroskopsuz olanı, o da yoksa ivmeölçer + manyetometreyi kullanır.
 */
final class CompassSensor implements SensorEventListener {

    interface Listener {
        /** Ekranın üst kenarının manyetik kuzeye göre yönü */
        void onHeading(double magneticHeading);

        void onAccuracy(@NonNull Accuracy accuracy);
    }

    enum Accuracy {LOW, MEDIUM, HIGH}

    /** İvmeölçer + manyetometre yedeğinde titremeyi alan süzgecin zaman sabiti */
    private static final double FILTER_SECONDS = 0.2;

    private final SensorManager manager;
    @Nullable
    private final Sensor magnetometer;
    @Nullable
    private final Sensor accelerometer;
    @Nullable
    private final Sensor rotationSensor;
    private final IntSupplier displayRotation;
    private final Listener listener;

    private final float[] matrix = new float[9];
    private final float[] gravity = new float[3];
    private final float[] magnetic = new float[3];
    private long gravityTime;
    private long magneticTime;

    CompassSensor(@NonNull Context context, @NonNull IntSupplier displayRotation, @NonNull Listener listener) {
        this.manager = (SensorManager) context.getApplicationContext().getSystemService(Context.SENSOR_SERVICE);
        this.displayRotation = displayRotation;
        this.listener = listener;
        magnetometer = manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        accelerometer = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        Sensor fused = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        rotationSensor = fused != null ? fused
                : manager.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR);
    }

    /** Manyetometresiz cihazda kuzey bulunamaz. */
    boolean isAvailable() {
        return magnetometer != null && (rotationSensor != null || accelerometer != null);
    }

    void start() {
        if (!isAvailable()) {
            return;
        }
        gravityTime = 0;
        magneticTime = 0;
        if (rotationSensor != null) {
            manager.registerListener(this, rotationSensor, SensorManager.SENSOR_DELAY_GAME);
            // Yalnızca güvenilirlik bilgisi için
            manager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_NORMAL);
        } else {
            manager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME);
            manager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    void stop() {
        manager.unregisterListener(this);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (rotationSensor != null) {
            if (event.sensor.getType() == rotationSensor.getType()) {
                SensorManager.getRotationMatrixFromVector(matrix, event.values);
                publish();
            }
            return;
        }
        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            filter(gravity, event.values, gravityTime, event.timestamp);
            gravityTime = event.timestamp;
        } else {
            filter(magnetic, event.values, magneticTime, event.timestamp);
            magneticTime = event.timestamp;
        }
        if (gravityTime != 0 && magneticTime != 0
                && SensorManager.getRotationMatrix(matrix, null, gravity, magnetic)) {
            publish();
        }
    }

    private void publish() {
        listener.onHeading(QiblaMath.heading(matrix, displayRotation.getAsInt()));
    }

    private static void filter(float[] state, float[] input, long previousNanos, long nowNanos) {
        double seconds = (nowNanos - previousNanos) / 1e9;
        float weight = previousNanos == 0 ? 1f : (float) (1 - Math.exp(-seconds / FILTER_SECONDS));
        for (int i = 0; i < state.length; i++) {
            state[i] += weight * (input[i] - state[i]);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        if (sensor.getType() != Sensor.TYPE_MAGNETIC_FIELD) {
            return;
        }
        if (accuracy == SensorManager.SENSOR_STATUS_ACCURACY_HIGH) {
            listener.onAccuracy(Accuracy.HIGH);
        } else if (accuracy == SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM) {
            listener.onAccuracy(Accuracy.MEDIUM);
        } else {
            listener.onAccuracy(Accuracy.LOW);
        }
    }
}
