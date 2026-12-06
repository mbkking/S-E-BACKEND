// Interface de stockage objet MVP du module M10.
package com.ong.se.document.application;
import java.io.InputStream;
public interface ObjectStorageService {
    void store(String key, InputStream content, long size) throws Exception;
    InputStream load(String key) throws Exception;
    void delete(String key) throws Exception;
    long append(String key, InputStream content) throws Exception;
    long size(String key) throws Exception;
    boolean exists(String key) throws Exception;
}
