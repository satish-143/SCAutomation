package com.servicecloud.framework.data;

import java.util.Map;

public record TestData(Map<String, String> map) {

    public String get(String key) {
        return map.getOrDefault(key, "");
    }
}