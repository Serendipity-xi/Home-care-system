package com.elderhealth.guardian.ui.monitor;

import android.annotation.SuppressLint;
import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.SurfaceTexture;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.video.FileOutputOptions;
import androidx.camera.video.Quality;
import androidx.camera.video.QualitySelector;
import androidx.camera.video.Recorder;
import androidx.camera.video.Recording;
import androidx.camera.video.VideoCapture;
import androidx.camera.video.VideoRecordEvent;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.elderhealth.guardian.R;
import com.elderhealth.guardian.base.BaseFragment;
import com.elderhealth.guardian.databinding.FragmentMonitorBinding;
import com.google.common.util.concurrent.ListenableFuture;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class MonitorFragment extends BaseFragment<FragmentMonitorBinding>
        implements TextureView.SurfaceTextureListener {

    private static final String TAG = "MonitorFragment";
    private static final int REQUEST_CAMERA_PERMISSION = 100;
    private static final int REQUEST_CALL_PERMISSION = 200;
    private static final String[] REQUIRED_PERMISSIONS = {
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.CALL_PHONE
    };

    // 紧急联系人电话
    private static final String EMERGENCY_PHONE = "13547234107";
    private static final long EMERGENCY_TIMEOUT = 150000; // 150秒
    private static final long EMERGENCY_CALL_COOLDOWN = 60000; // 60秒冷却时间

    private Camera camera;
    private ImageCapture imageCapture;
    private VideoCapture<Recorder> videoCapture;
    private Recording recording;
    private int cameraFacing = CameraSelector.LENS_FACING_FRONT; // 默认改为前置摄像头
    private boolean isRecording = false;
    private long recordingStartTime = 0;

    private Handler emergencyHandler;
    private Runnable emergencyCallRunnable;
    private boolean emergencyCallTriggered = false; // 确保只触发一次
    private static long lastEmergencyCallTime = 0; // 上次呼叫时间

    private ProcessCameraProvider cameraProvider;
    private final Executor cameraExecutor = Executors.newSingleThreadExecutor();

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        emergencyHandler = new Handler(Looper.getMainLooper());
        emergencyCallRunnable = () -> {
            // 确保只触发一次
            if (!emergencyCallTriggered) {
                long currentTime = System.currentTimeMillis();
                // 检查冷却时间
                if (currentTime - lastEmergencyCallTime > EMERGENCY_CALL_COOLDOWN) {
                    Log.d(TAG, "Emergency timer expired, making call");
                    binding.tvStatus.setText(R.string.calling_emergency);
                    emergencyCallTriggered = true; // 标记已触发
                    lastEmergencyCallTime = currentTime; // 记录呼叫时间
                    makeEmergencyCall();
                } else {
                    Log.d(TAG, "Emergency call skipped due to cooldown");
                    showToast(getString(R.string.emergency_call_cooldown));
                }
            }
        };
    }

    @Override
    protected FragmentMonitorBinding getViewBinding(LayoutInflater inflater, ViewGroup container) {
        return FragmentMonitorBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        // 初始化摄像头列表
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                requireContext(),
                R.array.camera_options,
                android.R.layout.simple_spinner_item
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerCamera.setAdapter(adapter);
        // 默认选择前置摄像头（位置1）
        binding.spinnerCamera.setSelection(1); // 0:后置, 1:前置

        // 设置SurfaceTexture监听器
        binding.textureView.setSurfaceTextureListener(this);
    }

    @Override
    protected void initData() {
        if (allPermissionsGranted()) {
            startCamera();
        } else {
            ActivityCompat.requestPermissions(
                    requireActivity(),
                    REQUIRED_PERMISSIONS,
                    REQUEST_CAMERA_PERMISSION
            );
        }
    }

    @Override
    protected void initListeners() {
        binding.spinnerCamera.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                cameraFacing = position == 0 ? CameraSelector.LENS_FACING_BACK : CameraSelector.LENS_FACING_FRONT;
                bindCameraUseCases();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        binding.btnPlayPause.setOnClickListener(v -> {
            if (camera == null) {
                startCamera();
            } else {
                togglePreviewVisibility();
            }
        });

        binding.btnRecord.setOnClickListener(v -> {
            if (!isRecording) {
                startRecording();
            } else {
                stopRecording();
            }
        });

        binding.btnScreenshot.setOnClickListener(v -> takeScreenshot());

        binding.btnFullscreen.setOnClickListener(v -> toggleFullscreen());
    }

    @Override
    public void onResume() {
        super.onResume();
        Log.d(TAG, "onResume: Fragment resumed");

        // 重置紧急呼叫状态
        emergencyCallTriggered = false;

        // 取消任何可能存在的倒计时
        emergencyHandler.removeCallbacks(emergencyCallRunnable);

        // 启动新的倒计时
        emergencyHandler.postDelayed(emergencyCallRunnable, EMERGENCY_TIMEOUT);
        Log.d(TAG, "Emergency timer started");

        if (allPermissionsGranted() && binding.textureView.isAvailable()) {
            bindCameraUseCases();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        Log.d(TAG, "onPause: Fragment paused");

        // 取消倒计时
        emergencyHandler.removeCallbacks(emergencyCallRunnable);
        Log.d(TAG, "Emergency timer canceled");

        if (isRecording) {
            stopRecording();
        }

        if (cameraProvider != null) {
            cameraProvider.unbindAll();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // 确保取消所有回调
        emergencyHandler.removeCallbacks(emergencyCallRunnable);
    }

    // 拨打电话
    private void makeEmergencyCall() {
        Log.d(TAG, "Attempting to make emergency call");

        // 检查权限
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CALL_PHONE)
                != PackageManager.PERMISSION_GRANTED) {
            Log.w(TAG, "CALL_PHONE permission not granted, requesting");
            ActivityCompat.requestPermissions(
                    requireActivity(),
                    new String[]{Manifest.permission.CALL_PHONE},
                    REQUEST_CALL_PERMISSION
            );
            return;
        }

        try {
            // 创建打电话的Intent
            Intent callIntent = new Intent(Intent.ACTION_CALL);
            callIntent.setData(Uri.parse("tel:" + EMERGENCY_PHONE));
            callIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

            startActivity(callIntent);
            showToast(getString(R.string.emergency_call_started));
        } catch (SecurityException e) {
            Log.e(TAG, "SecurityException when making call: " + e.getMessage());
            showToast(getString(R.string.call_failed_security));
        } catch (Exception e) {
            Log.e(TAG, "Exception when making call: " + e.getMessage());
            showToast(getString(R.string.call_failed_general));
        }
    }

    // 切换预览可见性
    private void togglePreviewVisibility() {
        int newVisibility = binding.textureView.getVisibility() == View.VISIBLE ?
                View.INVISIBLE : View.VISIBLE;
        binding.textureView.setVisibility(newVisibility);

        if (newVisibility == View.VISIBLE) {
            binding.tvStatus.setText(R.string.camera_preparing_status);
        }
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture =
                ProcessCameraProvider.getInstance(requireContext());

        cameraProviderFuture.addListener(() -> {
            try {
                cameraProvider = cameraProviderFuture.get();
                if (binding.textureView.isAvailable()) {
                    bindCameraUseCases();
                }
            } catch (ExecutionException | InterruptedException e) {
                showToast(getString(R.string.camera_init_failed, e.getMessage()));
            }
        }, ContextCompat.getMainExecutor(requireContext()));
    }

    private void bindCameraUseCases() {
        if (cameraProvider == null || binding.textureView.getSurfaceTexture() == null) return;

        // 释放之前的绑定
        cameraProvider.unbindAll();

        // 选择摄像头方向
        CameraSelector cameraSelector = new CameraSelector.Builder()
                .requireLensFacing(cameraFacing)
                .build();

        // 设置预览尺寸
        SurfaceTexture surfaceTexture = binding.textureView.getSurfaceTexture();
        surfaceTexture.setDefaultBufferSize(
                binding.textureView.getWidth(),
                binding.textureView.getHeight()
        );
        Surface previewSurface = new Surface(surfaceTexture);

        // 预览设置
        Preview preview = new Preview.Builder().build();
        preview.setSurfaceProvider(request ->
                request.provideSurface(previewSurface,
                        ContextCompat.getMainExecutor(requireContext()),
                        result -> {}
                )
        );

        // 图像捕获设置
        imageCapture = new ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build();

        // 视频捕获设置
        Recorder recorder = new Recorder.Builder()
                .setQualitySelector(QualitySelector.from(Quality.SD))
                .build();
        videoCapture = VideoCapture.withOutput(recorder);

        try {
            // 绑定用例
            camera = cameraProvider.bindToLifecycle(
                    this,
                    cameraSelector,
                    preview,
                    imageCapture,
                    videoCapture
            );

            binding.tvStatus.setText(getString(R.string.camera_connected,
                    cameraFacing == CameraSelector.LENS_FACING_BACK ?
                            getString(R.string.back_camera) : getString(R.string.front_camera)));
        } catch (Exception e) {
            showToast(getString(R.string.camera_bind_failed, e.getMessage()));
        }
    }

    @Override
    public void onSurfaceTextureAvailable(@NonNull SurfaceTexture surfaceTexture, int width, int height) {
        // 表面可用时开始摄像头
        if (allPermissionsGranted()) {
            startCamera();
        }
    }

    @Override
    public void onSurfaceTextureSizeChanged(@NonNull SurfaceTexture surfaceTexture, int width, int height) {
        // 尺寸变化时重新绑定
        bindCameraUseCases();
    }

    @Override
    public boolean onSurfaceTextureDestroyed(@NonNull SurfaceTexture surfaceTexture) {
        return false;
    }

    @Override
    public void onSurfaceTextureUpdated(@NonNull SurfaceTexture surfaceTexture) {
        // 可选的：处理表面更新
    }

    private void takeScreenshot() {
        if (imageCapture == null) return;

        File photoFile = new File(requireContext().getExternalFilesDir(null),
                "EHG_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".jpg");

        ImageCapture.OutputFileOptions outputOptions =
                new ImageCapture.OutputFileOptions.Builder(photoFile).build();

        imageCapture.takePicture(outputOptions, cameraExecutor, new ImageCapture.OnImageSavedCallback() {
            @Override
            public void onImageSaved(@NonNull ImageCapture.OutputFileResults outputFileResults) {
                requireActivity().runOnUiThread(() ->
                        showToast(getString(R.string.screenshot_saved, photoFile.getName()))
                );
            }

            @Override
            public void onError(@NonNull ImageCaptureException exception) {
                requireActivity().runOnUiThread(() ->
                        showToast(getString(R.string.screenshot_failed, exception.getMessage()))
                );
            }
        });
    }

    @SuppressLint("MissingPermission")
    private void startRecording() {
        if (videoCapture == null || isRecording) return;

        File videoFile = new File(requireContext().getExternalFilesDir(null),
                "EHG_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".mp4");

        // 创建文件输出选项
        FileOutputOptions outputOptions = new FileOutputOptions.Builder(videoFile).build();

        if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            // 直接赋值给成员变量
            this.recording = videoCapture.getOutput()
                    .prepareRecording(requireContext(), outputOptions)
                    .withAudioEnabled() // 启用音频录制
                    .start(cameraExecutor, event -> {
                        if (event instanceof VideoRecordEvent.Start) {
                            // 录制开始
                            isRecording = true;
                            recordingStartTime = System.currentTimeMillis();
                            binding.tvRecordTime.setVisibility(View.VISIBLE);
                            updateRecordingTime();
                            showToast(getString(R.string.recording_started));
                        } else if (event instanceof VideoRecordEvent.Finalize) {
                            // 录制结束
                            isRecording = false;
                            VideoRecordEvent.Finalize finalize = (VideoRecordEvent.Finalize) event;
                            if (finalize.hasError()) {
                                showToast(getString(R.string.recording_failed, finalize.getError()));
                            } else {
                                showToast(getString(R.string.recording_saved, videoFile.getName()));
                            }
                            binding.tvRecordTime.setVisibility(View.GONE);
                        }
                    });
        } else {
            ActivityCompat.requestPermissions(
                    requireActivity(),
                    new String[]{Manifest.permission.RECORD_AUDIO},
                    REQUEST_CAMERA_PERMISSION
            );
        }
    }

    private void stopRecording() {
        if (recording != null) {
            recording.stop();
            recording = null;
            isRecording = false;
        }
    }

    private void toggleFullscreen() {
        showToast(getString(R.string.fullscreen_feature));
    }

    private void updateRecordingTime() {
        if (!isRecording) return;

        binding.getRoot().postDelayed(() -> {
            if (isRecording) {
                long elapsed = System.currentTimeMillis() - recordingStartTime;
                int seconds = (int) (elapsed / 1000) % 60;
                int minutes = (int) (elapsed / 1000) / 60;

                String timeText = String.format(
                        Locale.getDefault(),
                        getString(R.string.recording_indicator),
                        minutes,
                        seconds
                );

                binding.tvRecordTime.setText(timeText);
                updateRecordingTime();
            }
        }, 1000);
    }

    private boolean allPermissionsGranted() {
        for (String permission : REQUIRED_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(requireContext(), permission) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        if (requestCode == REQUEST_CAMERA_PERMISSION) {
            if (allPermissionsGranted()) {
                startCamera();
                // 权限授予后启动计时器
                emergencyHandler.removeCallbacks(emergencyCallRunnable);
                emergencyHandler.postDelayed(emergencyCallRunnable, EMERGENCY_TIMEOUT);
            } else {
                showToast(getString(R.string.permission_required));
            }
        } else if (requestCode == REQUEST_CALL_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // 权限授予后立即拨打
                makeEmergencyCall();
            } else {
                showToast(getString(R.string.call_permission_denied));
            }
        }
    }

    @Override
    protected void showToast(String message) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
    }
}