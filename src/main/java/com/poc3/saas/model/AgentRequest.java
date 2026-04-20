package com.poc3.saas.model;

import lombok.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Data
public class AgentRequest {
    private String query;
    private String platform;  // optional — null means auto-detect
}
