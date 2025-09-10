package com.elderhealth.guardian.data.model;

public class EmergencyContact {
    private String name;
    private String phone;
    private String relation;

    public EmergencyContact() {
        // 默认构造器用于Gson
    }

    public EmergencyContact(String name, String phone, String relation) {
        this.name = name;
        this.phone = phone;
        this.relation = relation;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getRelation() {
        return relation;
    }

    public void setRelation(String relation) {
        this.relation = relation;
    }
}