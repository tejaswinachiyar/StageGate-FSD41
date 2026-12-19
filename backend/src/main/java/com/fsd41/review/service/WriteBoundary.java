package com.fsd41.review.service;
import java.util.function.Supplier;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.mongodb.MongoTransactionManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
@Component
public class WriteBoundary {
    private final TransactionTemplate tx;
    public WriteBoundary(ObjectProvider<MongoTransactionManager> manager){
        MongoTransactionManager m=manager.getIfAvailable();tx=m==null?null:new TransactionTemplate(m);
    }
    public <T> T write(Supplier<T> work){return tx==null?work.get():tx.execute(status->work.get());}
    public boolean transactional(){return tx!=null;}
}
