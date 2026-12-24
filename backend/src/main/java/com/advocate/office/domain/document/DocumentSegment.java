package com.advocate.office.domain.document;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "document_segments")
public class DocumentSegment {

    @Id
    private UUID id;

    @Column(name = "office_id", nullable = false)
    private UUID officeId;

    @Column(name = "extraction_id", nullable = false)
    private UUID extractionId;

    @Column(name = "location_type", nullable = false, length = 20)
    private String locationType;

    @Column(name = "location_index", nullable = false)
    private int locationIndex;

    @Column(name = "text_content", nullable = false, columnDefinition = "text")
    private String textContent;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getOfficeId() { return officeId; }
    public void setOfficeId(UUID officeId) { this.officeId = officeId; }

    public UUID getExtractionId() { return extractionId; }
    public void setExtractionId(UUID extractionId) { this.extractionId = extractionId; }

    public String getLocationType() { return locationType; }
    public void setLocationType(String locationType) { this.locationType = locationType; }

    public int getLocationIndex() { return locationIndex; }
    public void setLocationIndex(int locationIndex) { this.locationIndex = locationIndex; }

    public String getTextContent() { return textContent; }
    public void setTextContent(String textContent) { this.textContent = textContent; }
}
