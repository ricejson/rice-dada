package com.rice.dada.enums;

import lombok.Data;

/**
 * 应用类型
 * @author ricejson
 */
public enum AppType {

    APP_TYPE_SCORE("得分类", 0),
    APP_TYPE_TEST("测评类", 1);

    private final String text;

    private final int value;

    AppType(String text, int value) {
        this.text = text;
        this.value = value;
    }

    public int getValue() {
        return value;
    }

    public String getText() {
        return text;
    }

    public static AppType getEnumByValue(int value) {
        for (AppType appType : values()) {
            if (appType.getValue() == value) {
                return appType;
            }
        }
        return null;
    }
}
