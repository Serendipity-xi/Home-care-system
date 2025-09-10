package com.elderhealth.guardian.ui.profile;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.Base64;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.elderhealth.guardian.R;
import com.elderhealth.guardian.base.BaseFragment;
import com.elderhealth.guardian.data.local.PreferenceManager;
import com.elderhealth.guardian.data.model.EmergencyContact;
import com.elderhealth.guardian.databinding.DialogEditContactBinding;
import com.elderhealth.guardian.databinding.FragmentProfileBinding;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

public class ProfileFragment extends BaseFragment<FragmentProfileBinding> {

    // 日志标签
    private static final String TAG = "ProfileFragment";

    // 紧急联系人数据
    private EmergencyContact emergencyContact = new EmergencyContact("彭佳宝", "13547234107", "儿子");

    // Activity结果启动器
    private final ActivityResultLauncher<Intent> editProfileLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    String newName = result.getData().getStringExtra("newName");
                    binding.tvUserName.setText(newName);
                    PreferenceManager.getInstance(requireContext()).saveUserName(newName);
                }
            });

    // 相机启动器
    private final ActivityResultLauncher<Intent> cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Bundle extras = result.getData().getExtras();
                    if (extras != null) {
                        Bitmap imageBitmap = (Bitmap) extras.get("data");
                        if (imageBitmap != null) {
                            binding.ivAvatar.setImageBitmap(imageBitmap);
                            saveAvatarToCache(imageBitmap);
                        } else {
                            showToast(R.string.image_fetch_failed);
                        }
                    }
                }
            });

    // 相册启动器
    private final ActivityResultLauncher<Intent> galleryLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri selectedImage = result.getData().getData();
                    if (selectedImage != null) {
                        try (InputStream inputStream = requireContext().getContentResolver().openInputStream(selectedImage)) {
                            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
                            if (bitmap != null) {
                                binding.ivAvatar.setImageBitmap(bitmap);
                                saveAvatarToCache(bitmap);
                            } else {
                                showToast(R.string.image_decode_failed);
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "图片加载失败", e);
                            showToast(R.string.image_load_failed);
                        }
                    }
                }
            });

    @Override
    protected FragmentProfileBinding getViewBinding(LayoutInflater inflater, ViewGroup container) {
        return FragmentProfileBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        loadAvatarFromCache();
    }

    @Override
    protected void initView() {
        // 从缓存加载用户信息
        String cachedName = PreferenceManager.getInstance(requireContext()).getUserName();
        if (cachedName != null && !cachedName.isEmpty()) {
            binding.tvUserName.setText(cachedName);
        } else {
            binding.tvUserName.setText(R.string.default_user_name);
        }

        // 加载紧急联系人信息
        updateEmergencyContactDisplay();

        // 加载健康档案摘要
        loadHealthSummary();
    }

    @Override
    protected void initData() {
        loadUserInfo();
        loadEmergencyContact();
    }

    @Override
    protected void initListeners() {
        binding.ivAvatar.setOnClickListener(v -> showAvatarOptions());
        binding.itemPersonalInfo.setOnClickListener(v -> openEditProfile());
        binding.itemEmergencyContact.setOnClickListener(v -> showEditEmergencyContactDialog());
        binding.itemHealthProfile.setOnClickListener(v -> openHealthRecord());
        binding.itemSettings.setOnClickListener(v -> showToast(R.string.system_settings));
        binding.itemAbout.setOnClickListener(v -> showAboutDialog());
        binding.btnLogout.setOnClickListener(v -> showLogoutDialog());
    }

    // 打开编辑资料页面
    private void openEditProfile() {
        Intent intent = new Intent(getActivity(), EditProfileActivity.class);
        String currentName = binding.tvUserName.getText().toString();
        intent.putExtra("currentName", TextUtils.isEmpty(currentName) ?
                getString(R.string.default_user_name) : currentName);
        editProfileLauncher.launch(intent);
    }

    // 打开健康档案页面
    private void openHealthRecord() {
        startActivity(new Intent(getActivity(), HealthRecordActivity.class));
    }

    // 加载健康档案摘要
    private void loadHealthSummary() {
        PreferenceManager prefManager = PreferenceManager.getInstance(requireContext());
        StringBuilder summary = new StringBuilder(getString(R.string.health_record_prefix));

        String allergies = prefManager.getAllergies();
        String chronic = prefManager.getChronicDiseases();

        if (!TextUtils.isEmpty(allergies)) {
            summary.append(getString(R.string.allergies_prefix))
                    .append(allergies.length() > 10 ?
                            allergies.substring(0, 10) + "..." : allergies)
                    .append(") ");
        }

        if (!TextUtils.isEmpty(chronic)) {
            summary.append(getString(R.string.chronic_prefix))
                    .append(chronic.length() > 10 ?
                            chronic.substring(0, 10) + "..." : chronic)
                    .append(")");
        }

        if (summary.toString().equals(getString(R.string.health_record_prefix))) {
            summary.append(getString(R.string.no_records));
        }

        binding.tvHealthSummary.setText(summary.toString());
    }

    private void loadUserInfo() {
        binding.tvUserId.setText(getString(R.string.user_id_format, "100001"));
    }

    private void loadEmergencyContact() {
        EmergencyContact cachedContact = PreferenceManager.getInstance(requireContext()).getEmergencyContact();
        if (cachedContact != null) {
            emergencyContact = cachedContact;
        }
        updateEmergencyContactDisplay();
    }

    private void updateEmergencyContactDisplay() {
        if (emergencyContact != null) {
            binding.tvEmergencyContact.setText(getString(R.string.contact_display_format,
                    emergencyContact.getName(), emergencyContact.getRelation()));
        }
    }

    private void showAvatarOptions() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.choose_avatar_title)
                .setItems(R.array.avatar_options, (dialog, which) -> {
                    switch (which) {
                        case 0: // 拍照
                            if (checkCameraPermission()) dispatchTakePictureIntent();
                            break;
                        case 1: // 从相册选择
                            if (checkStoragePermission()) openGallery();
                            break;
                    }
                })
                .show();
    }

    private boolean checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA);
            return false;
        }
        return true;
    }

    private boolean checkStoragePermission() {
        // 添加Android 13+的媒体权限检查
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_MEDIA_IMAGES)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.READ_MEDIA_IMAGES);
                return false;
            }
        } else {
            // Android 12及以下使用旧版存储权限
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE);
                return false;
            }
        }
        return true;
    }

    // 权限请求启动器
    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                            == PackageManager.PERMISSION_GRANTED) {
                        dispatchTakePictureIntent();
                    } else if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_EXTERNAL_STORAGE)
                            == PackageManager.PERMISSION_GRANTED ||
                            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_MEDIA_IMAGES)
                                    == PackageManager.PERMISSION_GRANTED) {
                        openGallery();
                    }
                } else {
                    showToast(R.string.permission_denied);
                }
            });

    private void dispatchTakePictureIntent() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(requireActivity().getPackageManager()) != null) {
            cameraLauncher.launch(takePictureIntent);
        } else {
            showToast(R.string.no_camera_app);
        }
    }

    private void openGallery() {
        // 使用 setDataAndType 避免数据清除问题
        Intent galleryIntent = new Intent(Intent.ACTION_PICK);
        galleryIntent.setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*");
        if (galleryIntent.resolveActivity(requireActivity().getPackageManager()) != null) {
            galleryLauncher.launch(galleryIntent);
        } else {
            showToast(R.string.no_gallery_app);
        }
    }

    private void saveAvatarToCache(Bitmap bitmap) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, baos);
        byte[] b = baos.toByteArray();
        String encodedImage = Base64.encodeToString(b, Base64.DEFAULT);
        PreferenceManager.getInstance(requireContext()).saveUserAvatar(encodedImage);
    }

    private void loadAvatarFromCache() {
        String encodedImage = PreferenceManager.getInstance(requireContext()).getUserAvatar();
        if (encodedImage != null && !encodedImage.isEmpty()) {
            try {
                byte[] decodedBytes = Base64.decode(encodedImage, Base64.DEFAULT);
                Bitmap decodedBitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                if (decodedBitmap != null) {
                    binding.ivAvatar.setImageBitmap(decodedBitmap);
                    return;
                }
            } catch (Exception e) {
                Log.e(TAG, "头像加载错误", e);
            }
        }
        binding.ivAvatar.setImageResource(R.drawable.ic_default_avatar);
    }

    private void showEditEmergencyContactDialog() {
        DialogEditContactBinding dialogBinding = DialogEditContactBinding.inflate(getLayoutInflater());

        // 空安全处理
        String name = emergencyContact != null ? emergencyContact.getName() : "";
        String phone = emergencyContact != null ? emergencyContact.getPhone() : "";
        String relation = emergencyContact != null ? emergencyContact.getRelation() : "";

        dialogBinding.etName.setText(name);
        dialogBinding.etPhone.setText(phone);
        dialogBinding.etRelation.setText(relation);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle(R.string.edit_contact_title)
                .setView(dialogBinding.getRoot())
                .setPositiveButton(R.string.save, null)
                .setNegativeButton(R.string.cancel, null)
                .create();

        dialog.setOnShowListener(dialogInterface ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
                    String newName = safeGetText(dialogBinding.etName);
                    String newPhone = safeGetText(dialogBinding.etPhone);
                    String newRelation = safeGetText(dialogBinding.etRelation);

                    if (validateContactForm(newName, newPhone, newRelation)) {
                        emergencyContact = new EmergencyContact(newName, newPhone, newRelation);
                        PreferenceManager.getInstance(requireContext()).saveEmergencyContact(emergencyContact);
                        updateEmergencyContactDisplay();
                        dialog.dismiss();
                        showToast(R.string.contact_updated);
                    }
                })
        );

        dialog.show();
    }

    // 安全获取文本方法
    private String safeGetText(android.widget.EditText editText) {
        if (editText.getText() != null) {
            return editText.getText().toString().trim();
        }
        return "";
    }

    private boolean validateContactForm(String name, String phone, String relation) {
        if (TextUtils.isEmpty(name)) {
            showToast(R.string.name_required);
            return false;
        }

        if (TextUtils.isEmpty(phone) || !phone.matches("\\d{8,}")) {
            showToast(R.string.valid_phone_required);
            return false;
        }

        if (TextUtils.isEmpty(relation)) {
            showToast(R.string.relation_required);
            return false;
        }

        return true;
    }

    private void showAboutDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.about_title)
                .setMessage(R.string.about_message)
                .setPositiveButton(R.string.ok, null)
                .show();
    }

    private void showLogoutDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.logout_title)
                .setMessage(R.string.logout_confirmation)
                .setPositiveButton(R.string.confirm, (dialog, which) -> {
                    PreferenceManager.getInstance(requireContext()).clearUserData();
                    requireActivity().finish();
                    showToast(R.string.logged_out);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // 显示Toast的辅助方法
    private void showToast(int resId) {
        Toast.makeText(requireContext(), resId, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadHealthSummary();
    }
}