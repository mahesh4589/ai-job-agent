package com.api.resume_service.service;

import com.api.resume_service.model.OutboxEvent;
import com.api.resume_service.model.ResumeDocument;
import com.api.resume_service.repository.OutboxEventRepository;
import com.api.resume_service.repository.ResumeDocumentRepository;
import com.api.resume_service.storage.ObjectStorage;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.HexFormat;
import java.util.UUID;
import java.util.zip.ZipInputStream;

@Service
public class ResumeService {
 private static final Logger log = LoggerFactory.getLogger(ResumeService.class);
 private final ResumeDocumentRepository resumes; private final OutboxEventRepository outbox; private final ObjectStorage storage; private final ObjectMapper mapper; private final long maxBytes; private final String uploadedTopic;
 public ResumeService(ResumeDocumentRepository resumes,OutboxEventRepository outbox,ObjectStorage storage,ObjectMapper mapper,@Value("${resume.upload.max-file-bytes:5242880}") long maxBytes,@Value("${resume.kafka.topics.uploaded:resume.uploaded.v1}") String uploadedTopic){this.resumes=resumes;this.outbox=outbox;this.storage=storage;this.mapper=mapper;this.maxBytes=maxBytes;this.uploadedTopic=uploadedTopic;}
 @Transactional
 public ResumeDocument upload(String owner,MultipartFile file){
  if(owner==null||owner.isBlank())throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
  if(file==null||file.isEmpty())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Resume file is required");
  if(file.getSize()>maxBytes)throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,"Resume exceeds upload limit");
  String filename=safeFilename(file.getOriginalFilename());String extension=extension(filename);
  if(!Set.of("pdf","docx").contains(extension))throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,"Only PDF and DOCX resumes are supported");
  byte[] bytes;try{bytes=file.getBytes();}catch(IOException e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Unable to read uploaded file");}
  if(bytes.length==0||bytes.length>maxBytes)throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,"Resume exceeds upload limit");
  if(extension.equals("pdf")&&!startsWith(bytes,new byte[]{'%', 'P','D','F','-'}))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"File content is not a valid PDF");
  if(extension.equals("docx")&&!isZip(bytes))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"File content is not a valid DOCX archive");
  String type=extension.equals("pdf")?"application/pdf":"application/vnd.openxmlformats-officedocument.wordprocessingml.document";
  UUID id=UUID.randomUUID();String key=owner.replaceAll("[^A-Za-z0-9_-]","_")+"/"+id+"."+extension;String sha=sha256(bytes);
  try{storage.put(key,new ByteArrayInputStream(bytes),bytes.length,type);ResumeDocument document=new ResumeDocument(owner,filename,type,bytes.length,sha,key);resumes.save(document);
   Map<String,Object> payload=new LinkedHashMap<>();payload.put("eventId",id);payload.put("eventType",uploadedTopic);payload.put("resumeId",id);payload.put("ownerId",owner);payload.put("filename",filename);payload.put("contentType",type);payload.put("sizeBytes",bytes.length);payload.put("sha256",sha);payload.put("occurredAt",document.getCreatedAt());
   outbox.save(new OutboxEvent(id,uploadedTopic,id.toString(),mapper.writeValueAsString(payload)));
   log.info("Resume uploaded event queued eventId={} resumeId={} topic={}", id, id, uploadedTopic);
   return document;
  }catch(IOException e){throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,"Unable to store resume",e);}
 }
 @Transactional(readOnly=true) public List<ResumeDocument> list(String owner){return resumes.findAllByOwnerIdOrderByCreatedAtDesc(owner);}
 @Transactional(readOnly=true) public ResumeDocument getOwned(String owner,UUID id){return resumes.findByIdAndOwnerId(id,owner).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));}
 public InputStream download(String owner,UUID id){ResumeDocument d=getOwned(owner,id);try{return storage.get(d.getStorageKey());}catch(IOException e){throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,"Unable to read resume",e);}}
 @Transactional public void delete(String owner,UUID id){ResumeDocument d=getOwned(owner,id);try{storage.delete(d.getStorageKey());}catch(IOException e){throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,"Unable to remove resume file",e);}resumes.delete(d);}
 private static String safeFilename(String raw){if(raw==null||raw.isBlank())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Filename is required");String name=raw.replace('\\','/');name=name.substring(name.lastIndexOf('/')+1).replaceAll("[\\r\\n\\u0000]","").trim();if(name.isBlank()||name.length()>255)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid filename");return name;}
 private static String extension(String n){int i=n.lastIndexOf('.');return i<0?"":n.substring(i+1).toLowerCase(Locale.ROOT);}
 private static boolean startsWith(byte[] data,byte[] prefix){if(data.length<prefix.length)return false;for(int i=0;i<prefix.length;i++)if(data[i]!=prefix[i])return false;return true;}
 private static boolean isZip(byte[] data){return data.length>=4&&data[0]=='P'&&data[1]=='K'&&(data[2]==3||data[2]==5||data[2]==7)&&(data[3]==4||data[3]==6||data[3]==8);}
 private static String sha256(byte[] b){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));}catch(Exception e){throw new IllegalStateException(e);}}
}
