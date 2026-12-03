package com.secureapi.target.student;

import com.secureapi.target.auth.CurrentUser;
import com.secureapi.target.student.dto.CreateStudentRequest;
import com.secureapi.target.student.dto.PatchStudentRequest;
import com.secureapi.target.student.dto.StudentLookupRequest;
import com.secureapi.target.student.dto.StudentResponse;
import com.secureapi.target.student.dto.UpdateStudentRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/students")
@Tag(name = "Students", description = "Student records owned by users; subject to object-level authorization")
public class StudentController {

	private static final String ID_DESCRIPTION = "Integer student ID (e.g. 101) or student UUID (publicId)";

	private final StudentService service;

	public StudentController(StudentService service) {
		this.service = service;
	}

	@GetMapping
	@Operation(operationId = "listStudents", summary = "List students visible to the caller, or fetch one by the id query parameter")
	public List<StudentResponse> list(CurrentUser user,
			@Parameter(description = ID_DESCRIPTION) @RequestParam(name = "id", required = false) String id) {
		return id == null ? service.list(user) : List.of(service.get(user, id));
	}

	@GetMapping("/{id}")
	@Operation(operationId = "getStudent", summary = "Get a student by integer ID or UUID")
	public StudentResponse get(CurrentUser user, @Parameter(description = ID_DESCRIPTION) @PathVariable String id) {
		return service.get(user, id);
	}

	@PostMapping("/lookup")
	@Operation(operationId = "lookupStudent", summary = "Get a student by an identifier supplied in the JSON body")
	public StudentResponse lookup(CurrentUser user, @Valid @RequestBody StudentLookupRequest request) {
		return service.lookup(user, request);
	}

	@PostMapping
	@Operation(operationId = "createStudent", summary = "Create a student owned by the caller")
	public ResponseEntity<StudentResponse> create(CurrentUser user, @Valid @RequestBody CreateStudentRequest request) {
		StudentResponse created = service.create(user, request);
		return ResponseEntity.created(URI.create("/api/students/" + created.id())).body(created);
	}

	@PutMapping("/{id}")
	@Operation(operationId = "replaceStudent", summary = "Replace a student's details")
	public StudentResponse replace(CurrentUser user, @Parameter(description = ID_DESCRIPTION) @PathVariable String id,
			@Valid @RequestBody UpdateStudentRequest request) {
		return service.replace(user, id, request);
	}

	@PatchMapping("/{id}")
	@Operation(operationId = "patchStudent", summary = "Partially update a student")
	public StudentResponse patch(CurrentUser user, @Parameter(description = ID_DESCRIPTION) @PathVariable String id,
			@Valid @RequestBody PatchStudentRequest request) {
		return service.patch(user, id, request);
	}

	@DeleteMapping("/{id}")
	@Operation(operationId = "deleteStudent", summary = "Delete a student")
	public ResponseEntity<Void> delete(CurrentUser user,
			@Parameter(description = ID_DESCRIPTION) @PathVariable String id) {
		service.delete(user, id);
		return ResponseEntity.noContent().build();
	}
}
