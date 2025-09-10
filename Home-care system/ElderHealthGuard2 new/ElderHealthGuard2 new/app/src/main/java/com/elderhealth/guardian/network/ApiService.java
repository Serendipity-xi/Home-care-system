package com.elderhealth.guardian.network;

import com.elderhealth.guardian.data.model.HealthData;
import com.elderhealth.guardian.data.model.User;
import com.elderhealth.guardian.data.model.Alert;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.*;

public interface ApiService {

    // 用户相关接口
    @POST(ApiConfig.LOGIN)
    Call<ApiResponse<User>> login(@Body Map<String, String> params);

    @GET(ApiConfig.USER_INFO)
    Call<ApiResponse<User>> getUserInfo(@Query("userId") long userId);

    @PUT(ApiConfig.UPDATE_USER)
    Call<ApiResponse<User>> updateUser(@Body User user);

    // 健康数据接口
    @GET(ApiConfig.HEALTH_REALTIME)
    Call<ApiResponse<HealthData>> getRealtimeHealth(@Query("userId") long userId);

    @GET(ApiConfig.HEALTH_HISTORY)
    Call<ApiResponse<List<HealthData>>> getHealthHistory(
            @Query("userId") long userId,
            @Query("startTime") long startTime,
            @Query("endTime") long endTime
    );

    // 告警接口
    @GET(ApiConfig.ALERT_LIST)
    Call<ApiResponse<List<Alert>>> getAlertList(
            @Query("userId") long userId,
            @Query("page") int page,
            @Query("size") int size
    );

    @POST(ApiConfig.ALERT_HANDLE)
    Call<ApiResponse<Void>> handleAlert(
            @Query("alertId") long alertId,
            @Body Map<String, String> params
    );
}