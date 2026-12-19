package com.fsd41.review.web;
import static com.fsd41.review.core.Workflow.*;
import com.fsd41.review.auth.SessionUser;
import com.fsd41.review.domain.Submission;
import com.fsd41.review.service.SubmissionService;
import com.fsd41.review.service.SubmissionService.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/submissions")
public class SubmissionController {
    private final SubmissionService service;
    public SubmissionController(SubmissionService service){this.service=service;}
    public record Input(@NotBlank @Size(max=120) String title,@NotBlank @Size(max=4000) String description,@Size(max=500) String referenceUrl,Long version){Payload payload(){return new Payload(title,description,referenceUrl,version);}}
    public record VersionInput(@NotNull Long version){}
    public record ReviewInput(@NotBlank String stageId,@NotNull Decision decision,@Size(max=1000) String remarks,@NotNull Long version){}
    @PostMapping public ResponseEntity<ApiResponse<View>> create(@AuthenticationPrincipal SessionUser user,@Valid @RequestBody Input body){
        return ResponseEntity.status(201).body(ApiResponse.created(service.create(user,body.payload())));
    }
    @GetMapping public ApiResponse<Page<View>> list(@AuthenticationPrincipal SessionUser user,
        @RequestParam(required=false)Status status,@RequestParam(required=false)String q,@RequestParam(defaultValue="false")boolean assignedOnly,
        @RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="10")int size,@RequestParam(defaultValue="createdAt")String sort){
        return ApiResponse.ok(service.list(user,status,q,assignedOnly,page,size,sort));
    }
    @GetMapping("/{id}") public ApiResponse<View> get(@AuthenticationPrincipal SessionUser user,@PathVariable String id){return ApiResponse.ok(service.get(user,id));}
    @GetMapping("/{id}/history") public ApiResponse<List<Submission.Event>> history(@AuthenticationPrincipal SessionUser user,@PathVariable String id){return ApiResponse.ok(service.get(user,id).submission().history);}
    @PutMapping("/{id}") public ApiResponse<View> update(@AuthenticationPrincipal SessionUser user,@PathVariable String id,@Valid @RequestBody Input body){return ApiResponse.ok(service.update(user,id,body.payload()));}
    @PostMapping("/{id}/submit") public ApiResponse<View> submit(@AuthenticationPrincipal SessionUser user,@PathVariable String id,@Valid @RequestBody VersionInput body){return ApiResponse.ok(service.submit(user,id,body.version()));}
    @PostMapping("/{id}/review") public ApiResponse<View> review(@AuthenticationPrincipal SessionUser user,@PathVariable String id,@Valid @RequestBody ReviewInput body){
        return ApiResponse.ok(service.review(user,id,body.stageId(),body.decision(),body.remarks(),body.version()));
    }
    @DeleteMapping("/{id}") public ApiResponse<String> remove(@AuthenticationPrincipal SessionUser user,@PathVariable String id,@RequestParam Long version){
        service.remove(user,id,version);return ApiResponse.ok("Draft deleted");
    }
}
