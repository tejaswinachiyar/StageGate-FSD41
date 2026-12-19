package com.fsd41.review.domain;
import com.fsd41.review.core.Workflow.StageRule;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
@Document("workflow_config")
public class WorkflowDefinition {
    @Id public String id;
    public String name;
    public List<StageRule> stages;
}
