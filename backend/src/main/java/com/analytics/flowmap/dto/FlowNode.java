package com.analytics.flowmap.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FlowNode {
    private String id;
    private String label;
    private String module;
    private int depth;
    private List<FlowNode> children = new ArrayList<>();
}
