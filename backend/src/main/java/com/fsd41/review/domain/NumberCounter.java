package com.fsd41.review.domain;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
@Document("counters")
public class NumberCounter {@Id public String id;public long seq;}
