package com.advocate.office.domain.reference;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "case_types")
public class CaseType extends ReferenceEntity {
}
