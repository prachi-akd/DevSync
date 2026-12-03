package com.secureapi.scanner.spec;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

/** The raw imported specification, kept so every scan can be traced to the exact API description used. */
@Entity
@Table(name = "api_spec_documents")
public class ApiSpecDocument {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "target_id", nullable = false)
	private Long targetId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private SpecFormat format;

	@Column(length = 200)
	private String title;

	@Column(name = "spec_version", length = 60)
	private String specVersion;

	@Column(name = "server_url", length = 500)
	private String serverUrl;

	@Column(name = "source_name", length = 300)
	private String sourceName;

	@Lob
	@Column(name = "raw_content", nullable = false)
	private String rawContent;

	@Column(name = "endpoint_count", nullable = false)
	private int endpointCount;

	@Lob
	@Column(name = "warnings")
	private String warnings;

	@Column(name = "imported_at", nullable = false, updatable = false)
	private Instant importedAt;

	protected ApiSpecDocument() {
	}

	public ApiSpecDocument(Long targetId, SpecFormat format, String title, String specVersion, String serverUrl,
			String sourceName, String rawContent, int endpointCount, String warnings) {
		this.targetId = targetId;
		this.format = format;
		this.title = title;
		this.specVersion = specVersion;
		this.serverUrl = serverUrl;
		this.sourceName = sourceName;
		this.rawContent = rawContent;
		this.endpointCount = endpointCount;
		this.warnings = warnings;
	}

	@PrePersist
	void onCreate() {
		importedAt = Instant.now();
	}

	public Long getId() {
		return id;
	}

	public Long getTargetId() {
		return targetId;
	}

	public SpecFormat getFormat() {
		return format;
	}

	public String getTitle() {
		return title;
	}

	public String getSpecVersion() {
		return specVersion;
	}

	public String getServerUrl() {
		return serverUrl;
	}

	public String getSourceName() {
		return sourceName;
	}

	public String getRawContent() {
		return rawContent;
	}

	public int getEndpointCount() {
		return endpointCount;
	}

	public String getWarnings() {
		return warnings;
	}

	public Instant getImportedAt() {
		return importedAt;
	}
}
