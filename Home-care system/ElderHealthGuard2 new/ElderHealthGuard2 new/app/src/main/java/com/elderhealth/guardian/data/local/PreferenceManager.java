package com.elderhealth.guardian.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import com.elderhealth.guardian.data.model.EmergencyContact;
import com.google.gson.Gson;

public class PreferenceManager {

    private static final String KEY_HEIGHT = "height";
    private static final String KEY_WEIGHT = "weight";
    private static final String KEY_AGE = "age";
    private static final String KEY_PHYSICAL_CONDITION = "physical_condition";
    private static final String KEY_ALLERGIES = "allergies";
    private static final String KEY_CHRONIC_DISEASES = "chronic_diseases";
    private static final String KEY_MEDICAL_HISTORY = "medical_history";

    private static final String PREF_NAME = "ElderHealthPref";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_USER_AVATAR = "user_avatar";
    private static final String KEY_EMERGENCY_CONTACT = "emergency_contact";

    private final SharedPreferences sharedPreferences;
    private static PreferenceManager instance;

    private PreferenceManager(Context context) {
        sharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static synchronized PreferenceManager getInstance(Context context) {
        if (instance == null) {
            instance = new PreferenceManager(context);
        }
        return instance;
    }

    public void saveHeight(String height) {
        sharedPreferences.edit().putString(KEY_HEIGHT, height).apply();
    }

    public String getHeight() {
        return sharedPreferences.getString(KEY_HEIGHT, "");
    }

    public void saveWeight(String weight) {
        sharedPreferences.edit().putString(KEY_WEIGHT, weight).apply();
    }

    public String getWeight() {
        return sharedPreferences.getString(KEY_WEIGHT, "");
    }

    public void saveAge(String age) {
        sharedPreferences.edit().putString(KEY_AGE, age).apply();
    }

    public String getAge() {
        return sharedPreferences.getString(KEY_AGE, "");
    }

    public void savePhysicalCondition(String condition) {
        sharedPreferences.edit().putString(KEY_PHYSICAL_CONDITION, condition).apply();
    }

    public String getPhysicalCondition() {
        return sharedPreferences.getString(KEY_PHYSICAL_CONDITION, "");
    }
    public void saveAllergies(String allergies) {
        sharedPreferences.edit().putString(KEY_ALLERGIES, allergies).apply();
    }

    public String getAllergies() {
        return sharedPreferences.getString(KEY_ALLERGIES, "");
    }

    public void saveChronicDiseases(String diseases) {
        sharedPreferences.edit().putString(KEY_CHRONIC_DISEASES, diseases).apply();
    }

    public String getChronicDiseases() {
        return sharedPreferences.getString(KEY_CHRONIC_DISEASES, "");
    }

    public void saveMedicalHistory(String history) {
        sharedPreferences.edit().putString(KEY_MEDICAL_HISTORY, history).apply();
    }

    public String getMedicalHistory() {
        return sharedPreferences.getString(KEY_MEDICAL_HISTORY, "");
    }
    public void saveUserName(String name) {
        sharedPreferences.edit().putString(KEY_USER_NAME, name).apply();
    }

    public String getUserName() {
        return sharedPreferences.getString(KEY_USER_NAME, null);
    }

    public void saveUserAvatar(String avatarBase64) {
        sharedPreferences.edit().putString(KEY_USER_AVATAR, avatarBase64).apply();
    }

    public String getUserAvatar() {
        return sharedPreferences.getString(KEY_USER_AVATAR, null);
    }

    public void saveEmergencyContact(EmergencyContact contact) {
        Gson gson = new Gson();
        String json = gson.toJson(contact);
        sharedPreferences.edit().putString(KEY_EMERGENCY_CONTACT, json).apply();
    }

    public EmergencyContact getEmergencyContact() {
        String json = sharedPreferences.getString(KEY_EMERGENCY_CONTACT, null);
        if (json == null) return null;

        Gson gson = new Gson();
        return gson.fromJson(json, EmergencyContact.class);
    }

    public void clearUserData() {
        sharedPreferences.edit()
                .remove(KEY_USER_NAME)
                .remove(KEY_USER_AVATAR)
                .remove(KEY_EMERGENCY_CONTACT)
                .apply();
    }
}