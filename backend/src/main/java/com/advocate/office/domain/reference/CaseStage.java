package com.advocate.office.domain.reference;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "case_stages")
public class CaseStage extends ReferenceEntity {

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }
}
