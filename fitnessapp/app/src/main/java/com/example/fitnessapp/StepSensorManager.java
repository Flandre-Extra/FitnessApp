package com.example.fitnessapp;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.util.Log;

public class StepSensorManager implements SensorEventListener {
    private static final String TAG = "StepSensorManager";

    private SensorManager sensorManager;
    private Sensor stepCounterSensor;
    private Sensor stepDetectorSensor;
    private int stepCount = 0;
    private int lastCounterValue = -1;
    private int detectorOffset = 0;
    private OnStepChangeListener listener;
    private Context context;
    private boolean isListening = false;

    public interface OnStepChangeListener {
        void onStepChange(int steps);
    }

    public StepSensorManager(Context context) {
        this.context = context;
        this.sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);

        // 尝试获取计步传感器
        this.stepCounterSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
        this.stepDetectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR);

        Log.d(TAG, "========== 传感器初始化 ==========");
        if (stepCounterSensor != null) {
            Log.d(TAG, "✅ 找到 STEP_COUNTER 传感器: " + stepCounterSensor.getName());
            Log.d(TAG, "   - 厂商: " + stepCounterSensor.getVendor());
            Log.d(TAG, "   - 精度: " + stepCounterSensor.getPower());
        } else {
            Log.w(TAG, "❌ 未找到 STEP_COUNTER 传感器");
        }

        if (stepDetectorSensor != null) {
            Log.d(TAG, "✅ 找到 STEP_DETECTOR 传感器: " + stepDetectorSensor.getName());
            Log.d(TAG, "   - 厂商: " + stepDetectorSensor.getVendor());
        } else {
            Log.w(TAG, "❌ 未找到 STEP_DETECTOR 传感器");
        }
        Log.d(TAG, "================================");
    }

    /**
     * 开始监听
     */
    public void startListening(OnStepChangeListener listener) {
        if (isListening) {
            Log.w(TAG, "传感器监��已启动，无需重复启动");
            return;
        }

        this.listener = listener;

        // 提高刷新频率，并且在支持时同时监听两种传感器：
        // STEP_COUNTER 负责绝对累计值，STEP_DETECTOR 提供更及时的单步反馈。
        if (stepCounterSensor != null) {
            boolean registered = sensorManager.registerListener(this, stepCounterSensor, SensorManager.SENSOR_DELAY_GAME);
            if (registered) {
                Log.d(TAG, "✅ STEP_COUNTER 监听注册成功");
            } else {
                Log.w(TAG, "❌ STEP_COUNTER 监听注册失败");
            }
        }

        if (stepDetectorSensor != null) {
            boolean registered = sensorManager.registerListener(this, stepDetectorSensor, SensorManager.SENSOR_DELAY_GAME);
            if (registered) {
                Log.d(TAG, "✅ STEP_DETECTOR 监听注册成功");
            } else {
                Log.w(TAG, "❌ STEP_DETECTOR 监听注册失败");
            }
        }

        isListening = true;
    }

    /**
     * 停止监听
     */
    public void stopListening() {
        if (!isListening) {
            return;
        }

        sensorManager.unregisterListener(this);
        isListening = false;
        lastCounterValue = -1;
        detectorOffset = 0;
        Log.d(TAG, "已停止传感器监听");
    }

    /**
     * 传感器数据改变时回调
     */
    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_STEP_COUNTER) {
            int sensorStepCount = (int) event.values[0];

            // STEP_COUNTER 是设备开机以来累计值；每次收到它时清零 detector 偏移，避免双计数。
            if (lastCounterValue < 0 || sensorStepCount < lastCounterValue) {
                detectorOffset = 0;
            } else {
                detectorOffset = 0;
            }
            lastCounterValue = sensorStepCount;
            stepCount = lastCounterValue + detectorOffset;
            Log.d(TAG, "【TYPE_STEP_COUNTER】累计步数: " + stepCount);

            // 回调监听者
            if (listener != null) {
                listener.onStepChange(stepCount);
            }
        }
        else if (event.sensor.getType() == Sensor.TYPE_STEP_DETECTOR) {
            // 检测到一步时触发，values[0] = 1.0
            if (event.values[0] == 1.0f) {
                if (lastCounterValue >= 0) {
                    detectorOffset++;
                    stepCount = lastCounterValue + detectorOffset;
                } else {
                    // 没有 COUNTER 时，使用 DETECTOR 的单步累加。
                    stepCount++;
                }
                Log.d(TAG, "【TYPE_STEP_DETECTOR】检测到一步 - 总步数: " + stepCount);

                if (listener != null) {
                    listener.onStepChange(stepCount);
                }
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        Log.d(TAG, "传感器精度改变: " + accuracy + " (" + sensor.getName() + ")");
    }

    /**
     * 获取当前步数
     */
    public int getStepCount() {
        return stepCount;
    }

    /**
     * 重置步数
     */
    public void resetSteps() {
        stepCount = 0;
        Log.d(TAG, "步数已重置");
    }

    /**
     * 检查设备是否支持计步传感器
     */
    public boolean isSensorAvailable() {
        boolean available = stepCounterSensor != null || stepDetectorSensor != null;
        Log.d(TAG, "传感器可用性: " + (available ? "✅ 支持" : "❌ 不支持"));
        return available;
    }

    /**
     * 获取传感器信息
     */
    public String getSensorInfo() {
        StringBuilder info = new StringBuilder();
        info.append("=== 传感器状态 ===\n");

        if (stepCounterSensor != null) {
            info.append("✅ STEP_COUNTER\n");
            info.append("  名称: ").append(stepCounterSensor.getName()).append("\n");
            info.append("  厂商: ").append(stepCounterSensor.getVendor()).append("\n");
            info.append("  版本: ").append(stepCounterSensor.getVersion()).append("\n");
            info.append("  功率: ").append(stepCounterSensor.getPower()).append("mA\n");
        } else {
            info.append("❌ STEP_COUNTER 不支持\n");
        }

        if (stepDetectorSensor != null) {
            info.append("✅ STEP_DETECTOR\n");
            info.append("  名称: ").append(stepDetectorSensor.getName()).append("\n");
            info.append("  厂商: ").append(stepDetectorSensor.getVendor()).append("\n");
        } else {
            info.append("❌ STEP_DETECTOR 不支持\n");
        }

        info.append("================");
        return info.toString();
    }

    /**
     * 获取监听状态
     */
    public boolean isListening() {
        return isListening;
    }
}