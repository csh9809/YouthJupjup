package com.youthjupjup.backend.common.eligibility;

import java.time.LocalDate;

public interface Judgeable {
    SourceType getSourceType();
    String getSourceId();
    String getTitle();
    boolean isClosed(LocalDate today);
    String getApplyUrl();
}
