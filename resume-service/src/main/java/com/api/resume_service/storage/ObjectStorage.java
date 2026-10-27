package com.api.resume_service.storage;
import java.io.IOException;
import java.io.InputStream;
public interface ObjectStorage {
 void put(String key, InputStream data, long size, String contentType) throws IOException;
 InputStream get(String key) throws IOException;
 void delete(String key) throws IOException;
}