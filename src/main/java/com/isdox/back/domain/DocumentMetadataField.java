package com.isdox.back.domain;

import java.util.List;

public record DocumentMetadataField(
    String key,
    String value,
    List<List<Integer>> bbox
) {}
