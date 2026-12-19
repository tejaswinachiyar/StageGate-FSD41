package com.fsd41.review.service;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fsd41.review.core.Workflow;
import com.fsd41.review.domain.WorkflowDefinition;
import java.io.InputStream;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Service;
@Service
public class DefinitionService {
    private final MongoTemplate mongo;private final ObjectMapper json;
    public DefinitionService(MongoTemplate mongo,ObjectMapper json){this.mongo=mongo;this.json=json;}
    public WorkflowDefinition get(){
        WorkflowDefinition existing=mongo.findById("fsd41-v1",WorkflowDefinition.class);
        if(existing==null){try(InputStream stream=getClass().getResourceAsStream("/workflow-fsd41.json")){
            WorkflowDefinition initial=json.readValue(stream,WorkflowDefinition.class);
            Workflow.validateDefinition(initial.stages);
            try{existing=mongo.insert(initial);}catch(DuplicateKeyException race){existing=mongo.findById(initial.id,WorkflowDefinition.class);}
        }catch(Exception e){throw new IllegalStateException("Unable to load workflow definition",e);}}
        if(existing==null)throw new IllegalStateException("Workflow definition missing");
        Workflow.validateDefinition(existing.stages);return existing;
    }
}
