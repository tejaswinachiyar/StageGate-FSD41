package com.fsd41.review.config;
import com.fsd41.review.core.Workflow.Role;
import com.fsd41.review.service.AccountService;
import com.fsd41.review.service.DefinitionService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
@Component
public class InitialData implements ApplicationRunner {
    private final AccountService accounts;private final DefinitionService definitions;private final boolean demo;private final String password;
    private final String l1Email,l1Password,l2Email,l2Password;
    public InitialData(AccountService accounts,DefinitionService definitions,@Value("${app.demo.enabled}")boolean demo,
        @Value("${app.demo.password}")String password,
        @Value("${app.reviewer1.email}")String l1Email,@Value("${app.reviewer1.password}")String l1Password,
        @Value("${app.reviewer2.email}")String l2Email,@Value("${app.reviewer2.password}")String l2Password){
        this.accounts=accounts;this.definitions=definitions;this.demo=demo;this.password=password;
        this.l1Email=l1Email;this.l1Password=l1Password;this.l2Email=l2Email;this.l2Password=l2Password;
    }
    @Override public void run(ApplicationArguments args){
        definitions.get();
        if(!l1Email.isBlank()){strong(l1Password);accounts.seed("Level 1 Reviewer",l1Email,l1Password,Role.REVIEWER_LEVEL_1);}
        if(!l2Email.isBlank()){strong(l2Password);accounts.seed("Level 2 Reviewer",l2Email,l2Password,Role.REVIEWER_LEVEL_2);}
        if(demo){
            strong(password);
            accounts.seed("Asha Submitter","asha@stagegate.test",password,Role.SUBMITTER);
            accounts.seed("Ravi Level 1 Reviewer","ravi@stagegate.test",password,Role.REVIEWER_LEVEL_1);
            accounts.seed("Meena Level 2 Reviewer","meena@stagegate.test",password,Role.REVIEWER_LEVEL_2);
        }
    }
    private static void strong(String secret){if(secret.length()<12)throw new IllegalStateException("Bootstrap or demo passwords must be at least 12 characters");}
}
