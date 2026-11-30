package com.example.depwatch.scan;

public enum Freshness {
    UP_TO_DATE,
    PATCH_BEHIND,
    MINOR_BEHIND,
    MAJOR_BEHIND,
    UNKNOWN
}
