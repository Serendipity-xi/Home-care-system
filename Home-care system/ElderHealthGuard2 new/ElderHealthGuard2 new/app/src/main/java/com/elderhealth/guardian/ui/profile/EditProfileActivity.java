package com.elderhealth.guardian.ui.profile;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.elderhealth.guardian.databinding.ActivityEditProfileBinding;

public class EditProfileActivity extends AppCompatActivity {

    private ActivityEditProfileBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEditProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // 设置返回按钮
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        // 获取当前用户名
        String currentName = getIntent().getStringExtra("currentName");
        if (currentName != null) {
            binding.etName.setText(currentName);
        }

        // 保存按钮
        binding.btnSave.setOnClickListener(v -> saveProfile());
    }

    private void saveProfile() {
        String newName = binding.etName.getText().toString().trim();

        if (newName.isEmpty()) {
            Toast.makeText(this, "请输入姓名", Toast.LENGTH_SHORT).show();
            return;
        }

        // 返回结果
        Intent resultIntent = new Intent();
        resultIntent.putExtra("newName", newName);
        setResult(RESULT_OK, resultIntent);
        finish();
    }
}