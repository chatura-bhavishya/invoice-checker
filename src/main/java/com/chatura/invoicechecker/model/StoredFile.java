package com.chatura.invoicechecker.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;

/** The original upload. Kept in its own table so the invoice list doesn't load every file. */
@Entity
public class StoredFile {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String contentType;
    @Lob
    private byte[] bytes;

    protected StoredFile() { } // needed by JPA

    public StoredFile(String contentType, byte[] bytes) {
        this.contentType = contentType;
        this.bytes = bytes;
    }

    public Long getId() { return id; }
    public String getContentType() { return contentType; }
    public byte[] getBytes() { return bytes; }
}
