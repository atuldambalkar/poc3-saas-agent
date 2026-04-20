package com.poc3.saas.model;

import lombok.*;
import java.util.ArrayList;
import java.util.List;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class AgentResponse {
    private String answer;
    private String platform;
    @Builder.Default private List<ActionTaken> actions = new ArrayList<>();
    @Builder.Default private List<DataFetched> dataFetched = new ArrayList<>();

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class ActionTaken {
        private String action;
        private String description;
        private boolean success;
        private String result;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class DataFetched {
        private String source;
        private String summary;
        private int recordCount;
    }
}
