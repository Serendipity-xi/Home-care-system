package com.elderhealth.guardian.ui.profile;

import com.elderhealth.guardian.R;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.elderhealth.guardian.data.local.PreferenceManager;
import com.elderhealth.guardian.databinding.ActivityHealthRecordBinding;

public class HealthRecordActivity extends AppCompatActivity {

    private ActivityHealthRecordBinding binding;
    private boolean isEditMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHealthRecordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // 设置返回按钮
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.toolbar.setNavigationIcon(R.drawable.ic_arrow_back); // 添加返回图标

        // 加载健康数据
        loadHealthData();

        // 编辑按钮
        binding.btnEdit.setOnClickListener(v -> toggleEditMode(true));

        // 保存按钮
        binding.btnSave.setOnClickListener(v -> saveHealthData());
    }

    private void loadHealthData() {
        PreferenceManager prefManager = PreferenceManager.getInstance(this);

        // 加载过敏史
        binding.etAllergies.setText(prefManager.getAllergies() != null ? prefManager.getAllergies() : "");

        // 加载慢性病史
        binding.etChronicDiseases.setText(prefManager.getChronicDiseases() != null ? prefManager.getChronicDiseases() : "");

        // 加载医疗史
        binding.etMedicalHistory.setText(prefManager.getMedicalHistory() != null ? prefManager.getMedicalHistory() : "");

        // 初始为只读模式
        toggleEditMode(false);
    }

    private void toggleEditMode(boolean enable) {
        isEditMode = enable;

        binding.etAllergies.setEnabled(enable);
        binding.etChronicDiseases.setEnabled(enable);
        binding.etMedicalHistory.setEnabled(enable);

        binding.btnEdit.setVisibility(enable ? View.GONE : View.VISIBLE);
        binding.btnSave.setVisibility(enable ? View.VISIBLE : View.GONE);

        // 添加编辑状态提示
        if (enable) {
            Toast.makeText(this, "编辑模式已启用", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveHealthData() {
        String allergies = binding.etAllergies.getText().toString().trim();
        String chronicDiseases = binding.etChronicDiseases.getText().toString().trim();
        String medicalHistory = binding.etMedicalHistory.getText().toString().trim();

        // 保存到缓存
        PreferenceManager prefManager = PreferenceManager.getInstance(this);
        prefManager.saveAllergies(allergies);
        prefManager.saveChronicDiseases(chronicDiseases);
        prefManager.saveMedicalHistory(medicalHistory);

        Toast.makeText(this, "健康档案已保存", Toast.LENGTH_SHORT).show();
        toggleEditMode(false);
    }
}