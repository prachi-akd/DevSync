package com.secureapi.scanner.spec;

import com.secureapi.scanner.common.ObjectIdentifierListConverter;
import com.secureapi.scanner.identifier.IdentifierLocation;
import com.secureapi.scanner.identifier.IdentifierRole;
import com.secureapi.scanner.identifier.ObjectIdentifier;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** A discovered operation of a target API together with its BOLA-relevant analysis. */
@Entity
@Table(name = "api_endpoints")
public class ApiEndpoint {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "target_id", nullable = false)
	private Long targetId;

	@Column(nullable = false, length = 10)
	private String method;

	@Column(nullable = false, length = 500)
	private String path;

	@Column(name = "operation_id", length = 200)
	private String operationId;

	@Column(length = 500)
	private String summary;

	@Column(length = 500)
	private String tags;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private EndpointAction action;

	@Column(name = "resource_path", length = 500)
	private String resourcePath;

	@Lob
	@Convert(converter = ObjectIdentifierListConverter.class)
	@Column(name = "identifiers")
	private List<ObjectIdentifier> identifiers = new ArrayList<>();

	@Lob
	@Column(name = "request_body_schema")
	private String requestBodySchema;

	@Column(name = "request_body_required", nullable = false)
	private boolean requestBodyRequired;

	@Column(name = "returns_collection", nullable = false)
	private boolean returnsCollection;

	@Column(name = "owner_field", length = 120)
	private String ownerField;

	@Column(name = "id_field", length = 120)
	private String idField;

	@Column(name = "uuid_field", length = 120)
	private String uuidField;

	@Enumerated(EnumType.STRING)
	@Column(name = "hint_source", nullable = false, length = 20)
	private OwnershipHintSource hintSource = OwnershipHintSource.NONE;

	@Column(nullable = false)
	private boolean testable;

	@Column(name = "not_testable_reason", length = 200)
	private String notTestableReason;

	@Column(nullable = false)
	private boolean excluded;

	@Column(name = "excluded_reason", length = 200)
	private String excludedReason;

	protected ApiEndpoint() {
	}

	public ApiEndpoint(Long targetId, String method, String path) {
		this.targetId = targetId;
		this.method = method;
		this.path = path;
	}

	public boolean isScannable() {
		return testable && !excluded;
	}

	public Optional<ObjectIdentifier> pathIdentifier() {
		return identifiers.stream().filter(i -> i.location() == IdentifierLocation.PATH).findFirst();
	}

	public List<ObjectIdentifier> objectReferences() {
		return identifiers.stream().filter(i -> i.role() == IdentifierRole.OBJECT_REFERENCE).toList();
	}

	public List<ObjectIdentifier> ownerReferences() {
		return identifiers.stream()
				.filter(i -> i.role() == IdentifierRole.OWNER_REFERENCE && i.location() == IdentifierLocation.BODY)
				.toList();
	}

	/** {@code GET /api/students/{id}}, or {@code GET /api/students?id=} for query-identifier reads. */
	public String label() {
		if (action == EndpointAction.READ) {
			Optional<ObjectIdentifier> query = identifiers.stream()
					.filter(i -> i.location() == IdentifierLocation.QUERY).findFirst();
			if (query.isPresent()) {
				return method + " " + path + "?" + query.get().name() + "=";
			}
		}
		return method + " " + path;
	}

	public Long getId() {
		return id;
	}

	public Long getTargetId() {
		return targetId;
	}

	public String getMethod() {
		return method;
	}

	public String getPath() {
		return path;
	}

	public String getOperationId() {
		return operationId;
	}

	public void setOperationId(String operationId) {
		this.operationId = operationId;
	}

	public String getSummary() {
		return summary;
	}

	public void setSummary(String summary) {
		this.summary = summary;
	}

	public String getTags() {
		return tags;
	}

	public void setTags(String tags) {
		this.tags = tags;
	}

	public EndpointAction getAction() {
		return action;
	}

	public void setAction(EndpointAction action) {
		this.action = action;
	}

	public String getResourcePath() {
		return resourcePath;
	}

	public void setResourcePath(String resourcePath) {
		this.resourcePath = resourcePath;
	}

	public List<ObjectIdentifier> getIdentifiers() {
		return identifiers;
	}

	public void setIdentifiers(List<ObjectIdentifier> identifiers) {
		this.identifiers = new ArrayList<>(identifiers);
	}

	public String getRequestBodySchema() {
		return requestBodySchema;
	}

	public void setRequestBodySchema(String requestBodySchema) {
		this.requestBodySchema = requestBodySchema;
	}

	public boolean isRequestBodyRequired() {
		return requestBodyRequired;
	}

	public void setRequestBodyRequired(boolean requestBodyRequired) {
		this.requestBodyRequired = requestBodyRequired;
	}

	public boolean isReturnsCollection() {
		return returnsCollection;
	}

	public void setReturnsCollection(boolean returnsCollection) {
		this.returnsCollection = returnsCollection;
	}

	public String getOwnerField() {
		return ownerField;
	}

	public void setOwnerField(String ownerField) {
		this.ownerField = ownerField;
	}

	public String getIdField() {
		return idField;
	}

	public void setIdField(String idField) {
		this.idField = idField;
	}

	public String getUuidField() {
		return uuidField;
	}

	public void setUuidField(String uuidField) {
		this.uuidField = uuidField;
	}

	public OwnershipHintSource getHintSource() {
		return hintSource;
	}

	public void setHintSource(OwnershipHintSource hintSource) {
		this.hintSource = hintSource;
	}

	public boolean isTestable() {
		return testable;
	}

	public String getNotTestableReason() {
		return notTestableReason;
	}

	public void markTestable() {
		this.testable = true;
		this.notTestableReason = null;
	}

	public void markNotTestable(String reason) {
		this.testable = false;
		this.notTestableReason = reason;
	}

	public boolean isExcluded() {
		return excluded;
	}

	public String getExcludedReason() {
		return excludedReason;
	}

	public void setExcluded(boolean excluded, String reason) {
		this.excluded = excluded;
		this.excludedReason = excluded ? reason : null;
	}
}
