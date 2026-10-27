package com.api.resume_service.storage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import java.io.*;
import java.nio.file.*;
@Component
@ConditionalOnProperty(name="resume.storage.provider",havingValue="local",matchIfMissing=true)
public class LocalObjectStorage implements ObjectStorage {
 private final Path root;
 public LocalObjectStorage(@Value("${resume.storage.local-root:./data/resumes}") String root){this.root=Path.of(root).toAbsolutePath().normalize();}
 private Path resolve(String key){Path p=root.resolve(key).normalize();if(!p.startsWith(root))throw new IllegalArgumentException("Invalid storage key");return p;}
 public void put(String key,InputStream data,long size,String type)throws IOException{Path p=resolve(key);Files.createDirectories(p.getParent());Path tmp=Files.createTempFile(p.getParent(),"upload-",".tmp");try{Files.copy(data,tmp,StandardCopyOption.REPLACE_EXISTING);try{Files.move(tmp,p,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,p,StandardCopyOption.REPLACE_EXISTING);}}finally{Files.deleteIfExists(tmp);}}
 public InputStream get(String key)throws IOException{return Files.newInputStream(resolve(key));}
 public void delete(String key)throws IOException{Files.deleteIfExists(resolve(key));}
}