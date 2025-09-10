package com.elderhealth.guardian.ui.ai;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.elderhealth.guardian.R;
import com.elderhealth.guardian.base.BaseFragment;
import com.elderhealth.guardian.data.model.AiSuggestion;
import com.elderhealth.guardian.data.model.AiSuggestionTemplate;
import com.elderhealth.guardian.databinding.FragmentAiSuggestionBinding;
import com.elderhealth.guardian.ui.ai.adapter.AiSuggestionAdapter;
import com.elderhealth.guardian.ui.alerts.AlertsFragment;
import com.elderhealth.guardian.ui.health.HealthFragment;
import com.elderhealth.guardian.ui.report.HealthReportFragment;
import com.elderhealth.guardian.MainActivity;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class AiSuggestionFragment extends BaseFragment<FragmentAiSuggestionBinding> {

    private AiSuggestionAdapter adapter;
    private final List<AiSuggestion> suggestions = new ArrayList<>();
    private static boolean shouldRefreshData = true;
    private final Random random = new Random();
    private Runnable refreshRunnable;

    // 睡眠分析模板
    private final List<AiSuggestionTemplate> sleepSuggestionTemplates = new ArrayList<>();
    private final List<AiSuggestionTemplate> allSuggestionTemplates = new ArrayList<>();

    // 固定正常天数（根据图片设置为32）
    private final int FIXED_NORMAL_DAYS = 32;

    @Override
    protected FragmentAiSuggestionBinding getViewBinding(LayoutInflater inflater, ViewGroup container) {
        return FragmentAiSuggestionBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        adapter = new AiSuggestionAdapter(suggestions);
        binding.recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerView.setAdapter(adapter);

        // 初始化AI建议模板库
        initSuggestionTemplates();
    }

    @Override
    protected void initData() {
        if (shouldRefreshData) {
            loadAiSuggestions();
            updateHealthScore();
            shouldRefreshData = false;
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        shouldRefreshData = true;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (refreshRunnable != null && binding != null) {
            binding.getRoot().removeCallbacks(refreshRunnable);
        }
        binding = null;
    }

    @Override
    protected void initListeners() {
        binding.btnRefresh.setOnClickListener(v -> refreshSuggestions());
        binding.btnViewReport.setOnClickListener(v -> navigateToHealthReport());
        binding.cardNormalDays.setOnClickListener(v -> navigateToHealthAnalysis("daily"));
        binding.cardAbnormalRecords.setOnClickListener(v -> navigateToAlertsFragment());
        binding.cardImprovementTrend.setOnClickListener(v -> navigateToHealthAnalysis("trend"));
    }

    private void refreshSuggestions() {
        if (!isAdded() || isDetached()) return;

        // 使用基类的showToast方法
        showToast("正在获取最新AI分析...");
        binding.progressBar.setVisibility(View.VISIBLE);

        refreshRunnable = () -> {
            if (binding != null) {
                loadAiSuggestions();
                binding.progressBar.setVisibility(View.GONE);
                showToast("AI分析已更新");
            }
        };

        binding.getRoot().postDelayed(refreshRunnable, 2000);
    }

    // 初始化AI建议模板库
    private void initSuggestionTemplates() {
        // 睡眠建议模板
        sleepSuggestionTemplates.add(new AiSuggestionTemplate(
                "深度睡眠优化",
                "检测到您的深度睡眠占比%s，%s。建议%s",
                AiSuggestion.Type.SLEEP,
                AiSuggestion.Priority.HIGH
        ));

        sleepSuggestionTemplates.add(new AiSuggestionTemplate(
                "睡眠时长调整",
                "您的平均睡眠时长为%d小时%s分钟，%s。建议%s",
                AiSuggestion.Type.SLEEP,
                AiSuggestion.Priority.MEDIUM
        ));

        sleepSuggestionTemplates.add(new AiSuggestionTemplate(
                "睡前放松训练",
                "最近一周有%d次睡眠质量评分低于60分，%s。建议%s",
                AiSuggestion.Type.SLEEP,
                AiSuggestion.Priority.MEDIUM
        ));

        sleepSuggestionTemplates.add(new AiSuggestionTemplate(
                "睡眠环境改善",
                "检测到环境噪音/光照水平%s。建议%s",
                AiSuggestion.Type.SLEEP,
                AiSuggestion.Priority.LOW
        ));

        // 其他类型建议模板
        allSuggestionTemplates.add(new AiSuggestionTemplate(
                "心率监测建议",
                "根据最近7天的数据分析，您的平均心率为%d次/分钟，%s。建议%s",
                AiSuggestion.Type.HEALTH,
                AiSuggestion.Priority.MEDIUM
        ));

        allSuggestionTemplates.add(new AiSuggestionTemplate(
                "运动建议",
                "您最近的活动量%s，日均步数约%d步。建议%s",
                AiSuggestion.Type.EXERCISE,
                AiSuggestion.Priority.HIGH
        ));

        allSuggestionTemplates.add(new AiSuggestionTemplate(
                "饮食建议",
                "您的%s数据显示有%s趋势，建议%s",
                AiSuggestion.Type.DIET,
                AiSuggestion.Priority.MEDIUM
        ));

        allSuggestionTemplates.add(new AiSuggestionTemplate(
                "用药提醒",
                "根据您的健康档案，请记得按时服用%s。%s设置提醒",
                AiSuggestion.Type.MEDICATION,
                AiSuggestion.Priority.HIGH
        ));

        allSuggestionTemplates.add(new AiSuggestionTemplate(
                "水分摄入提醒",
                "检测到您的水分摄入量偏少，建议每日饮用8杯水以维持身体正常代谢",
                AiSuggestion.Type.HEALTH,
                AiSuggestion.Priority.MEDIUM
        ));

        allSuggestionTemplates.add(new AiSuggestionTemplate(
                "定期检查建议",
                "您已有%d个月未进行常规体检，建议安排近期检查",
                AiSuggestion.Type.HEALTH,
                AiSuggestion.Priority.HIGH
        ));

        // 加入睡眠建议到主模板库
        allSuggestionTemplates.addAll(sleepSuggestionTemplates);
    }

    // 从模板库中随机选择建议并生成动态内容
    private AiSuggestion generateSuggestionFromTemplate(AiSuggestionTemplate template, int baseHealthScore) {
        String title = template.getTitle();
        AiSuggestion.Type type = template.getType();
        AiSuggestion.Priority priority = template.getPriority();

        String content = template.getContent();
        String dynamicContent = "";

        switch(title) {
            case "深度睡眠优化":
                int deepSleepRatio = random.nextInt(40) + 10; // 10%-50%
                String optimization;
                String quality;

                if (deepSleepRatio > 35) {
                    // 优秀睡眠质量建议组
                    String[] excellentSuggestions = {
                            "继续保持当前状态，特别是避免晚间刺激性活动",
                            "维持良好作息，可尝试增加15分钟午休提升全天精力"
                    };
                    optimization = excellentSuggestions[random.nextInt(excellentSuggestions.length)];
                    quality = "非常理想";
                } else if (deepSleepRatio > 25) {
                    // 良好睡眠质量建议组
                    String[] goodSuggestions = {
                            "尝试睡前30分钟关闭电子设备，阅读纸质书籍",
                            "晚餐后散步15分钟，有助于提高睡眠质量"
                    };
                    optimization = goodSuggestions[random.nextInt(goodSuggestions.length)];
                    quality = "良好但可提升";
                } else {
                    // 需改善睡眠质量建议组
                    String[] improveSuggestions = {
                            "睡前1小时避免蓝光照射，尝试4-7-8呼吸法",
                            "晚餐避免油腻食物，睡前可饮用温牛奶助眠"
                    };
                    optimization = improveSuggestions[random.nextInt(improveSuggestions.length)];
                    quality = "需改善";
                }

                dynamicContent = String.format(Locale.getDefault(), content,
                        deepSleepRatio + "%",
                        quality,
                        optimization
                );

                priority = deepSleepRatio > 30 ? AiSuggestion.Priority.LOW : AiSuggestion.Priority.HIGH;
                break;

            case "睡眠时长调整":
                int hours = random.nextInt(4) + 4; // 4-7小时（更真实的老年人范围）
                int minutes = random.nextInt(60);
                String adjustment;
                String durationStatus;

                if (hours >= 7) {
                    // 理想时长建议组
                    String[] idealSuggestions = {
                            "维持当前作息，特别注意保持规律性",
                            "继续保持，可尝试增加15分钟晨间伸展运动"
                    };
                    adjustment = idealSuggestions[random.nextInt(idealSuggestions.length)];
                    durationStatus = "理想时长";
                } else if (hours >= 6) {
                    // 稍短时长建议组
                    String[] shortSuggestions = {
                            "增加30分钟午休补充精力",
                            "晚间提前15分钟准备睡眠环境"
                    };
                    adjustment = shortSuggestions[random.nextInt(shortSuggestions.length)];
                    durationStatus = "稍短";
                } else {
                    // 不足时长建议组
                    String[] insufficientSuggestions = {
                            "提前1小时就寝并减少晚间活动",
                            "减少晚间饮水量避免夜间频繁醒来"
                    };
                    adjustment = insufficientSuggestions[random.nextInt(insufficientSuggestions.length)];
                    durationStatus = "不足";
                }

                dynamicContent = String.format(Locale.getDefault(), content,
                        hours,
                        minutes,
                        durationStatus,
                        adjustment
                );

                priority = hours >= 6 ? AiSuggestion.Priority.MEDIUM : AiSuggestion.Priority.HIGH;
                break;

            case "睡前放松训练":
                int lowQualityDays = random.nextInt(7) + 1; // 1-7天
                String training;
                String observation;

                if (lowQualityDays <= 2) {
                    // 轻度问题建议组
                    String[] mildSuggestions = {
                            "尝试15分钟温水泡脚或轻柔按摩",
                            "睡前听15分钟轻音乐放松心情"
                    };
                    training = mildSuggestions[random.nextInt(mildSuggestions.length)];
                    observation = "多为临时性波动";
                } else if (lowQualityDays <= 4) {
                    // 中度问题建议组
                    String[] moderateSuggestions = {
                            "练习渐进式肌肉放松训练",
                            "尝试深呼吸练习（吸气4秒，屏气4秒，呼气6秒）"
                    };
                    training = moderateSuggestions[random.nextInt(moderateSuggestions.length)];
                    observation = "可能受环境或压力影响";
                } else {
                    // 重度问题建议组
                    String[] severeSuggestions = {
                            "考虑30分钟引导冥想或咨询医生",
                            "尝试芳香疗法（薰衣草精油）辅助放松"
                    };
                    training = severeSuggestions[random.nextInt(severeSuggestions.length)];
                    observation = "需要特别关注";
                }

                dynamicContent = String.format(Locale.getDefault(), content,
                        lowQualityDays,
                        observation,
                        training
                );

                priority = lowQualityDays > 3 ? AiSuggestion.Priority.HIGH : AiSuggestion.Priority.MEDIUM;
                break;

            case "睡眠环境改善":
                String environmentalStatus = random.nextBoolean() ?
                        "偶尔超出舒适范围" : "大部分时间适宜";

                String improvement;
                if (environmentalStatus.contains("超出")) {
                    // 环境问题建议组
                    String[] problemSuggestions = {
                            "使用白噪音设备降低环境干扰",
                            "考虑佩戴舒适耳塞隔绝噪音"
                    };
                    improvement = problemSuggestions[random.nextInt(problemSuggestions.length)];
                    priority = AiSuggestion.Priority.MEDIUM;
                } else {
                    // 环境良好建议组
                    String[] goodSuggestions = {
                            "保持卧室温度在20-24°C之间",
                            "使用遮光窗帘确保完全黑暗环境"
                    };
                    improvement = goodSuggestions[random.nextInt(goodSuggestions.length)];
                    priority = AiSuggestion.Priority.LOW;
                }

                dynamicContent = String.format(Locale.getDefault(), content,
                        environmentalStatus,
                        improvement
                );
                break;

            default: // 其他建议模板
                switch(title) {
                    case "心率监测建议":
                        int heartRate = random.nextInt(20) + 65;
                        String condition = baseHealthScore > 80 ? "处于理想范围" : "有轻微波动";
                        String hrAdvice = baseHealthScore > 80 ?
                                "继续保持当前作息" : "注意休息避免熬夜";
                        dynamicContent = String.format(Locale.getDefault(), content, heartRate, condition, hrAdvice);
                        priority = baseHealthScore > 80 ?
                                AiSuggestion.Priority.LOW : AiSuggestion.Priority.MEDIUM;
                        break;

                    case "运动建议":
                        String activityLevel = baseHealthScore < 75 ? "偏少" : "良好";
                        int steps = random.nextInt(3000) + 2000;
                        String exerciseAdvice = baseHealthScore < 75 ?
                                "每天增加30分钟散步" : "继续保持当前运动习惯";
                        dynamicContent = String.format(Locale.getDefault(), content, activityLevel, steps, exerciseAdvice);
                        priority = baseHealthScore < 75 ?
                                AiSuggestion.Priority.HIGH : AiSuggestion.Priority.MEDIUM;
                        break;

                    case "饮食建议":
                        String indicator = random.nextBoolean() ? "血压" : "血糖";
                        String trend = baseHealthScore > 85 ? "稳定改善" : "轻微偏高";
                        String dietaryAdvice = baseHealthScore > 85 ?
                                "继续保持均衡饮食" : "减少盐分摄入，多食用富含钾的食物";
                        dynamicContent = String.format(Locale.getDefault(), content, indicator, trend, dietaryAdvice);
                        break;

                    case "用药提醒":
                        String medication = random.nextBoolean() ? "降压药" : "降糖药";
                        String reminder = random.nextBoolean() ? "建议" : "请务必";
                        dynamicContent = String.format(Locale.getDefault(), content, medication, reminder);
                        break;

                    case "定期检查建议":
                        int months = random.nextInt(4) + 3; // 3-6个月
                        dynamicContent = String.format(Locale.getDefault(), content, months);
                        priority = months > 4 ? AiSuggestion.Priority.HIGH : AiSuggestion.Priority.MEDIUM;
                        break;

                    default: // 简单模板直接使用
                        dynamicContent = content;
                }
        }

        // 添加日期标记使内容更具时效性
        SimpleDateFormat sdf = new SimpleDateFormat("M月d日", Locale.getDefault());
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, -random.nextInt(3)); // 0-2天前的数据
        String dateStr = sdf.format(calendar.getTime());

        return new AiSuggestion(
                type,
                title,
                "基于" + dateStr + "数据分析，" + dynamicContent,
                priority
        );
    }

    // 修改后的AI建议加载方法 - 从模板库中随机抽取
    private void loadAiSuggestions() {
        int prevCount = suggestions.size();
        suggestions.clear();
        if (prevCount > 0) {
            adapter.notifyItemRangeRemoved(0, prevCount);
        }

        int baseHealthScore = random.nextInt(20) + 70; // 70-89之间的随机数

        // 确保至少包含1条睡眠建议
        List<AiSuggestionTemplate> tempTemplates = new ArrayList<>(allSuggestionTemplates);
        Collections.shuffle(tempTemplates, random);

        // 抽取1条睡眠建议
        AiSuggestionTemplate sleepTemplate = null;
        for (AiSuggestionTemplate template : tempTemplates) {
            if (template.getType() == AiSuggestion.Type.SLEEP) {
                sleepTemplate = template;
                break;
            }
        }

        // 保证每次刷新生效一条睡眠建议
        if (sleepTemplate != null) {
            suggestions.add(generateSuggestionFromTemplate(sleepTemplate, baseHealthScore));
            tempTemplates.remove(sleepTemplate);
        }

        // 随机抽取另外2条建议（共3条）
        int additionalCount = Math.min(2, tempTemplates.size());
        Collections.shuffle(tempTemplates);
        for (int i = 0; i < additionalCount; i++) {
            suggestions.add(generateSuggestionFromTemplate(tempTemplates.get(i), baseHealthScore));
        }

        // 通知适配器更新
        adapter.notifyItemRangeInserted(0, suggestions.size());

        // 更新健康评分
        updateHealthScore(baseHealthScore);
    }

    // 动态更新健康评分和统计数据
    private void updateHealthScore() {
        // 生成随机健康评分（75-94之间）
        int healthScore = random.nextInt(20) + 75;
        updateHealthScore(healthScore);
    }

    private void updateHealthScore(int healthScore) {
        if (binding == null) return; // 防止空指针异常

        // 更新环形进度条
        binding.circularProgressBar.setProgress(healthScore);

        // 更新健康评分
        binding.tvHealthScore.setText(String.format(Locale.getDefault(), "%d", healthScore));

        // 根据评分设置状态描述
        if (healthScore >= 85) {
            binding.tvScoreDescription.setText("优秀");
        } else if (healthScore >= 75) {
            binding.tvScoreDescription.setText("良好");
        } else {
            binding.tvScoreDescription.setText("需关注");
        }

        // 修改：将正常天数固定为32（根据图片）
        int normalDays = FIXED_NORMAL_DAYS; // 固定为32

        // 其他统计（改善趋势）仍然随机生成
        int improvementRate = random.nextInt(10) + (healthScore - 70);

        binding.tvNormalDays.setText(String.format(Locale.getDefault(), "%d", normalDays));
        binding.tvImprovementRate.setText(String.format(Locale.getDefault(), "+%d%%", improvementRate));
    }

    // 导航到健康分析页面
    private void navigateToHealthAnalysis(String displayMode) {
        HealthFragment fragment = new HealthFragment();
        Bundle args = new Bundle();
        args.putString("display_mode", displayMode);
        args.putBoolean("isFromAi", true);
        fragment.setArguments(args);

        // 通知MainActivity更新导航状态
        if (requireActivity() instanceof MainActivity) {
            ((MainActivity) requireActivity()).setSelectedNavItem(R.id.navigation_health);
        }

        requireActivity().getSupportFragmentManager().beginTransaction()
                .replace(R.id.nav_host_fragment, fragment)
                .addToBackStack("health_analysis")
                .commit();
    }

    // 导航到异常记录页面
    private void navigateToAlertsFragment() {
        AlertsFragment fragment = new AlertsFragment();
        Bundle args = new Bundle();
        args.putString("filter", "abnormal");
        args.putBoolean("isFromAi", true);
        fragment.setArguments(args);

        // 通知MainActivity更新导航状态
        if (requireActivity() instanceof MainActivity) {
            ((MainActivity) requireActivity()).setSelectedNavItem(R.id.navigation_alerts);
        }

        requireActivity().getSupportFragmentManager().beginTransaction()
                .replace(R.id.nav_host_fragment, fragment)
                .addToBackStack("alerts")
                .commit();
    }

    // 导航到健康报告页面
    private void navigateToHealthReport() {
        HealthReportFragment fragment = new HealthReportFragment();
        Bundle args = new Bundle();
        args.putBoolean("isFromAi", true);
        fragment.setArguments(args);

        // 通知MainActivity更新导航状态
        if (requireActivity() instanceof MainActivity) {
            ((MainActivity) requireActivity()).setSelectedNavItem(R.id.navigation_health);
        }

        requireActivity().getSupportFragmentManager().beginTransaction()
                .replace(R.id.nav_host_fragment, fragment)
                .addToBackStack("health_report")
                .commit();
    }
}