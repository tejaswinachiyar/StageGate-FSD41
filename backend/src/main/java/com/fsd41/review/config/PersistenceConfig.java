package com.fsd41.review.config;
import java.time.Clock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.MongoTransactionManager;
@Configuration
public class PersistenceConfig {
    @Bean Clock clock(){return Clock.systemUTC();}
    @Bean @ConditionalOnProperty(name="app.mongodb.transactions",havingValue="true")
    MongoTransactionManager mongoTransactionManager(MongoDatabaseFactory factory){return new MongoTransactionManager(factory);}
}
