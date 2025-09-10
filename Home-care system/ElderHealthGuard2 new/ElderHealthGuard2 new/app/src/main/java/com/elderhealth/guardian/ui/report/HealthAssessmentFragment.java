package com.elderhealth.guardian.ui.report;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.elderhealth.guardian.R;
import com.google.android.material.progressindicator.CircularProgressIndicator;

public class HealthAssessmentFragment extends Fragment {

    // 评分阈值
    private static final int SCORE_EXCELLENT = 90;
    private static final int SCORE_GOOD = 75;
    private static final int SCORE_FAIR = 60;

    // 评分颜色
    private static final int COLOR_EXCELLENT = Color.parseColor("#4CAF50"); // 绿色
    private static final int COLOR_GOOD = Color.parseColor("#FFC107");    // 黄色
    private static final int COLOR_FAIR = Color.parseColor("#FF9800");    // 橙色
    private static final int COLOR_POOR = Color.parseColor("#F44336");   // 红色

    // 视图组件
    private CircularProgressIndicator scoreIndicator;
    private TextView scoreText;
    private TextView scoreDescription;
    private TextView suggestionsText;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_health_assessment, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // 初始化视图
        scoreIndicator = view.findViewById(R.id.score_indicator);
        scoreText = view.findViewById(R.id.score_text);
        scoreDescription = view.findViewById(R.id.score_description);
        suggestionsText = view.findViewById(R.id.suggestions_text);

        // 设置评分环
        setupScoreIndicator();

        // 加载健康评估数据
        loadHealthAssessmentData();
    }

    /**
     * 设置评分环
     */
    private void setupScoreIndicator() {
        // 修复1: 移除不存在的 setProgressThickness 方法
        // 使用正确的属性设置方法
        scoreIndicator.setTrackThickness(dpToPx(8));  // 轨道厚度8dp
        scoreIndicator.setIndicatorSize(dpToPx(180)); // 直径180dp

        // 设置轨道颜色
        scoreIndicator.setTrackColor(ContextCompat.getColor(requireContext(), R.color.progress_track));
        scoreIndicator.setIndicatorDirection(CircularProgressIndicator.INDICATOR_DIRECTION_CLOCKWISE);

        // 设置最大值为100
        scoreIndicator.setMax(100);
    }

    /**
     * 加载健康评估数据
     */
    private void loadHealthAssessmentData() {
        // 模拟数据加载（实际应用中应从数据源获取）
        int healthScore = 92; // 示例评分

        // 设置评分值
        setHealthScore(healthScore);

        // 设置评分描述
        setScoreDescription(healthScore);

        // 设置健康建议
        setHealthSuggestions(healthScore);
    }

    /**
     * 设置健康评分
     */
    private void setHealthScore(int score) {
        // 更新进度条（带动画）
        scoreIndicator.setProgress(score, true); // true表示启用动画

        // 更新评分文本
        scoreText.setText(String.format("%d/100", score));

        // 根据评分设置颜色
        if (score >= SCORE_EXCELLENT) {
            scoreIndicator.setIndicatorColor(COLOR_EXCELLENT);
            scoreText.setTextColor(COLOR_EXCELLENT);
        } else if (score >= SCORE_GOOD) {
            scoreIndicator.setIndicatorColor(COLOR_GOOD);
            scoreText.setTextColor(COLOR_GOOD);
        } else if (score >= SCORE_FAIR) {
            scoreIndicator.setIndicatorColor(COLOR_FAIR);
            scoreText.setTextColor(COLOR_FAIR);
        } else {
            scoreIndicator.setIndicatorColor(COLOR_POOR);
            scoreText.setTextColor(COLOR_POOR);
        }
    }

    /**
     * 设置评分描述
     */
    private void setScoreDescription(int score) {
        String description;
        int descriptionColor;

        if (score >= SCORE_EXCELLENT) {
            description = "健康状态：优秀";
            descriptionColor = COLOR_EXCELLENT;
        } else if (score >= SCORE_GOOD) {
            description = "健康状态：良好";
            descriptionColor = COLOR_GOOD;
        } else if (score >= SCORE_FAIR) {
            description = "健康状态：一般";
            descriptionColor = COLOR_FAIR;
        } else {
            description = "健康状态：需要关注";
            descriptionColor = COLOR_POOR;
        }

        scoreDescription.setText(description);
        scoreDescription.setTextColor(descriptionColor);
    }

    /**
     * 设置健康建议
     */
    private void setHealthSuggestions(int score) {
        String suggestions;

        if (score >= SCORE_EXCELLENT) {
            suggestions = "您的健康状况非常优秀！继续保持均衡饮食和规律运动。\n\n建议：\n- 每周保持150分钟中等强度运动\n- 定期进行健康检查";
        } else if (score >= SCORE_GOOD) {
            suggestions = "您的健康状况良好，部分指标有提升空间。\n\n建议：\n- 增加蔬菜水果摄入量\n- 每天保证7-8小时睡眠\n- 每周进行3次有氧运动";
        } else if (score >= SCORE_FAIR) {
            suggestions = "您的健康状况一般，需要注意改善生活习惯。\n\n建议：\n- 减少高盐高糖食物摄入\n- 增加每日步行量至8000步\n- 学习压力管理技巧\n- 咨询医生进行专业评估";
        } else {
            suggestions = "您的健康需要特别关注，建议尽快咨询医生。\n\n建议：\n- 立即预约全面健康检查\n- 遵医嘱进行生活方式调整\n- 每天监测关键健康指标\n- 加入健康管理计划";
        }

        suggestionsText.setText(suggestions);
    }

    /**
     * dp转px
     */
    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }
}