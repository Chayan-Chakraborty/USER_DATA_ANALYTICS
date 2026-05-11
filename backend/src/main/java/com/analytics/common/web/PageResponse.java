package com.analytics.common.web;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class PageResponse<T> {
    private List<T> data;
    private long total;
    private int page;
    private int size;

    public static <T> PageResponse<T> of(List<T> data, long total, int page, int size) {
        return new PageResponse<>(data, total, page, size);
    }
}
