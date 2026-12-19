package com.fsd41.review.web;
import com.fsd41.review.auth.SessionUser;
import com.fsd41.review.core.Workflow.StageRule;
import com.fsd41.review.service.*;
import java.util.*;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api")
public class OverviewController {
    private final SubmissionService submissions;private final DefinitionService definitions;private final MongoTemplate mongo;
    public OverviewController(SubmissionService submissions,DefinitionService definitions,MongoTemplate mongo){this.submissions=submissions;this.definitions=definitions;this.mongo=mongo;}
    @GetMapping("/dashboard") public ApiResponse<SubmissionService.Dashboard> dashboard(@AuthenticationPrincipal SessionUser u){return ApiResponse.ok(submissions.dashboard(u));}
    @GetMapping("/workflow") public ApiResponse<List<StageRule>> workflow(){return ApiResponse.ok(definitions.get().stages);}
    @GetMapping("/health") public ApiResponse<Map<String,String>> health(){mongo.executeCommand(new Document("ping",1));return ApiResponse.ok(Map.of("status","UP","database","CONNECTED","service","StageGate FSD-41"));}
}
