package com.hsbc.obs.interest.domain.entity;

import java.io.Serializable;
import java.util.Objects;

public class SchemeKey implements Serializable {

    private String schemeId;
    private Integer versionNo;

    public SchemeKey() {
    }

    public SchemeKey(String schemeId, Integer versionNo) {
        this.schemeId = schemeId;
        this.versionNo = versionNo;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SchemeKey other)) return false;
        return Objects.equals(schemeId, other.schemeId) && Objects.equals(versionNo, other.versionNo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(schemeId, versionNo);
    }
}
