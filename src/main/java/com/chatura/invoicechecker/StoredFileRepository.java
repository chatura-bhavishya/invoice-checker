package com.chatura.invoicechecker;

import org.springframework.data.jpa.repository.JpaRepository;

import com.chatura.invoicechecker.model.StoredFile;

public interface StoredFileRepository extends JpaRepository<StoredFile, Long> { }
