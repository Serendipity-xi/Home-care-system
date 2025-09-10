package com.elderhealth.guardian.utils;

import com.elderhealth.guardian.data.model.Alert;
import com.elderhealth.guardian.data.model.HealthData;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Random;

public class MockDataGenerator {
    private static final Random random = new Random();

    // 睡眠时间段常量 (23:00 - 6:00)
    private static final int SLEEP_START_HOUR = 23;
    private static final int SLEEP_END_HOUR = 6;

    // 健康指标正常范围
    private static final int HEART_RATE_MIN = 60;
    private static final int HEART_RATE_MAX = 100;
    private static final int SYSTOLIC_MIN = 90;
    private static final int SYSTOLIC_MAX = 140;
    private static final int DIASTOLIC_MIN = 60;
    private static final int DIASTOLIC_MAX = 90;
    private static final float BLOOD_OXYGEN_MIN = 95f;
    private static final float BLOOD_OXYGEN_MAX = 100f;
    private static final float TEMPERATURE_MIN = 36.0f;
    private static final float TEMPERATURE_MAX = 37.5f;

    /**
     * 生成模拟的健康数据（包含ESP32数据格式支持）
     */
    public static HealthData generateHealthData() {
        HealthData data = new HealthData();

        // 生成基本健康数据 - 确保在正常范围内
        data.setHeartRate(HEART_RATE_MIN + random.nextInt(HEART_RATE_MAX - HEART_RATE_MIN + 1));  // 60-100

        // 血压控制在正常范围内，确保脉压差合理
        int systolic = SYSTOLIC_MIN + random.nextInt(SYSTOLIC_MAX - SYSTOLIC_MIN + 1);  // 90-140
        int diastolic = Math.min(DIASTOLIC_MAX,
                Math.max(DIASTOLIC_MIN,
                        systolic - 20 - random.nextInt(21)));  // 60-90，且脉压差20-40
        data.setSystolicPressure(systolic);
        data.setDiastolicPressure(diastolic);

        // 血氧控制在95%-100%
        data.setBloodOxygen(BLOOD_OXYGEN_MIN + random.nextFloat() *
                (BLOOD_OXYGEN_MAX - BLOOD_OXYGEN_MIN));

        // 体温控制在36.0-37.5℃
        data.setTemperature(TEMPERATURE_MIN + random.nextFloat() *
                (TEMPERATURE_MAX - TEMPERATURE_MIN));

        // 体重在正常范围内
        data.setWeight(60 + random.nextFloat() * 20);  // 60-80

        // 使用新的方法生成合理的步数和睡眠数据
        data.setSteps(generateRealisticSteps());
        data.setSleepMinutes(generateRealisticSleepMinutes());

        // 随机睡眠质量
        String[] qualities = {"优", "良", "差"};
        data.setSleepQuality(qualities[random.nextInt(3)]);

        // 设置时间戳
        data.setTimestamp(System.currentTimeMillis());

        return data;
    }

    /**
     * 生成模拟的ESP32硬件数据（心率、血氧、体温）
     */
    public static HealthData generateEsp32HealthData() {
        HealthData data = new HealthData();

        // ESP32提供的三项数据 - 确保在正常范围内
        data.setHeartRate(HEART_RATE_MIN + random.nextInt(HEART_RATE_MAX - HEART_RATE_MIN + 1));  // 60-100
        data.setBloodOxygen(BLOOD_OXYGEN_MIN + random.nextFloat() *
                (BLOOD_OXYGEN_MAX - BLOOD_OXYGEN_MIN));  // 95-100
        data.setTemperature(TEMPERATURE_MIN + random.nextFloat() *
                (TEMPERATURE_MAX - TEMPERATURE_MIN));  // 36.0-37.5

        // 设置时间戳
        data.setTimestamp(System.currentTimeMillis());

        return data;
    }

    /**
     * 生成健康数据列表（支持ESP32格式）
     */
    public static List<HealthData> generateHealthDataList(int count, boolean includeDetails) {
        List<HealthData> list = new ArrayList<>();
        long currentTime = System.currentTimeMillis();

        // 用于步数和睡眠数据的累计值
        int cumulativeSteps = 0;
        int cumulativeSleep = 0;
        boolean isSleepPeriod = false;

        for (int i = 0; i < count; i++) {
            HealthData data = includeDetails ?
                    generateHealthData() :
                    generateEsp32HealthData();

            // 补充缺失的数据，即使是ESP32格式
            if (!includeDetails) {
                completeEsp32Data(data);
            }

            // 设置时间戳 - 对于今日数据，每个点间隔1小时
            long timestamp = currentTime - (i * 3600000L);
            data.setTimestamp(timestamp);

            // 获取当前小时
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(timestamp);
            int hour = cal.get(Calendar.HOUR_OF_DAY);

            // 判断是否在睡眠时间段
            isSleepPeriod = hour >= SLEEP_START_HOUR || hour < SLEEP_END_HOUR;

            // 特殊处理步数和睡眠数据 - 确保符合现实逻辑
            if (count == 24) { // 只有今日数据才应用特殊处理
                if (isSleepPeriod) {
                    // 睡眠时间段：步数为0，睡眠时间递增
                    data.setSteps(0);
                    cumulativeSleep += 15 + random.nextInt(20); // 每个时间段增加15-35分钟
                    data.setSleepMinutes(cumulativeSleep);
                } else {
                    // 清醒时间段：步数递增，睡眠时间保持前值
                    cumulativeSteps += 100 + random.nextInt(500); // 每个时间段增加100-600步
                    data.setSteps(cumulativeSteps);
                    data.setSleepMinutes(cumulativeSleep);
                }
            } else {
                // 对于周/月数据，使用随机值
                data.setSteps(random.nextInt(10000));
                data.setSleepMinutes(360 + random.nextInt(120)); // 6-8小时
            }

            list.add(data);
        }

        return list;
    }

    /**
     * 为ESP32数据补充缺失的虚拟数据（血压、体重、睡眠等）
     */
    public static void completeEsp32Data(HealthData esp32Data) {
        // 生成随机的血压数据 - 确保在正常范围内
        int systolic = SYSTOLIC_MIN + random.nextInt(SYSTOLIC_MAX - SYSTOLIC_MIN + 1);  // 90-140
        int diastolic = Math.min(DIASTOLIC_MAX,
                Math.max(DIASTOLIC_MIN,
                        systolic - 20 - random.nextInt(21)));  // 60-90，且脉压差20-40

        esp32Data.setSystolicPressure(systolic);
        esp32Data.setDiastolicPressure(diastolic);

        // 生成其他虚拟数据
        esp32Data.setWeight(60 + random.nextFloat() * 20);  // 60-80
        esp32Data.setSteps(generateRealisticSteps());
        esp32Data.setSleepMinutes(generateRealisticSleepMinutes());

        // 随机睡眠质量
        String[] qualities = {"优", "良", "差"};
        esp32Data.setSleepQuality(qualities[random.nextInt(3)]);
    }

    /**
     * 生成合理的步数数据
     * - 在睡眠时间段返回0
     * - 在清醒时间段返回随机值
     */
    private static int generateRealisticSteps() {
        Calendar cal = Calendar.getInstance();
        int hour = cal.get(Calendar.HOUR_OF_DAY);

        // 判断是否在睡眠时间段
        boolean isSleepPeriod = hour >= SLEEP_START_HOUR || hour < SLEEP_END_HOUR;

        if (isSleepPeriod) {
            return 0; // 睡眠时间段步数为0
        } else {
            return random.nextInt(10000); // 清醒时间段随机步数
        }
    }

    /**
     * 生成合理的睡眠分钟数
     * - 在睡眠时间段返回递增值
     * - 在清醒时间段返回固定值
     */
    private static int generateRealisticSleepMinutes() {
        Calendar cal = Calendar.getInstance();
        int hour = cal.get(Calendar.HOUR_OF_DAY);

        // 判断是否在睡眠时间段
        boolean isSleepPeriod = hour >= SLEEP_START_HOUR || hour < SLEEP_END_HOUR;

        if (isSleepPeriod) {
            // 睡眠时间段：睡眠时间递增
            return 60 * (hour < SLEEP_END_HOUR ? hour + 24 - SLEEP_START_HOUR : hour - SLEEP_START_HOUR);
        } else {
            // 清醒时间段：固定睡眠时间（6小时）
            return 360;
        }
    }

    /**
     * 生成随机心率 (60-100)
     */
    public static int generateRandomHeartRate() {
        return HEART_RATE_MIN + random.nextInt(HEART_RATE_MAX - HEART_RATE_MIN + 1);
    }

    /**
     * 生成随机血氧 (95-100)
     */
    public static float generateRandomBloodOxygen() {
        return BLOOD_OXYGEN_MIN + random.nextFloat() *
                (BLOOD_OXYGEN_MAX - BLOOD_OXYGEN_MIN);
    }

    /**
     * 生成随机体温 (36.0-37.5)
     */
    public static float generateRandomTemperature() {
        return TEMPERATURE_MIN + random.nextFloat() *
                (TEMPERATURE_MAX - TEMPERATURE_MIN);
    }

    /**
     * 生成随机血压 (高压90-140, 低压60-90)
     */
    public static int[] generateRandomBloodPressure() {
        int systolic = SYSTOLIC_MIN + random.nextInt(SYSTOLIC_MAX - SYSTOLIC_MIN + 1);
        int diastolic = Math.min(DIASTOLIC_MAX,
                Math.max(DIASTOLIC_MIN,
                        systolic - 20 - random.nextInt(21)));

        return new int[]{systolic, diastolic};
    }

    /**
     * 生成告警数据
     */
    public static List<Alert> generateAlertList() {
        List<Alert> list = new ArrayList<>();

        // 生成不同类型的告警
        Alert alert1 = new Alert(
                Alert.AlertType.ABNORMAL_HEARTRATE,
                Alert.AlertLevel.WARNING,
                "心率异常提醒",
                "检测到心率过快，当前心率 110 次/分钟"
        );
        list.add(alert1);

        Alert alert2 = new Alert(
                Alert.AlertType.FALL_DETECTION,
                Alert.AlertLevel.CRITICAL,
                "跌倒检测告警",
                "检测到可能的跌倒情况，请立即查看"
        );
        alert2.setTimestamp(System.currentTimeMillis() - 3600000);
        list.add(alert2);

        Alert alert3 = new Alert(
                Alert.AlertType.LOW_BLOOD_OXYGEN,
                Alert.AlertLevel.WARNING,
                "血氧偏低",
                "血氧饱和度 93%，低于正常范围"
        );
        alert3.setTimestamp(System.currentTimeMillis() - 7200000);
        alert3.setRead(true);
        list.add(alert3);

        return list;
    }
}