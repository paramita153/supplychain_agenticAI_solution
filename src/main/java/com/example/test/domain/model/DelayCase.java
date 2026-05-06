package com.example.test.domain.model;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DelayCase {
    private Integer delayHours;
    private String route;
    private String issue;
    private String resolution;
    private List<Double> embedding;
}
