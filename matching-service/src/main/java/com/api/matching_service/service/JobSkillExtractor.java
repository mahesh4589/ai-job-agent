package com.api.matching_service.service;

import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@Component
public class JobSkillExtractor {
    private static final List<Term> TERMS = List.of(
            new Term("Java", "java"), new Term("Python", "python"), new Term("JavaScript", "javascript", "js"),
            new Term("TypeScript", "typescript", "ts"), new Term("C++", "c++"), new Term("C#", "c#"),
            new Term("Go", "golang", "go language"), new Term("Rust", "rust"), new Term("Ruby", "ruby"),
            new Term("PHP", "php"), new Term("Kotlin", "kotlin"), new Term("Swift", "swift"),
            new Term("Scala", "scala"), new Term("Spring Boot", "spring boot"), new Term("Spring Framework", "spring framework"),
            new Term("Hibernate", "hibernate"), new Term("JPA", "jpa", "java persistence api"),
            new Term("React", "react", "react.js"), new Term("Angular", "angular"), new Term("Vue.js", "vue.js"),
            new Term("Node.js", "node.js", "nodejs"), new Term("Express.js", "express.js"), new Term("Django", "django"),
            new Term("Flask", "flask"), new Term("ASP.NET", "asp.net", ".net"), new Term("PostgreSQL", "postgresql", "postgres"),
            new Term("MySQL", "mysql"), new Term("SQL Server", "sql server"), new Term("Oracle Database", "oracle database"),
            new Term("MongoDB", "mongodb", "mongo db"), new Term("Redis", "redis"), new Term("Elasticsearch", "elasticsearch"),
            new Term("Apache Kafka", "apache kafka", "kafka"), new Term("RabbitMQ", "rabbitmq", "rabbit mq"),
            new Term("AWS", "aws", "amazon web services"), new Term("Azure", "microsoft azure", "azure"),
            new Term("Google Cloud", "google cloud", "gcp"), new Term("Docker", "docker"), new Term("Kubernetes", "kubernetes", "k8s"),
            new Term("Jenkins", "jenkins"), new Term("GitHub Actions", "github actions"), new Term("Terraform", "terraform"),
            new Term("Git", "git"), new Term("Maven", "maven"), new Term("Gradle", "gradle"), new Term("Linux", "linux"),
            new Term("REST API", "rest api", "restful api"), new Term("Microservices", "microservices", "microservice architecture"),
            new Term("GraphQL", "graphql"), new Term("Machine Learning", "machine learning"), new Term("Deep Learning", "deep learning"),
            new Term("TensorFlow", "tensorflow"), new Term("PyTorch", "pytorch")
    );
    public List<String> extract(String text) {
        String value = text == null ? "" : text.toLowerCase(Locale.ROOT);
        Map<String,String> found = new LinkedHashMap<>();
        for (Term term : TERMS) for (String alias : term.aliases) {
            Pattern p = Pattern.compile("(?<![\\p{L}\\p{N}])" + Pattern.quote(alias.toLowerCase(Locale.ROOT)) + "(?![\\p{L}\\p{N}])");
            if (p.matcher(value).find()) { found.putIfAbsent(term.name, term.name); break; }
        }
        return new ArrayList<>(found.values());
    }
    private record Term(String name, String... aliases) {}
}
